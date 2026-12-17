package com.company.payroll.application.event;

import com.company.payroll.domain.event.DomainEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 领域事件读模型查询服务：订阅全部领域事件并在内存中保留最近记录，供页面查看事件流转结果。
 */
@Service
public class DomainEventQueryService {

    private static final int MAX_RECORDED = 200;

    private final List<DomainEvent> events = new ArrayList<>();

    /** 接收领域事件并保留最近记录，超过上限时丢弃最旧记录。 */
    @EventListener
    public synchronized void onDomainEvent(DomainEvent event) {
        events.add(event);
        if (events.size() > MAX_RECORDED) {
            events.remove(0);
        }
    }

    /** 最近事件视图（最新在前），最多返回 limit 条。 */
    public synchronized List<DomainEventView> recent(int limit) {
        int from = Math.max(0, events.size() - limit);
        List<DomainEventView> views = new ArrayList<>();
        for (int i = events.size() - 1; i >= from; i--) {
            DomainEvent event = events.get(i);
            views.add(new DomainEventView(event.eventName(), event.occurredAt(), event.toString()));
        }
        return List.copyOf(views);
    }

    /** 已记录事件列表（按发生顺序），供审计与测试使用。 */
    public synchronized List<DomainEvent> events() {
        return List.copyOf(events);
    }
}
