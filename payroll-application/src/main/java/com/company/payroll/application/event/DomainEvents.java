package com.company.payroll.application.event;

import com.company.payroll.domain.common.ClockPort;
import com.company.payroll.domain.event.DomainEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.UUID;

/**
 * 应用层领域事件发射器：统一时钟取事件发生时间，将事件写入与业务同事务的发件箱；
 * 事务内提交后触发中继投递，无事务时写入后立即尝试投递，保证业务提交与事件待发原子一致。
 */
@Component
public class DomainEvents {

    private final DomainEventOutbox outbox;
    private final OutboxEventRelay relay;
    private final ClockPort clock;

    public DomainEvents(DomainEventOutbox outbox, OutboxEventRelay relay, ClockPort clock) {
        this.outbox = outbox;
        this.relay = relay;
        this.clock = clock;
    }

    /** 当前时钟瞬间，用于事件发生时间与批次时间。 */
    public Instant now() {
        return clock.now();
    }

    /** 发布领域事件：同事务写入发件箱；事务内提交后触发中继，无事务时立即触发中继。 */
    public void publish(DomainEvent event) {
        outbox.append(UUID.randomUUID().toString(), event);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new AfterCommitOutboxDispatch(relay));
            return;
        }
        relay.dispatchPending();
    }
}
