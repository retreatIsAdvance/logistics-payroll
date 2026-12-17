package com.company.payroll.domain.allocation.event;

import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：分摊规则已保存。
 * 携带业务信息：ruleId, method。
 */
public record AllocationRuleSaved(Instant occurredAt, String ruleId, AllocationMethod method) implements DomainEvent {
}
