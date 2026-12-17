package com.company.payroll.application.party;

import com.company.payroll.domain.team.Team;

import java.util.List;

public record TeamResponse(String id, String organizationId, String name, List<TeamMemberResponse> members) {

    public static TeamResponse from(Team t) {
        return new TeamResponse(t.id(), t.organizationId(), t.name(),
                t.members().stream().map(TeamMemberResponse::from).toList());
    }
}
