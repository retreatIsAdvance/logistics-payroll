package com.company.payroll.adapter.driven.event;

import com.company.payroll.application.event.DomainEventInbox;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 领域事件的 RabbitMQ 消费桥接：解码 MQ 消息并转发为本地 Spring 事件，使订阅方与传输方式解耦。
 */
@Component
@ConditionalOnProperty(name = "payroll.events.transport", havingValue = "rabbitmq")
public class RabbitDomainEventConsumer {

    private static final String CONSUMER = "rabbit-audit";

    private final DomainEventJsonCodec codec;
    private final ApplicationEventPublisher localEvents;
    private final DomainEventInbox inbox;

    public RabbitDomainEventConsumer(DomainEventJsonCodec codec, ApplicationEventPublisher localEvents,
                                     DomainEventInbox inbox) {
        this.codec = codec;
        this.localEvents = localEvents;
        this.inbox = inbox;
    }

    /** 消费队列消息并按事件 ID 幂等去重，首次事件还原后通知本实例的订阅监听器。 */
    @RabbitListener(queues = "${payroll.events.queue:payroll.domain-events.q}")
    public void onMessage(Message message) {
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        DomainEventEnvelope envelope = codec.decode(body);
        if (inbox.markProcessed(CONSUMER, envelope.eventId())) {
            localEvents.publishEvent(codec.toEvent(envelope));
        }
    }
}
