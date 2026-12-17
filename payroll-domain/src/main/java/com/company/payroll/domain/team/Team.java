package com.company.payroll.domain.team;

import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;

import java.time.LocalDate;
import java.util.List;

/**
 * 班组聚合根：项目点下的固定班组及成员（含角色与有效期），可按日期取有效成员。
 */
public record Team(String id, String organizationId, String name, List<TeamMember> members) {

    public Team {
        if (organizationId == null || organizationId.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "班组缺少组织");
        }
    }

    /** 取指定日期仍在任职有效期内的班组成员。 */
    public List<TeamMember> membersAt(LocalDate date) {
        return members.stream().filter(m -> m.effectiveOn(date)).toList();
    }
}
