package com.company.payroll.domain.common;


import com.company.payroll.domain.exception.ExceptionType;
/**
 * 领域异常：携带业务异常类型（方案解析、导入校验等），由适配器统一转换为用户可读提示。
 */
public class DomainException extends RuntimeException {

    private final ExceptionType type;

    /** 构造带业务异常类型的异常。 */
    public DomainException(ExceptionType type, String message) {
        super(message);
        this.type = type;
    }

    public ExceptionType type() {
        return type;
    }
}
