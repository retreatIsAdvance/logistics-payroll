package com.company.payroll.domain.work.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：作业已冲销。
 * 携带业务信息：originalKey, reversalKey, reason。
 */
public record WorkRecordReversed(Instant occurredAt, String originalKey, String reversalKey, String reason) implements DomainEvent {
}
