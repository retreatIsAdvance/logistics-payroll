package com.company.payroll.application.event;

import com.company.payroll.application.InMemoryDomainEventOutbox;
import com.company.payroll.application.RecordingDomainEventPublisher;
import com.company.payroll.domain.common.ClockPort;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DomainEventsTransactionTest {

    private static final Instant NOW = Instant.parse("2026-12-16T02:00:00Z");

    @Test
    void appends_to_outbox_immediately_and_dispatches_after_commit_when_transaction_active() {
        InMemoryDomainEventOutbox outbox = new InMemoryDomainEventOutbox();
        RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();
        ClockPort clock = () -> NOW;
        OutboxEventRelay relay = new OutboxEventRelay(outbox, publisher, clock, 50);
        DomainEvents events = new DomainEvents(outbox, relay, clock);
        PayslipConfirmed event = sampleEvent();

        TransactionSynchronizationManager.initSynchronization();
        try {
            events.publish(event);

            assertThat(outbox.rows()).singleElement()
                    .satisfies(row -> assertThat(row.status()).isEqualTo("PENDING"));
            assertThat(publisher.published()).isEmpty();

            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

            assertThat(publisher.published()).containsExactly(event);
            assertThat(outbox.rows()).singleElement()
                    .satisfies(row -> assertThat(row.status()).isEqualTo("SENT"));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void publishes_immediately_without_active_transaction() {
        InMemoryDomainEventOutbox outbox = new InMemoryDomainEventOutbox();
        RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();
        ClockPort clock = () -> NOW;
        OutboxEventRelay relay = new OutboxEventRelay(outbox, publisher, clock, 50);
        DomainEvents events = new DomainEvents(outbox, relay, clock);
        PayslipConfirmed event = sampleEvent();

        events.publish(event);

        assertThat(publisher.published()).containsExactly(event);
        assertThat(outbox.rows()).singleElement()
                .satisfies(row -> assertThat(row.status()).isEqualTo("SENT"));
    }

    private PayslipConfirmed sampleEvent() {
        return new PayslipConfirmed(NOW, "PS-1", "P_ZS", new Period(PeriodType.MONTH, "2026-11"),
                new BigDecimal("3104.00"));
    }
}
