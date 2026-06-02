package com.chinadata.common;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public R<?> handleBiz(BizException e, HttpServletResponse res) {
        res.setStatus(e.getCode() >= 400 && e.getCode() < 600 ? e.getCode() : 400);
        return R.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<?> handleValid(MethodArgumentNotValidException e, HttpServletResponse res) {
        res.setStatus(400);
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(f -> f.getField() + " " + f.getDefaultMessage())
                .orElse("参数错误");
        return R.fail(400, msg);
    }

    @ExceptionHandler(Exception.class)
    public R<?> handleAll(Exception e, HttpServletResponse res) {
        log.error("[unhandled]", e);
        res.setStatus(500);
        return R.fail(500, e.getMessage() == null ? "服务器错误" : e.getMessage());
    }
}
