package com.company.payroll.application.party;

import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.payee.PayeeRepository;
import com.company.payroll.domain.payee.event.PayeeSaved;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamRepository;
import com.company.payroll.domain.team.TeamMember;
import com.company.payroll.domain.team.event.TeamMembersSaved;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 计薪主体与班组管理命令服务：保存计薪主体与固定班组；领域事件「计薪主体已保存」「班组成员已保存」触发点。
 */
@Service
public class PartyAdminCommandService {

    private final PayeeRepository payeeRepo;
    private final TeamRepository teamRepo;
    private final DomainEvents events;

    public PartyAdminCommandService(PayeeRepository payeeRepo, TeamRepository teamRepo, DomainEvents events) {
        this.payeeRepo = payeeRepo;
        this.teamRepo = teamRepo;
        this.events = events;
    }

    @Transactional
    /** 保存计薪主体并触发计薪主体已保存事件。 */
    public PayeeResponse savePayee(SavePayeeRequest request) {
        Payee saved = payeeRepo.save(request.toDomain());
        // 领域事件：计薪主体已保存
        events.publish(new PayeeSaved(events.now(), saved.id(), saved.name(), saved.teamId()));
        return PayeeResponse.from(saved);
    }

    @Transactional
    /** 保存固定班组成员名册并触发班组成员已保存事件。 */
    public TeamResponse saveTeam(SaveTeamRequest request) {
        Team saved = teamRepo.save(request.toDomain());
        // 领域事件：班组成员已保存
        events.publish(new TeamMembersSaved(events.now(), saved.id(), saved.organizationId(), saved.members().size(),
                saved.members().stream().map(TeamMember::payeeId).toList()));
        return TeamResponse.from(saved);
    }
}
