package com.company.payroll.application.event;

import com.company.payroll.domain.event.DomainEvent;

/**
 * 发件箱中已被中继器领取的一条事件：携带稳定事件 ID、领域事件与已失败次数。
 */
public record OutboxMessage(String eventId, DomainEvent event, int attempts) {
}
