package com.company.payroll.application.event;

import com.company.payroll.application.InMemoryDomainEventOutbox;
import com.company.payroll.application.RecordingDomainEventPublisher;
import com.company.payroll.domain.common.ClockPort;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.event.DomainEvent;
import com.company.payroll.domain.event.DomainEventPublisher;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxEventRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-16T02:00:00Z");

    @Test
    void broker_failure_keeps_event_pending_and_retry_delivers_with_same_event_id() {
        Instant[] now = {NOW};
        ClockPort clock = () -> now[0];
        InMemoryDomainEventOutbox outbox = new InMemoryDomainEventOutbox();
        FailOncePublisher publisher = new FailOncePublisher();
        OutboxEventRelay relay = new OutboxEventRelay(outbox, publisher, clock, 50);
        DomainEvents events = new DomainEvents(outbox, relay, clock);
        PayslipConfirmed event = sampleEvent();

        events.publish(event);

        assertThat(publisher.delivered()).isEmpty();
        assertThat(outbox.rows()).singleElement().satisfies(row -> {
            assertThat(row.status()).isEqualTo("PENDING");
            assertThat(row.attempts()).isEqualTo(1);
            assertThat(row.lastError()).contains("MQ down");
        });
        String eventId = outbox.rows().get(0).eventId();

        now[0] = now[0].plusSeconds(2);
        relay.dispatchPending();

        assertThat(publisher.delivered()).containsExactly(event);
        assertThat(publisher.deliveredEventIds()).containsExactly(eventId);
        assertThat(outbox.rows()).singleElement()
                .satisfies(row -> assertThat(row.status()).isEqualTo("SENT"));
    }

    @Test
    void expired_sending_lease_is_reclaimed_after_relay_crash_and_redelivered() {
        Instant[] now = {NOW};
        ClockPort clock = () -> now[0];
        InMemoryDomainEventOutbox outbox = new InMemoryDomainEventOutbox();
        RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();
        OutboxEventRelay relay = new OutboxEventRelay(outbox, publisher, clock, 50);
        PayslipConfirmed event = sampleEvent();
        outbox.append("evt-crash-1", event);
        outbox.claimDue(now[0], 10);

        assertThat(publisher.published()).isEmpty();

        now[0] = now[0].plusSeconds(61);
        relay.dispatchPending();

        assertThat(publisher.published()).containsExactly(event);
        assertThat(publisher.eventIds()).containsExactly("evt-crash-1");
        assertThat(outbox.rows()).singleElement()
                .satisfies(row -> assertThat(row.status()).isEqualTo("SENT"));
    }

    private PayslipConfirmed sampleEvent() {
        return new PayslipConfirmed(NOW, "PS-1", "P_ZS", new Period(PeriodType.MONTH, "2026-11"),
                new BigDecimal("3104.00"));
    }

    private static final class FailOncePublisher implements DomainEventPublisher {
        private final List<DomainEvent> delivered = new ArrayList<>();
        private final List<String> eventIds = new ArrayList<>();
        private boolean failed;

        @Override
        public void publish(String eventId, DomainEvent event) {
            if (!failed) {
                failed = true;
                throw new IllegalStateException("MQ down");
            }
            eventIds.add(eventId);
            delivered.add(event);
        }

        List<DomainEvent> delivered() {
            return delivered;
        }

        List<String> deliveredEventIds() {
            return eventIds;
        }
    }
}
