package com.company.payroll.common.config;

import com.company.payroll.application.event.DomainEventQueryService;
import com.company.payroll.domain.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 领域事件审计订阅方：把所有已发布领域事件输出到日志，并复用事件读模型清单供演示与测试验证事件确已发出。
 */
@Component
public class DomainEventAuditListener {

    private static final Logger log = LoggerFactory.getLogger(DomainEventAuditListener.class);

    private final DomainEventQueryService eventQueries;

    public DomainEventAuditListener(DomainEventQueryService eventQueries) {
        this.eventQueries = eventQueries;
    }

    /** 接收任意领域事件并记录事件名、发生时间与载荷。 */
    @EventListener
    public void onDomainEvent(DomainEvent event) {
        log.info("领域事件 {} 发生于 {}: {}", event.eventName(), event.occurredAt(), event);
    }

    /** 已记录的事件列表（按发布顺序）。 */
    public List<DomainEvent> events() {
        return eventQueries.events();
    }
}
