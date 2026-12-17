package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Shift;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AttendanceSourceResponse(IdempotencyKey key, String organizationId, String payeeId,
                                       LocalDate date, Shift shift, AttendanceStatus status,
                                       BigDecimal hours, BigDecimal days, BigDecimal scheduledDays) {

    public static AttendanceSourceResponse from(AttendanceRecord a) {
        return new AttendanceSourceResponse(a.key(), a.organizationId(), a.payeeId(), a.date(), a.shift(),
                a.status(), a.hours(), a.days(), a.scheduledDays());
    }
}
