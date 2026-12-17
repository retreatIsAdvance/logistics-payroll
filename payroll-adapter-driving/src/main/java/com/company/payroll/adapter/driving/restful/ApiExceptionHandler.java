package com.company.payroll.adapter.driving.restful;

import com.company.payroll.domain.common.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.io.IOException;
import java.time.DateTimeException;
import java.util.Map;

@RestControllerAdvice(basePackages = "com.company.payroll.adapter.driving.restful")
public class ApiExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<Map<String, String>> domain(DomainException e) {
        return ResponseEntity.badRequest().body(Map.of("type", e.type().name(), "message", e.getMessage()));
    }

    @ExceptionHandler({IllegalArgumentException.class, DateTimeException.class})
    public ResponseEntity<Map<String, String>> badRequest(RuntimeException e) {
        return ResponseEntity.badRequest().body(Map.of("type", "BAD_REQUEST", "message", String.valueOf(e.getMessage())));
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String, String>> io(IOException e) {
        return ResponseEntity.badRequest().body(Map.of("type", "IMPORT_VALIDATION",
                "message", "读取上传文件失败: " + e.getMessage()));
    }
}
