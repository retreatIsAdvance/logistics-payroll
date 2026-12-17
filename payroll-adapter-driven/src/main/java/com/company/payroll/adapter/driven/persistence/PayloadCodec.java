package com.company.payroll.adapter.driven.persistence;

import com.company.payroll.adapter.driven.support.JsonSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Component;

@Component
public class PayloadCodec {

    private final JsonSupport json;

    public PayloadCodec(JsonSupport json) {
        this.json = json;
    }

    public String write(Object value) {
        try {
            return json.write(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("聚合序列化失败", e);
        }
    }

    public <T> T read(String json, Class<T> type) {
        try {
            return this.json.read(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("聚合反序列化失败: " + type.getSimpleName(), e);
        }
    }
}
