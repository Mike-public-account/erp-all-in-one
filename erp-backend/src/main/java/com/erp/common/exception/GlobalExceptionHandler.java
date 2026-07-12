package com.erp.common.exception;

import com.erp.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import javax.validation.ConstraintViolation;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.validation.ConstraintViolationException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 业务自定义异常
    @org.springframework.web.bind.annotation.ExceptionHandler(BusinessException.class)
    public R<?> handleBusinessException(BusinessException e) {
        log.error("业务异常：{}", e.getMessage());
        return R.fail(e.getCode(), e.getMessage());
    }

    // @RequestBody JSON DTO校验失败
    @org.springframework.web.bind.annotation.ExceptionHandler(MethodArgumentNotValidException.class)
    public R<?> handleValidException(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        log.error("JSON参数校验失败：{}", msg);
        return R.fail(HttpStatus.BAD_REQUEST.value(), msg);
    }

    // @RequestParam / @PathVariable 单参数校验
    @org.springframework.web.bind.annotation.ExceptionHandler(ConstraintViolationException.class)
    public R<?> handleConstraintException(ConstraintViolationException e) {
        String msg = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("；"));
        log.error("路径/表单参数校验失败：{}", msg);
        return R.fail(HttpStatus.BAD_REQUEST.value(), msg);
    }

    // 表单提交 BindException
    @org.springframework.web.bind.annotation.ExceptionHandler(BindException.class)
    public R<?> handleBindException(BindException e) {
        String msg = e.getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        log.error("表单参数校验失败：{}", msg);
        return R.fail(HttpStatus.BAD_REQUEST.value(), msg);
    }

    // 参数类型转换异常（如 String 转 Long 失败）
    @org.springframework.web.bind.annotation.ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public R<?> handleTypeMismatchException(MethodArgumentTypeMismatchException e) {
        String fieldName = e.getName();
        String value = e.getValue() != null ? e.getValue().toString() : "null";
        Class<?> requiredType = e.getRequiredType();
        String typeName = requiredType != null ? requiredType.getSimpleName() : "";
        String msg = String.format("参数 '%s' 的值 '%s' 类型不正确，期望类型：%s", fieldName, value, typeName);
        log.error("参数类型转换异常：{}", msg);
        return R.fail(HttpStatus.BAD_REQUEST.value(), msg);
    }

    // 数据库完整性约束异常（如字段为null、唯一约束冲突等）
    @org.springframework.web.bind.annotation.ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public R<?> handleDataIntegrityViolationException(org.springframework.dao.DataIntegrityViolationException e) {
        String msg = "数据库操作失败";
        String detailMessage = e.getMessage();
        
        // 提取更具体的错误信息
        if (detailMessage != null) {
            // 处理 Column cannot be null
            if (detailMessage.contains("cannot be null")) {
                Pattern pattern = Pattern.compile("Column '([^']+)'");
                Matcher matcher = pattern.matcher(detailMessage);
                if (matcher.find()) {
                    msg = "字段 '" + matcher.group(1) + "' 不能为空";
                }
            }
            // 处理 Duplicate entry
            else if (detailMessage.contains("Duplicate entry")) {
                Pattern pattern = Pattern.compile("Duplicate entry '([^']+)'");
                Matcher matcher = pattern.matcher(detailMessage);
                if (matcher.find()) {
                    msg = "数据已存在：" + matcher.group(1);
                }
            }
            // 处理 foreign key constraint
            else if (detailMessage.contains("foreign key constraint")) {
                msg = "关联数据不存在或不允许删除";
            }
        }
        log.error("数据库完整性约束异常：{}", detailMessage);
        return R.fail(HttpStatus.BAD_REQUEST.value(), msg);
    }

    // 全局未知异常兜底
    @org.springframework.web.bind.annotation.ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e) {
        log.error("系统未知异常", e);
        return R.fail(500, "服务器内部错误，请联系管理员");
    }
}