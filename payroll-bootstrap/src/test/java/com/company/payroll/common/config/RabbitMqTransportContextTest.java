package com.company.payroll.common.config;

import com.company.payroll.adapter.driven.event.RabbitDomainEventPublisher;
import com.company.payroll.domain.event.DomainEventPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mqtransport;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false",
        "payroll.events.transport=rabbitmq",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class RabbitMqTransportContextTest {

    @Autowired
    DomainEventPublisher publisher;
    @Autowired
    TopicExchange domainEventExchange;
    @Autowired
    Queue domainEventQueue;

    @Test
    void rabbitmq_transport_wires_publisher_exchange_and_queue() {
        assertThat(publisher).isInstanceOf(RabbitDomainEventPublisher.class);
        assertThat(domainEventExchange.getName()).isEqualTo("payroll.domain-events");
        assertThat(domainEventQueue.getName()).isEqualTo("payroll.domain-events.q");
    }
}
