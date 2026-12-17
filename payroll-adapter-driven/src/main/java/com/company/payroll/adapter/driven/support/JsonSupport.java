package com.company.payroll.adapter.driven.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

/**
 * 被动适配器共享的 JSON 读写组件：集中配置 Jackson 模块与开关，避免各编解码器各自建 ObjectMapper 导致行为漂移。
 */
@Component
public class JsonSupport {

    // 领域 record 的派生 isXxx() 会被 Jackson 多序列化出字段；领域禁注解，读取侧统一忽略未知字段
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    public String write(Object value) throws JsonProcessingException {
        return mapper.writeValueAsString(value);
    }

    public <T> T read(String json, Class<T> type) throws JsonProcessingException {
        return mapper.readValue(json, type);
    }
}
