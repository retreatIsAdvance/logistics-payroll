package com.company.payroll.application;

import com.company.payroll.application.event.DomainEventOutbox;
import com.company.payroll.application.event.OutboxMessage;
import com.company.payroll.domain.event.DomainEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 测试用内存发件箱：模拟待发/发送中/已发送状态、稳定事件 ID 与租约回收。 */
public class InMemoryDomainEventOutbox implements DomainEventOutbox {

    private static final long LEASE_SECONDS = 60;

    public record OutboxRow(String eventId, DomainEvent event, String status, int attempts, String lastError,
                            Instant sentAt) {
    }

    private static final class Row {
        String eventId;
        DomainEvent event;
        String status = "PENDING";
        int attempts;
        Instant nextAttemptAt;
        Instant leaseUntil;
        Instant sentAt;
        String lastError;
        long sequence;
    }

    private final Map<String, Row> rows = new LinkedHashMap<>();
    private long sequence;

    @Override
    public void append(String eventId, DomainEvent event) {
        Row row = new Row();
        row.eventId = eventId;
        row.event = event;
        row.nextAttemptAt = event.occurredAt();
        row.sequence = sequence++;
        rows.put(eventId, row);
    }

    @Override
    public List<OutboxMessage> claimDue(Instant now, int limit) {
        List<OutboxMessage> claimed = new ArrayList<>();
        rows.values().stream()
                .filter(row -> isClaimable(row, now))
                .sorted(Comparator.comparingLong(row -> row.sequence))
                .limit(limit)
                .forEach(row -> {
                    row.status = "SENDING";
                    row.leaseUntil = now.plusSeconds(LEASE_SECONDS);
                    claimed.add(new OutboxMessage(row.eventId, row.event, row.attempts));
                });
        return claimed;
    }

    private boolean isClaimable(Row row, Instant now) {
        if ("PENDING".equals(row.status)) {
            return !row.nextAttemptAt.isAfter(now);
        }
        return "SENDING".equals(row.status) && row.leaseUntil != null && row.leaseUntil.isBefore(now);
    }

    @Override
    public void markSent(String eventId, Instant sentAt) {
        Row row = rows.get(eventId);
        row.status = "SENT";
        row.sentAt = sentAt;
        row.leaseUntil = null;
    }

    @Override
    public void reschedule(OutboxMessage message, Instant nextAttemptAt, String error) {
        Row row = rows.get(message.eventId());
        row.status = "PENDING";
        row.attempts = message.attempts() + 1;
        row.nextAttemptAt = nextAttemptAt;
        row.leaseUntil = null;
        row.lastError = error;
    }

    public List<OutboxRow> rows() {
        return rows.values().stream()
                .map(row -> new OutboxRow(row.eventId, row.event, row.status, row.attempts, row.lastError, row.sentAt))
                .toList();
    }
}
