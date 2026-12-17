package com.company.payroll.domain.work.event;

import java.math.BigDecimal;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 领域事件：作业记录已导入。
 * 携带业务信息：idempotencyKey, workDate, quantity, unit, status。
 */
public record WorkRecordImported(Instant occurredAt, String idempotencyKey, String organizationId, LocalDate workDate, BigDecimal quantity, String unit, FactStatus status) implements DomainEvent {
}
