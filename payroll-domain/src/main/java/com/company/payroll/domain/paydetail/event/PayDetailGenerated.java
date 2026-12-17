package com.company.payroll.domain.paydetail.event;

import java.math.BigDecimal;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：计价明细已生成。
 * 携带业务信息：runId, runVersion, payeeId, payItemId, sourceType, quantity, amount。
 */
public record PayDetailGenerated(Instant occurredAt, String runId, int runVersion, String payeeId, String payItemId, DetailSourceType sourceType, BigDecimal quantity, BigDecimal amount) implements DomainEvent {
}
