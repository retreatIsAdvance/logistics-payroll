package com.company.payroll.application.event;

import com.company.payroll.domain.common.ClockPort;
import com.company.payroll.domain.event.DomainEventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * 发件箱中继器：定时及事务提交后领取待发事件，经发布端口投递；成功标记已发送，失败按指数退避重试。
 */
@Component
public class OutboxEventRelay {

    private static final long MAX_BACKOFF_SECONDS = 300;

    private final DomainEventOutbox outbox;
    private final DomainEventPublisher publisher;
    private final ClockPort clock;
    private final int batchSize;

    public OutboxEventRelay(DomainEventOutbox outbox, DomainEventPublisher publisher, ClockPort clock,
                            @Value("${payroll.events.outbox-batch-size:50}") int batchSize) {
        this.outbox = outbox;
        this.publisher = publisher;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    /** 领取并投递到期事件；事务独立，可安全地在提交后回调与定时任务中执行。 */
    @Scheduled(fixedDelayString = "${payroll.events.outbox-poll-ms:2000}")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public synchronized void dispatchPending() {
        Instant now = clock.now();
        for (OutboxMessage message : outbox.claimDue(now, batchSize)) {
            deliver(message, now);
        }
    }

    private void deliver(OutboxMessage message, Instant now) {
        try {
            publisher.publish(message.eventId(), message.event());
            outbox.markSent(message.eventId(), clock.now());
        } catch (RuntimeException ex) {
            outbox.reschedule(message, nextAttemptAt(now, message.attempts()), ex.getMessage());
        }
    }

    private Instant nextAttemptAt(Instant now, int attempts) {
        long seconds = Math.min(MAX_BACKOFF_SECONDS, 1L << Math.min(attempts, 8));
        return now.plusSeconds(seconds);
    }
}
