package com.company.payroll.adapter.driven.event;

/**
 * 领域事件跨进程传输信封：携带消息 ID（消费端幂等去重键）、事件名、事件类型与发生时间。
 */
public record DomainEventEnvelope(String eventId, String eventName, String eventType, String occurredAt, String payload) {
}
