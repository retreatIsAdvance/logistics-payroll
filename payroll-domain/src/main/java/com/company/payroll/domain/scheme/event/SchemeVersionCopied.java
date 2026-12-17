package com.company.payroll.domain.scheme.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：方案版本已复制。
 * 携带业务信息：schemeId, sourceVersionNo, newVersionNo。
 */
public record SchemeVersionCopied(Instant occurredAt, String schemeId, String sourceVersionNo, String newVersionNo) implements DomainEvent {
}
