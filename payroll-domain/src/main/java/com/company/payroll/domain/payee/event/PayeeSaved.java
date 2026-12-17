package com.company.payroll.domain.payee.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：计薪主体已保存。
 * 携带业务信息：payeeId, name, teamId。
 */
public record PayeeSaved(Instant occurredAt, String payeeId, String name, String teamId) implements DomainEvent {
}
