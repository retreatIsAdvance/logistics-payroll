package com.company.payroll.domain.event;

import java.time.Instant;

/**
 * 领域事件：业务已经发生的完成时事实的建模契约。
 * 具体事件以不可变 record 定义在所属模块的 event 子包中，至少携带发生时间与业务标识信息。
 */
public interface DomainEvent {

    /** 事件发生时间，由应用层统一时钟在触发点记录。 */
    Instant occurredAt();

    /** 事件名，默认取事件类型简单类名；与 model.md 领域事件表一一对应。 */
    default String eventName() {
        return getClass().getSimpleName();
    }
}
