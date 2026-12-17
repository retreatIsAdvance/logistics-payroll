package com.company.payroll.domain.paydetail.event;

import java.math.BigDecimal;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：调整项已计入。
 * 携带业务信息：runId, runVersion, payeeId, amount, reason, sourceRef。
 */
public record AdjustmentIncluded(Instant occurredAt, String runId, int runVersion, String payeeId, BigDecimal amount, String reason, String sourceRef) implements DomainEvent {
}
