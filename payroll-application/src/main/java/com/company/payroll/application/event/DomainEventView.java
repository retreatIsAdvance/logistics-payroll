package com.company.payroll.application.event;

import java.time.Instant;

/**
 * 领域事件页面的只读展示条目：事件名、发生时间与业务载荷摘要。
 */
public record DomainEventView(String eventName, Instant occurredAt, String detail) {
}
