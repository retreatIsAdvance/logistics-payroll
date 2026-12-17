package com.company.payroll.application.party;

import com.company.payroll.domain.team.TeamMember;

import java.time.LocalDate;

public record TeamMemberResponse(String payeeId, String role, LocalDate effectiveFrom, LocalDate effectiveTo) {

    public static TeamMemberResponse from(TeamMember m) {
        return new TeamMemberResponse(m.payeeId(), m.role(), m.effectiveFrom(), m.effectiveTo());
    }

    public TeamMember toDomain() {
        return new TeamMember(payeeId, role, effectiveFrom, effectiveTo);
    }
}
