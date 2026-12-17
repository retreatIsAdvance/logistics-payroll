package com.company.payroll.domain.scheme.item;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
/**
 * 外部传入项键：税费与社保，由外部手工录入金额后计入工资单。
 */
public enum ExternalKey {
    TAX, SOCIAL;

    public static ExternalKey from(String key) {
        for (ExternalKey k : values()) {
            if (k.name().equals(key)) {
                return k;
            }
        }
        throw new DomainException(ExceptionType.IMPORT_VALIDATION, "不支持的外部传入项键: " + key);
    }
}
