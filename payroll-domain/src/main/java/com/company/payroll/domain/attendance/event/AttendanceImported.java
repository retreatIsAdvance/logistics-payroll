package com.company.payroll.domain.attendance.event;

import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 领域事件：考勤记录已导入。
 * 携带业务信息：idempotencyKey, payeeId, date, status。
 */
public record AttendanceImported(Instant occurredAt, String idempotencyKey, String organizationId, String payeeId, LocalDate date, AttendanceStatus status) implements DomainEvent {
}
