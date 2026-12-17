package com.company.payroll.domain.scheme.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 领域事件：方案版本已发布。
 * 携带业务信息：schemeId, versionNo, effectiveFrom, itemCount。
 */
public record SchemeVersionPublished(Instant occurredAt, String schemeId, String versionNo, LocalDate effectiveFrom, int itemCount) implements DomainEvent {
}
