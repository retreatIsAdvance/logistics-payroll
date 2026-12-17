package com.company.payroll.domain.exception.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：异常记录已处理。
 * 携带业务信息：exceptionId, note。
 */
public record ExceptionResolved(Instant occurredAt, String exceptionId, String note) implements DomainEvent {
}
