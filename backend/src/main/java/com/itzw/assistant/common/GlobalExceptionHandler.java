package com.itzw.assistant.common;

import com.itzw.assistant.exception.BusinessException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 处理参数校验异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<String> handleException(MethodArgumentNotValidException e, HttpServletResponse response) {

        // 处理异常数据
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.error(ResultCode.PARAM_ERROR.getCode(), message, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<String> handleMissingParam(MissingServletRequestParameterException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.error(ResultCode.PARAM_MISSING.getCode(), "缺少必要参数：" + e.getParameterName(), null);
    }

    // 处理业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e, HttpServletResponse response) {
        // 登录态相关错误统一返回 401，前端据此清理登录态并跳转登录页
        if (ResultCode.ACCESS_UNAUTHORIZED.getCode().equals(e.getCode())
                || ResultCode.TOKEN_INVALID.getCode().equals(e.getCode())
                || ResultCode.TOKEN_EXPIRED.getCode().equals(e.getCode())) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        } else if (ResultCode.AUTHORIZED_ERROR.getCode().equals(e.getCode())) {
            // 权限不足（如普通用户访问后台接口）返回 403，前端不清登录态
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        } else {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
        return Result.error(e.getCode(), e.getMessage(), e.getData());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<?> handleUploadSize(MaxUploadSizeExceededException e, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.error(ResultCode.FILE_SIZE_EXCEEDED.getCode(), "图片太大，请上传 10MB 以内的图片", null);
    }

    // 路径变量/查询参数类型不匹配（例如把 "session_6" 传给 Long 参数），属于请求参数问题而非服务端故障
    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    public Result<?> handleTypeMismatch(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException e,
                                        HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.error(ResultCode.PARAM_ERROR.getCode(),
                "参数「" + e.getName() + "」格式不正确", null);
    }

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public Result<?> handleNotReadable(org.springframework.http.converter.HttpMessageNotReadableException e,
                                       HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return Result.error(ResultCode.PARAM_ERROR.getCode(), "请求体格式不正确，请检查后重试", null);
    }

    // 兜底：未捕获异常，避免把堆栈直接抛给前端
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e, HttpServletResponse response) {
        log.error("未捕获的服务器异常: {}", e.getMessage(), e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        return Result.error(ResultCode.SYSTEM_ERROR.getCode(), "服务器开小差了，请稍后再试", null);
    }

    // 静态资源不存在：Spring 7 对缺失资源抛 NoResourceFoundException，
    // 必须单独处理返回 404，否则会被上面的兜底逻辑误报成 500
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public Result<?> handleNoResource(org.springframework.web.servlet.resource.NoResourceFoundException e,
                                      HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        return Result.error("404", "资源不存在", null);
    }
}
