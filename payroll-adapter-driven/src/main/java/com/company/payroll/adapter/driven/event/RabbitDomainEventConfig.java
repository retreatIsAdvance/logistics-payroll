package com.company.payroll.adapter.driven.event;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 领域事件拓扑：持久化主题交换机（事件名为路由键）、持久化消费队列与全事件绑定。
 */
@Configuration
@ConditionalOnProperty(name = "payroll.events.transport", havingValue = "rabbitmq")
public class RabbitDomainEventConfig {

    @Bean
    public TopicExchange domainEventExchange(@Value("${payroll.events.exchange:payroll.domain-events}") String exchange) {
        return ExchangeBuilder.topicExchange(exchange).durable(true).build();
    }

    @Bean
    public Queue domainEventQueue(@Value("${payroll.events.queue:payroll.domain-events.q}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    public Binding domainEventBinding(Queue domainEventQueue, TopicExchange domainEventExchange) {
        return BindingBuilder.bind(domainEventQueue).to(domainEventExchange).with("#");
    }
}
