package com.company.payroll.application.exception;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.exception.ExceptionType;

import java.time.Instant;

public record ExceptionResponse(String id, ExceptionType type, String payeeId, Period period, String refKey,
                                String message, ExceptionStatus status, String resolutionNote, Instant createdAt) {

    public static ExceptionResponse from(ExceptionRecord r) {
        return new ExceptionResponse(r.id(), r.type(), r.payeeId(), r.period(), r.refKey(), r.message(),
                r.status(), r.resolutionNote(), r.createdAt());
    }
}
