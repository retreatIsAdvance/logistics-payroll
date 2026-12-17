package com.company.payroll.adapter.driven.event;

import com.company.payroll.domain.event.DomainEvent;
import com.company.payroll.domain.event.DomainEventPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * 领域事件发布的本地适配器（单实例/开发默认）：把领域事件转换为 Spring 应用事件同步广播给本实例订阅监听器。
 */
@Component
@ConditionalOnProperty(name = "payroll.events.transport", havingValue = "local", matchIfMissing = true)
public class LocalDomainEventPublisher implements DomainEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public LocalDomainEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    /** 同步发布事件，并在当前线程通知本实例的订阅监听器；本地传输无需消息 ID。 */
    @Override
    public void publish(String eventId, DomainEvent event) {
        applicationEventPublisher.publishEvent(event);
    }
}
