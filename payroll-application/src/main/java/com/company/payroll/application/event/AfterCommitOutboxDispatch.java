package com.company.payroll.application.event;

import org.springframework.transaction.support.TransactionSynchronization;

/**
 * 事务提交后的发件箱触发回调：业务事务成功提交后立即尝试中继，未发送成功的记录仍留在发件箱等待重试。
 */
final class AfterCommitOutboxDispatch implements TransactionSynchronization {

    private final OutboxEventRelay relay;

    AfterCommitOutboxDispatch(OutboxEventRelay relay) {
        this.relay = relay;
    }

    @Override
    public void afterCommit() {
        relay.dispatchPending();
    }
}
