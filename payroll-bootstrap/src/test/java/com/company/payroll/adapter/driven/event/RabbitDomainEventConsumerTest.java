package com.company.payroll.adapter.driven.event;

import com.company.payroll.adapter.driven.support.JsonSupport;
import com.company.payroll.application.event.DomainEventInbox;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RabbitDomainEventConsumerTest {

    private final DomainEventJsonCodec codec = new DomainEventJsonCodec(new JsonSupport());

    @Test
    void dispatches_decoded_mq_event_to_local_spring_listeners() {
        ApplicationEventPublisher localEvents = mock(ApplicationEventPublisher.class);
        DomainEventInbox inbox = mock(DomainEventInbox.class);
        when(inbox.markProcessed("rabbit-audit", "evt-1")).thenReturn(true);
        RabbitDomainEventConsumer consumer = new RabbitDomainEventConsumer(codec, localEvents, inbox);
        PayslipConfirmed event = sampleEvent();

        consumer.onMessage(message(event, "evt-1"));

        verify(localEvents).publishEvent(event);
    }

    @Test
    void duplicate_redelivery_with_same_event_id_is_ignored() {
        ApplicationEventPublisher localEvents = mock(ApplicationEventPublisher.class);
        DomainEventInbox inbox = mock(DomainEventInbox.class);
        when(inbox.markProcessed("rabbit-audit", "evt-1")).thenReturn(false);
        RabbitDomainEventConsumer consumer = new RabbitDomainEventConsumer(codec, localEvents, inbox);

        consumer.onMessage(message(sampleEvent(), "evt-1"));

        verify(localEvents, never()).publishEvent(sampleEvent());
    }

    private PayslipConfirmed sampleEvent() {
        return new PayslipConfirmed(Instant.parse("2026-12-16T02:00:00Z"),
                "PS-1", "P_ZS", new Period(PeriodType.MONTH, "2026-11"), new BigDecimal("3104.00"));
    }

    private Message message(PayslipConfirmed event, String eventId) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(codec.encode(event, eventId).getBytes(StandardCharsets.UTF_8), props);
    }
}
