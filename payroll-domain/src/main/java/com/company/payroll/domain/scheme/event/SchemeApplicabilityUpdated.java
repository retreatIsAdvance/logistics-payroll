package com.company.payroll.domain.scheme.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：薪酬方案适用范围已更新。
 * 携带业务信息：schemeId, name。
 */
public record SchemeApplicabilityUpdated(Instant occurredAt, String schemeId, String name) implements DomainEvent {
}
