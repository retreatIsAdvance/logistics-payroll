package com.company.payroll.application.event;

import com.company.payroll.domain.event.DomainEvent;

import java.time.Instant;
import java.util.List;

/**
 * 领域事件发件箱端口：与业务数据在同一本地事务写入待发事件，由中继器领取、投递并标记发送结果。
 */
public interface DomainEventOutbox {

    /** 在同一事务写入待发事件；eventId 为全局唯一消息标识，用于重试幂等与消费端去重。 */
    void append(String eventId, DomainEvent event);

    /** 领取已到期的事件并设置发送租约；到期未发送的旧租约可被重新领取（至少一次投递）。 */
    List<OutboxMessage> claimDue(Instant now, int limit);

    /** 标记事件已成功投递。 */
    void markSent(String eventId, Instant sentAt);

    /** 投递失败后重置为待发并按退避时间重试。 */
    void reschedule(OutboxMessage message, Instant nextAttemptAt, String error);
}
