package com.company.payroll.adapter.driving.web.support;

import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.io.IOException;
import java.time.DateTimeException;

@ControllerAdvice(basePackages = "com.company.payroll.adapter.driving.web")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(WebExceptionHandler.class);
    private final WebLabels labels;

    public WebExceptionHandler(WebLabels labels) {
        this.labels = labels;
    }

    @ExceptionHandler(DomainException.class)
    public ModelAndView domain(DomainException e) {
        return errorPage(labels.exceptionType(e.type()), e.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, DateTimeException.class})
    public ModelAndView badRequest(RuntimeException e) {
        return errorPage("请求参数错误", String.valueOf(e.getMessage()));
    }

    @ExceptionHandler(IOException.class)
    public ModelAndView io(IOException e) {
        return errorPage(labels.exceptionType(ExceptionType.IMPORT_VALIDATION), "读取上传文件失败: " + e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView unexpected(Exception e) {
        log.error("页面请求处理失败", e);
        String message = e.getMessage() == null || e.getMessage().isBlank()
                ? e.getClass().getSimpleName() : e.getMessage();
        return errorPage("系统异常", message);
    }

    private ModelAndView errorPage(String type, String message) {
        ModelAndView mav = new ModelAndView("error");
        mav.setStatus(HttpStatus.BAD_REQUEST);
        mav.addObject("type", type);
        mav.addObject("message", message);
        return mav;
    }
}
