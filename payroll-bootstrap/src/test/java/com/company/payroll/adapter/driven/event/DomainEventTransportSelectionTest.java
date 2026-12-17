package com.company.payroll.adapter.driven.event;

import com.company.payroll.adapter.driven.support.JsonSupport;
import com.company.payroll.domain.event.DomainEventPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DomainEventTransportSelectionTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(RabbitDomainEventConfig.class, DomainEventJsonCodec.class,
                    JsonSupport.class, LocalDomainEventPublisher.class, RabbitDomainEventPublisher.class)
            .withBean(RabbitTemplate.class, () -> mock(RabbitTemplate.class));

    @Test
    void defaults_to_local_in_process_publisher() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(DomainEventPublisher.class);
            assertThat(context.getBean(DomainEventPublisher.class)).isInstanceOf(LocalDomainEventPublisher.class);
        });
    }

    @Test
    void switches_to_rabbitmq_publisher_by_configuration() {
        runner.withPropertyValues("payroll.events.transport=rabbitmq").run(context -> {
            assertThat(context).hasSingleBean(DomainEventPublisher.class);
            assertThat(context.getBean(DomainEventPublisher.class)).isInstanceOf(RabbitDomainEventPublisher.class);
        });
    }
}
