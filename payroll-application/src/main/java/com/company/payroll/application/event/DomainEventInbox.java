package com.company.payroll.application.event;

/**
 * 领域事件收件箱端口：消费端按“消费者 + 事件 ID”幂等去重，重复投递直接忽略。
 */
public interface DomainEventInbox {

    /** 占位处理记录；首次处理返回 true，重复事件返回 false。 */
    boolean markProcessed(String consumer, String eventId);
}
