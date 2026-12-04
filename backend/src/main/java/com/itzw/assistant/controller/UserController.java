package com.itzw.assistant.controller;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.itzw.assistant.DTO.command.UserLoginCommandDTO;
import com.itzw.assistant.DTO.command.UserRegisterCommandDTO;
import com.itzw.assistant.DTO.response.UserLoginResponseDTO;
import com.itzw.assistant.common.Result;
import com.itzw.assistant.service.UserService;
import com.itzw.assistant.util.JwtTokenUtil;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {
    @Resource
    private UserService userService;

    // 用户登录接口
    @PostMapping("/login")
    public Result<UserLoginResponseDTO> login(@Valid @RequestBody UserLoginCommandDTO commandDTO) {

        // 调用服务层登录方法
        UserLoginResponseDTO result = userService.login(commandDTO);
        return Result.success(result);
    }

    // 用户注册接口
    @PostMapping("/add")
    public Result<UserLoginResponseDTO.UserDetailResponseDTO> register(@Valid @RequestBody UserRegisterCommandDTO commandDTO) {
        UserLoginResponseDTO.UserDetailResponseDTO result = userService.register(commandDTO);
        return Result.success(result);
    }

    // 获取当前用户
    @GetMapping("/current")
    public Result<UserLoginResponseDTO.UserDetailResponseDTO> getCurrentUser() {
        // 如何从token中解析出用户的id
        Long userId = JwtTokenUtil.getCurrentUserId();
        // 调用service层获取用户详情
        UserLoginResponseDTO.UserDetailResponseDTO result = userService.getUserById(userId);
        return Result.success(result);
    }

    // 退出登录（JWT无状态，后端无需销毁token，前端清除本地存储即可）
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }

    // 修改个人资料
    @PutMapping("/profile")
    public Result<UserLoginResponseDTO.UserDetailResponseDTO> updateProfile(
            @Valid @RequestBody com.itzw.assistant.DTO.command.UserUpdateProfileCommandDTO command) {
        Long userId = JwtTokenUtil.getCurrentUserId();
        return Result.success(userService.updateProfile(userId, command));
    }

    // 修改密码
    @PutMapping("/password")
    public Result<Void> updatePassword(
            @Valid @RequestBody com.itzw.assistant.DTO.command.UserPasswordUpdateCommandDTO command) {
        Long userId = JwtTokenUtil.getCurrentUserId();
        userService.updatePassword(userId, command);
        return Result.success();
    }
}
