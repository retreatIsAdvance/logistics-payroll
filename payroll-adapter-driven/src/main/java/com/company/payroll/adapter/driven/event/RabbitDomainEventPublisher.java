package com.company.payroll.adapter.driven.event;

import com.company.payroll.domain.event.DomainEvent;
import com.company.payroll.domain.event.DomainEventPublisher;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * 领域事件发布的 RabbitMQ 被动适配器：把事件序列化为持久化 JSON 消息，按事件名路由到主题交换机，供多副本实例消费。
 */
@Component
@ConditionalOnProperty(name = "payroll.events.transport", havingValue = "rabbitmq")
public class RabbitDomainEventPublisher implements DomainEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final DomainEventJsonCodec codec;
    private final String exchange;

    public RabbitDomainEventPublisher(RabbitTemplate rabbitTemplate, DomainEventJsonCodec codec,
                                      @Value("${payroll.events.exchange:payroll.domain-events}") String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.codec = codec;
        this.exchange = exchange;
    }

    /** 以事件名为路由键发送持久化 JSON 消息；复用发件箱稳定事件 ID，重试投递保持同一幂等键。 */
    @Override
    public void publish(String eventId, DomainEvent event) {
        String messageId = eventId;
        MessageProperties properties = new MessageProperties();
        properties.setMessageId(messageId);
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setTimestamp(Date.from(event.occurredAt()));
        Message message = new Message(codec.encode(event, messageId).getBytes(StandardCharsets.UTF_8), properties);
        rabbitTemplate.send(exchange, event.eventName(), message);
    }
}
