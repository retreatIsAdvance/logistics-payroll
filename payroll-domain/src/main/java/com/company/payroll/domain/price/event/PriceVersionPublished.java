package com.company.payroll.domain.price.event;

import java.math.BigDecimal;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 领域事件：单价新版本已发布。
 * 携带业务信息：ruleId, versionNo, unitPrice, effectiveFrom。
 */
public record PriceVersionPublished(Instant occurredAt, String ruleId, String versionNo, BigDecimal unitPrice, LocalDate effectiveFrom) implements DomainEvent {
}
