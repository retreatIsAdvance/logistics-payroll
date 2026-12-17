package com.company.payroll.domain.scheme.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：薪资项已保存。
 * 携带业务信息：schemeId, versionNo, itemCount。
 */
public record SchemeItemsSaved(Instant occurredAt, String schemeId, String versionNo, int itemCount) implements DomainEvent {
}
