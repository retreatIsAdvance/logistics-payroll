package com.company.payroll.domain.tax.event;

import com.company.payroll.domain.common.Period;
import java.math.BigDecimal;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：外部税费已录入。
 * 携带业务信息：payeeId, period, tax, social。
 */
public record TaxSocialEntered(Instant occurredAt, String payeeId, Period period, BigDecimal tax, BigDecimal social) implements DomainEvent {
}
