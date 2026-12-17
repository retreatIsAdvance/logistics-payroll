package com.company.payroll.application.fact;

import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.payee.PayeeRepository;
import com.company.payroll.domain.team.TeamRepository;
import com.company.payroll.domain.work.WorkRecord;
import org.springframework.stereotype.Component;

/**
 * 作业归属存在性校验协作者：跨聚合检查个人、固定班组或临时作业组成员是否已存在。
 */
@Component
public class OwnershipExistenceChecker {

    private final PayeeRepository payeeRepo;
    private final TeamRepository teamRepo;

    public OwnershipExistenceChecker(PayeeRepository payeeRepo, TeamRepository teamRepo) {
        this.payeeRepo = payeeRepo;
        this.teamRepo = teamRepo;
    }

    /** 按作业归属类型校验引用对象存在，不存在即拒绝导入。 */
    void requireExists(WorkRecord record) {
        switch (record.ownership().type()) {
            case PERSONAL -> requirePayeeExists(record.ownership().payeeId());
            case TEAM -> requireTeamMatchesOrganization(record);
            case TEMP_GROUP -> record.ownership().members()
                    .forEach(member -> requirePayeeExists(member.payeeId()));
        }
    }

    void requirePayeeExists(String payeeId) {
        if (payeeRepo.findById(payeeId).isEmpty()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "计薪主体不存在: " + payeeId);
        }
    }

    private void requireTeamMatchesOrganization(WorkRecord record) {
        com.company.payroll.domain.team.Team team = teamRepo.findById(record.ownership().teamId())
                .orElseThrow(() -> new DomainException(ExceptionType.IMPORT_VALIDATION,
                        "班组不存在: " + record.ownership().teamId()));
        if (!team.organizationId().equals(record.organizationId())) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "作业组织与班组所属组织不一致: " + record.organizationId() + " != " + team.organizationId());
        }
    }
}
