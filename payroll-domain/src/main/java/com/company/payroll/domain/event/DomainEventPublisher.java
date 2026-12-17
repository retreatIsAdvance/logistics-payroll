package com.company.payroll.domain.event;

/**
 * 领域事件发布端口：领域/应用层只依赖该端口发布事件，具体分发实现由被动适配器提供。
 */
public interface DomainEventPublisher {

    /** 发布一个领域事件给所有订阅方；eventId 为发件箱稳定消息标识，供重试与幂等去重。 */
    void publish(String eventId, DomainEvent event);
}
