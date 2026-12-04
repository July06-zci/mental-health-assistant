package com.itzw.assistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itzw.assistant.DTO.command.UserLoginCommandDTO;
import com.itzw.assistant.DTO.command.UserPasswordUpdateCommandDTO;
import com.itzw.assistant.DTO.command.UserRegisterCommandDTO;
import com.itzw.assistant.DTO.command.UserUpdateProfileCommandDTO;
import com.itzw.assistant.DTO.response.UserLoginResponseDTO;
import com.itzw.assistant.entity.User;
import com.itzw.assistant.exception.BusinessException;
import com.itzw.assistant.mapper.UserMapper;
import com.itzw.assistant.service.convert.UserConvert;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    @Resource
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserLoginResponseDTO login(UserLoginCommandDTO commandDTO) {

        // 构建查询条件
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, commandDTO.getUsername())
                .or()
                .eq(User::getEmail, commandDTO.getUsername());

        // 调用MP API查询
        User user = userMapper.selectOne(queryWrapper);

        // 判断用户是否存在
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 验证密码
        String inputPassword = commandDTO.getPassword().trim();
        if (!passwordEncoder.matches(inputPassword, user.getPassword())) {
            throw new BusinessException("密码错误");
        }

        // 检查用户的状态
        if (!user.isActive()) {
            throw new BusinessException("用户已被禁用，请联系管理员");
        }

        // 生成 JWT token
        String token = JwtTokenUtil.generateToken(user.getId(),user.getUsername(),user.getUserType());

        UserLoginResponseDTO.UserDetailResponseDTO userInfo = UserConvert.entityToDetailResponse(user);

        return UserConvert.entityToLoginResponseDTO(token,userInfo);
    }

    public UserLoginResponseDTO.UserDetailResponseDTO register(UserRegisterCommandDTO commandDTO) {
        // 安全校验：注册接口是公开的，userType 不能由客户端指定，
        // 否则恶意请求把自己注册成管理员（userType=2）。这里强制为普通用户。
        commandDTO.setUserType(1);

        // 验证密码是否一致
        if (!commandDTO.getPassword().equals(commandDTO.getConfirmPassword())) {
            throw new BusinessException("两次输入密码不一致");
        }

        // 检查用户名是否存在
        LambdaQueryWrapper<User> userNameQuery = new LambdaQueryWrapper<>();
        userNameQuery.eq(User::getUsername, commandDTO.getUsername());
        if (userMapper.selectCount(userNameQuery) > 0) {
            throw new BusinessException("用户名已存在");
        }

        // 检查邮箱是否存在
        LambdaQueryWrapper<User> emailQuery = new LambdaQueryWrapper<>();
        emailQuery.eq(User::getEmail, commandDTO.getEmail());
        if (userMapper.selectCount(emailQuery) > 0) {
            throw new BusinessException("邮箱已存在");
        }

        // 创建用户
        String password = commandDTO.getPassword().trim();
        String encodedPassword = passwordEncoder.encode(password);
        User user = UserConvert.registerCommandToEntity(commandDTO, encodedPassword);

        // 插入数据库
        userMapper.insert(user);
        return UserConvert.entityToDetailResponse(user);
    }

    public UserLoginResponseDTO.UserDetailResponseDTO getUserById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return UserConvert.entityToDetailResponse(user);
    }

    /** 修改个人资料（只允许改昵称、邮箱、手机、性别、生日、头像） */
    public UserLoginResponseDTO.UserDetailResponseDTO updateProfile(Long userId, UserUpdateProfileCommandDTO command) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (command.getEmail() != null && !command.getEmail().isBlank()
                && !command.getEmail().equalsIgnoreCase(user.getEmail())) {
            Long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getEmail, command.getEmail())
                    .ne(User::getId, userId));
            if (count != null && count > 0) {
                throw new BusinessException("该邮箱已被其他账号使用");
            }
            user.setEmail(command.getEmail());
        }

        if (command.getNickname() != null) {
            user.setNickname(command.getNickname().isBlank() ? null : command.getNickname().trim());
        }
        if (command.getPhone() != null) {
            user.setPhone(command.getPhone().isBlank() ? null : command.getPhone());
        }
        if (command.getGender() != null) {
            user.setGender(command.getGender());
        }
        if (command.getBirthday() != null) {
            user.setBirthday(command.getBirthday());
        }
        if (command.getAvatar() != null) {
            user.setAvatar(command.getAvatar().isBlank() ? null : command.getAvatar());
        }
        user.setUpdatedAt(java.time.LocalDateTime.now());

        userMapper.updateById(user);
        return UserConvert.entityToDetailResponse(user);
    }

    /** 修改密码 */
    public void updatePassword(Long userId, UserPasswordUpdateCommandDTO command) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!passwordEncoder.matches(command.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (!command.getNewPassword().equals(command.getConfirmPassword())) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        if (command.getNewPassword().equals(command.getOldPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(command.getNewPassword()));
        user.setUpdatedAt(java.time.LocalDateTime.now());
        userMapper.updateById(user);
    }
}
