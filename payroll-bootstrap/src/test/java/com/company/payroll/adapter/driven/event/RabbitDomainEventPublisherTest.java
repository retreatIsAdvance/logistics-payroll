package com.company.payroll.adapter.driven.event;

import com.company.payroll.adapter.driven.support.JsonSupport;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitDomainEventPublisherTest {

    @Test
    void publishes_persistent_json_message_to_exchange_with_event_name_routing_key() {
        RabbitTemplate template = mock(RabbitTemplate.class);
        DomainEventJsonCodec codec = new DomainEventJsonCodec(new JsonSupport());
        RabbitDomainEventPublisher publisher = new RabbitDomainEventPublisher(template, codec, "payroll.domain-events");
        PayslipConfirmed event = new PayslipConfirmed(Instant.parse("2026-12-16T02:00:00Z"),
                "PS-1", "P_ZS", new Period(PeriodType.MONTH, "2026-11"), new BigDecimal("3104.00"));
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);

        publisher.publish("evt-stable-1", event);

        verify(template).send(eq("payroll.domain-events"), eq("PayslipConfirmed"), sent.capture());
        Message message = sent.getValue();
        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        assertThat(message.getMessageProperties().getDeliveryMode())
                .isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(message.getMessageProperties().getMessageId()).isEqualTo("evt-stable-1");
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        DomainEventEnvelope envelope = codec.decode(body);
        assertThat(envelope.eventId()).isEqualTo("evt-stable-1");
        assertThat(codec.toEvent(envelope)).isEqualTo(event);
    }
}
