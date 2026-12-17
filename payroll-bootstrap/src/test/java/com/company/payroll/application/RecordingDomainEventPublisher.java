package com.company.payroll.application;

import com.company.payroll.domain.event.DomainEvent;
import com.company.payroll.domain.event.DomainEventPublisher;

import java.util.ArrayList;
import java.util.List;

/** 测试用事件发布器：记录所有已发布的领域事件，供用例断言。 */
public class RecordingDomainEventPublisher implements DomainEventPublisher {

    private final List<DomainEvent> published = new ArrayList<>();
    private final List<String> eventIds = new ArrayList<>();

    @Override
    public void publish(String eventId, DomainEvent event) {
        eventIds.add(eventId);
        published.add(event);
    }

    public List<DomainEvent> published() {
        return List.copyOf(published);
    }

    public List<String> eventIds() {
        return List.copyOf(eventIds);
    }

    public void clear() {
        published.clear();
        eventIds.clear();
    }
}
