package com.company.payroll.domain.exception.event;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：异常记录已生成。
 * 携带业务信息：exceptionId, type, payeeId, period, refKey, message。
 */
public record ExceptionRaised(Instant occurredAt, String exceptionId, ExceptionType type, String payeeId, Period period, String refKey, String message) implements DomainEvent {
}
