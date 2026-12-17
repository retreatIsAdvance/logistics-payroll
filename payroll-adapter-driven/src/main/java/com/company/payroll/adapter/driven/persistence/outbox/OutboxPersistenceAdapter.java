package com.company.payroll.adapter.driven.persistence.outbox;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.event.DomainEventJsonCodec;
import com.company.payroll.application.event.DomainEventOutbox;
import com.company.payroll.application.event.OutboxMessage;
import com.company.payroll.domain.event.DomainEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 事务性发件箱的 MyBatis-Plus 适配器：与业务共享本地事务写入，原子条件更新领取与租约回收，支持多实例并发中继。
 */
@Repository
public class OutboxPersistenceAdapter implements DomainEventOutbox {

    private static final String PENDING = "PENDING";
    private static final String SENDING = "SENDING";
    private static final String SENT = "SENT";
    private static final String DEAD = "DEAD";
    private static final long LEASE_SECONDS = 60;
    private static final int MAX_ERROR_LENGTH = 500;

    private final OutboxWriteMapper mapper;
    private final DomainEventJsonCodec codec;

    public OutboxPersistenceAdapter(OutboxWriteMapper mapper, DomainEventJsonCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public void append(String eventId, DomainEvent event) {
        OutboxWriteRow row = new OutboxWriteRow();
        row.id = eventId;
        row.eventName = event.eventName();
        row.eventType = event.getClass().getName();
        row.status = PENDING;
        row.occurredAt = event.occurredAt();
        row.createdAt = event.occurredAt();
        row.nextAttemptAt = event.occurredAt();
        row.payload = codec.encode(event, eventId);
        mapper.insertOrUpdate(row);
    }

    @Override
    public List<OutboxMessage> claimDue(Instant now, int limit) {
        mapper.releaseExpiredLeases(now);
        List<OutboxMessage> claimed = new ArrayList<>();
        List<OutboxWriteRow> due = mapper.selectList(Wrappers.<OutboxWriteRow>query()
                .eq("status", PENDING)
                .le("next_attempt_at", now)
                .orderByAsc("created_at", "id")
                .last("limit " + limit));
        for (OutboxWriteRow candidate : due) {
            if (mapper.claim(candidate.id, now.plusSeconds(LEASE_SECONDS)) == 1) {
                claimCandidate(candidate, claimed);
            }
        }
        return claimed;
    }

    private void claimCandidate(OutboxWriteRow candidate, List<OutboxMessage> claimed) {
        try {
            DomainEvent event = codec.toEvent(codec.decode(candidate.payload));
            claimed.add(new OutboxMessage(candidate.id, event, candidate.attempts));
        } catch (RuntimeException ex) {
            Optional.ofNullable(mapper.selectById(candidate.id))
                    .ifPresent(row -> markDead(row, ex.getMessage()));
        }
    }

    private void markDead(OutboxWriteRow row, String error) {
        row.status = DEAD;
        row.leaseUntil = null;
        row.lastError = truncate(error);
        mapper.updateById(row);
    }

    @Override
    public void markSent(String eventId, Instant sentAt) {
        mapper.markSent(eventId, sentAt);
    }

    @Override
    public void reschedule(OutboxMessage message, Instant nextAttemptAt, String error) {
        OutboxWriteRow row = Optional.ofNullable(mapper.selectById(message.eventId())).orElseThrow();
        row.status = PENDING;
        row.attempts = message.attempts() + 1;
        row.nextAttemptAt = nextAttemptAt;
        row.leaseUntil = null;
        row.lastError = truncate(error);
        mapper.updateById(row);
    }

    private String truncate(String error) {
        if (error == null) {
            return null;
        }
        return error.substring(0, Math.min(error.length(), MAX_ERROR_LENGTH));
    }
}

@Mapper
interface OutboxWriteMapper extends BaseMapper<OutboxWriteRow> {

    @Update("update domain_event_outbox set status = 'PENDING', lease_until = null "
            + "where status = 'SENDING' and lease_until < #{now}")
    int releaseExpiredLeases(@Param("now") Instant now);

    @Update("update domain_event_outbox set status = 'SENDING', lease_until = #{leaseUntil} "
            + "where id = #{id} and status = 'PENDING'")
    int claim(@Param("id") String id, @Param("leaseUntil") Instant leaseUntil);

    @Update("update domain_event_outbox set status = 'SENT', sent_at = #{sentAt} "
            + "where id = #{id} and status = 'SENDING'")
    int markSent(@Param("id") String id, @Param("sentAt") Instant sentAt);
}

@TableName("domain_event_outbox")
class OutboxWriteRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("event_name")
    public String eventName;

    @TableField("event_type")
    public String eventType;

    @TableField("status")
    public String status;

    @TableField("attempts")
    public int attempts;

    @TableField("occurred_at")
    public Instant occurredAt;

    @TableField("created_at")
    public Instant createdAt;

    @TableField("next_attempt_at")
    public Instant nextAttemptAt;

    @TableField(value = "lease_until", updateStrategy = FieldStrategy.ALWAYS)
    public Instant leaseUntil;

    @TableField(value = "sent_at", updateStrategy = FieldStrategy.ALWAYS)
    public Instant sentAt;

    @TableField(value = "last_error", updateStrategy = FieldStrategy.ALWAYS)
    public String lastError;

    @TableField("payload")
    public String payload;
}
