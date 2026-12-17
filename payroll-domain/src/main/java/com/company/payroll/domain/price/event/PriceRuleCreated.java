package com.company.payroll.domain.price.event;

import com.company.payroll.domain.common.Shift;
import java.math.BigDecimal;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：单价规则已创建。
 * 携带业务信息：ruleId, process, unit, shift, unitPrice。
 */
public record PriceRuleCreated(Instant occurredAt, String ruleId, String process, String unit, Shift shift, BigDecimal unitPrice) implements DomainEvent {
}
