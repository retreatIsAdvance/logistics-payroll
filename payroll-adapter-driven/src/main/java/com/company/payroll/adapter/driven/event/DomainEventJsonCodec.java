package com.company.payroll.adapter.driven.event;

import com.company.payroll.adapter.driven.support.JsonSupport;
import com.company.payroll.domain.event.DomainEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Component;

/**
 * 领域事件 JSON 编解码器：把不可变事件记录序列化为带类型信息的信封，并在消费端还原为原事件对象。
 */
@Component
public class DomainEventJsonCodec {

    private static final String DOMAIN_EVENT_PACKAGE = "com.company.payroll.domain.";

    private final JsonSupport json;

    public DomainEventJsonCodec(JsonSupport json) {
        this.json = json;
    }

    /** 序列化事件信封；eventId 由发布端生成，供消费端幂等去重。 */
    public String encode(DomainEvent event, String eventId) {
        try {
            DomainEventEnvelope envelope = new DomainEventEnvelope(eventId, event.eventName(),
                    event.getClass().getName(), event.occurredAt().toString(), json.write(event));
            return json.write(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("领域事件序列化失败: " + event.eventName(), ex);
        }
    }

    /** 解析传输信封；格式非法时拒绝消息。 */
    public DomainEventEnvelope decode(String jsonText) {
        try {
            return json.read(jsonText, DomainEventEnvelope.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("领域事件消息格式非法", ex);
        }
    }

    /** 按信封中的类型还原领域事件；仅允许领域层事件类型，防止任意类型反序列化。 */
    public DomainEvent toEvent(DomainEventEnvelope envelope) {
        Class<?> type = resolveEventType(envelope.eventType());
        try {
            return (DomainEvent) json.read(envelope.payload(), type);
        } catch (JsonProcessingException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("领域事件反序列化失败: " + envelope.eventType(), ex);
        }
    }

    private Class<?> resolveEventType(String eventType) {
        if (eventType == null || !eventType.startsWith(DOMAIN_EVENT_PACKAGE)) {
            throw new IllegalArgumentException("非法领域事件类型: " + eventType);
        }
        try {
            Class<?> type = Class.forName(eventType);
            if (!DomainEvent.class.isAssignableFrom(type)) {
                throw new IllegalArgumentException("非法领域事件类型: " + eventType);
            }
            return type;
        } catch (ClassNotFoundException ex) {
            throw new IllegalArgumentException("非法领域事件类型: " + eventType, ex);
        }
    }
}
