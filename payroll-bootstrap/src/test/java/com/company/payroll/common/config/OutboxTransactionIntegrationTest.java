package com.company.payroll.common.config;

import com.company.payroll.application.event.DomainEventInbox;
import com.company.payroll.application.event.DomainEventOutbox;
import com.company.payroll.application.event.OutboxMessage;
import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:outboxit;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false",
        "payroll.events.outbox-poll-ms=3600000"
})
class OutboxTransactionIntegrationTest {

    @Autowired
    DomainEvents events;
    @Autowired
    DomainEventInbox inbox;
    @Autowired
    DomainEventOutbox outbox;
    @Autowired
    DomainEventAuditListener audit;
    @Autowired
    PlatformTransactionManager transactionManager;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void rolled_back_business_transaction_leaves_no_outbox_row_and_publishes_nothing() {
        PayslipConfirmed event = event("P_ROLLBACK");

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            events.publish(event);
            status.setRollbackOnly();
        });

        assertThat(outboxCount("P_ROLLBACK")).isZero();
        assertThat(audit.events()).noneMatch(event::equals);
    }

    @Test
    void committed_transaction_persists_outbox_row_then_after_commit_delivers_and_marks_sent() {
        PayslipConfirmed event = event("P_COMMIT");

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> events.publish(event));

        assertThat(audit.events()).contains(event);
        assertThat(jdbc.queryForObject(
                "select status from domain_event_outbox where payload like '%P_COMMIT%'", String.class))
                .isEqualTo("SENT");
    }

    @Test
    void outbox_claim_is_exclusive_and_expired_lease_is_reclaimed() {
        Instant t0 = Instant.parse("2026-12-16T03:00:00Z");
        PayslipConfirmed event = event("P_LEASE");
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> outbox.append("evt-lease-1", event));

        List<OutboxMessage> first = inTx(status -> outbox.claimDue(t0, 10));
        List<OutboxMessage> concurrent = inTx(status -> outbox.claimDue(t0, 10));
        List<OutboxMessage> reclaimed = inTx(status -> outbox.claimDue(t0.plusSeconds(61), 10));
        new TransactionTemplate(transactionManager)
                .executeWithoutResult(status -> outbox.markSent("evt-lease-1", t0.plusSeconds(62)));

        assertThat(first).extracting(OutboxMessage::eventId).containsExactly("evt-lease-1");
        assertThat(concurrent).isEmpty();
        assertThat(reclaimed).extracting(OutboxMessage::eventId).containsExactly("evt-lease-1");
        assertThat(reclaimed.get(0).event()).isEqualTo(event);
        List<OutboxMessage> afterSent = inTx(status -> outbox.claimDue(t0.plusSeconds(120), 10));
        assertThat(afterSent).isEmpty();
    }

    @Test
    void inbox_marks_event_once_per_consumer_and_event_id() {
        assertThat(inbox.markProcessed("unit-consumer", "evt-1")).isTrue();
        assertThat(inbox.markProcessed("unit-consumer", "evt-1")).isFalse();
        assertThat(inbox.markProcessed("other-consumer", "evt-1")).isTrue();
    }

    private <T> T inTx(TransactionCallback<T> action) {
        return new TransactionTemplate(transactionManager).execute(action);
    }

    private int outboxCount(String payeeId) {
        Integer count = jdbc.queryForObject(
                "select count(*) from domain_event_outbox where payload like ?", Integer.class, "%" + payeeId + "%");
        return count == null ? 0 : count;
    }

    private PayslipConfirmed event(String payeeId) {
        return new PayslipConfirmed(Instant.parse("2026-12-16T02:00:00Z"), "PS-" + payeeId, payeeId,
                new Period(PeriodType.MONTH, "2026-11"), new BigDecimal("3104.00"));
    }
}
