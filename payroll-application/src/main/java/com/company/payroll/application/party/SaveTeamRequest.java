package com.company.payroll.application.party;

import com.company.payroll.domain.team.Team;

import java.util.List;

public record SaveTeamRequest(String id, String organizationId, String name, List<TeamMemberResponse> members) {

    public static SaveTeamRequest from(Team t) {
        return new SaveTeamRequest(t.id(), t.organizationId(), t.name(),
                t.members().stream().map(TeamMemberResponse::from).toList());
    }

    public Team toDomain() {
        return new Team(id, organizationId, name, members == null ? List.of()
                : members.stream().map(TeamMemberResponse::toDomain).toList());
    }
}
