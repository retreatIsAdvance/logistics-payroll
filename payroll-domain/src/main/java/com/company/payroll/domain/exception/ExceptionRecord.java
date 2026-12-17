package com.company.payroll.domain.exception;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Period;
import java.time.Instant;

/**
 * 异常记录聚合根：记录计薪过程中无法自动处理的业务异常；处理必须填写说明并置为已处理。
 */
public record ExceptionRecord(String id, ExceptionType type, String payeeId, Period period, String refKey,
                              String message, ExceptionStatus status, String resolutionNote, Instant createdAt) {

    /** 处理异常：必须填写处理说明，并置为已处理。 */
    public ExceptionRecord resolve(String note) {
        if (note == null || note.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "处理说明必填");
        }
        return new ExceptionRecord(id, type, payeeId, period, refKey, message, ExceptionStatus.RESOLVED, note, createdAt);
    }
}
