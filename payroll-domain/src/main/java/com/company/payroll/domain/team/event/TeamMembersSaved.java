package com.company.payroll.domain.team.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;
import java.util.List;

/**
 * 领域事件：班组成员已保存。
 * 携带业务信息：teamId, organizationId, memberCount, memberPayeeIds。
 */
public record TeamMembersSaved(Instant occurredAt, String teamId, String organizationId, int memberCount, List<String> memberPayeeIds) implements DomainEvent {
}
