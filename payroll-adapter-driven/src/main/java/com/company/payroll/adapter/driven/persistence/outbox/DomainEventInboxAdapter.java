package com.company.payroll.adapter.driven.persistence.outbox;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.application.event.DomainEventInbox;
import com.company.payroll.domain.common.ClockPort;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.time.Instant;

/**
 * 领域事件收件箱的 MyBatis-Plus 适配器：以“消费者 + 事件 ID”唯一键记录处理占位，重复投递被忽略。
 */
@Repository
public class DomainEventInboxAdapter implements DomainEventInbox {

    private final ProcessedDomainEventWriteMapper mapper;
    private final ClockPort clock;

    public DomainEventInboxAdapter(ProcessedDomainEventWriteMapper mapper, ClockPort clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public boolean markProcessed(String consumer, String eventId) {
        String key = consumer + ":" + eventId;
        if (mapper.selectById(key) != null) {
            return false;
        }
        try {
            mapper.insert(new ProcessedDomainEventWriteRow(key, consumer, eventId, clock.now()));
            return true;
        } catch (DataIntegrityViolationException ex) {
            return false;
        }
    }
}

@Mapper
interface ProcessedDomainEventWriteMapper extends BaseMapper<ProcessedDomainEventWriteRow> {
}

@TableName("processed_domain_event")
class ProcessedDomainEventWriteRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("consumer")
    public String consumer;

    @TableField("event_id")
    public String eventId;

    @TableField("processed_at")
    public Instant processedAt;

    public ProcessedDomainEventWriteRow() {
    }

    public ProcessedDomainEventWriteRow(String id, String consumer, String eventId, Instant processedAt) {
        this.id = id;
        this.consumer = consumer;
        this.eventId = eventId;
        this.processedAt = processedAt;
    }
}
