package com.company.payroll.domain.scheme.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：薪酬方案已创建。
 * 携带业务信息：schemeId, name, versionNo。
 */
public record SchemeCreated(Instant occurredAt, String schemeId, String name, String versionNo) implements DomainEvent {
}
