package com.company.payroll.domain.work;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.team.Team;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 作业记录聚合根：按幂等键唯一标识一条作业（工序、数量、单位、日期、班次与归属）；校验导入必填与冲销数量为负、冲销原因必填，并支持冲销/更正与归属查询。
 */
public record WorkRecord(IdempotencyKey key, String organizationId, Ownership ownership, String process, BigDecimal quantity, String unit,
                         LocalDate workDate, Shift shift, String cargoType, FactStatus status,
                         String reversalOf, String correctionReason) {

    /** 以新状态返回作业记录副本，状态迁移由导入/冲销/计价流程决定。 */
    public WorkRecord withStatus(FactStatus newStatus) {
        return new WorkRecord(key, organizationId, ownership, process, quantity, unit, workDate, shift, cargoType,
                newStatus, reversalOf, correctionReason);
    }

    public String sourceDocNo() {
        return key.sourceDocNo();
    }

    /** 是否携带纠错原因，用于识别更正与调整项来源。 */
    public boolean isCorrection() {
        return correctionReason != null && !correctionReason.isBlank();
    }

    /** 是否为指向原记录的冲销记录。 */
    public boolean isReversal() {
        return reversalOf != null && !reversalOf.isBlank();
    }

    /** 导入前校验必填项、冲销数量为负、普通作业数量为正与临时组非空。 */
    public void validateForImport() {
        if (organizationId == null || organizationId.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "作业记录缺少组织");
        }
        if (process == null || process.isBlank()
                || unit == null || unit.isBlank()
                || quantity == null || workDate == null) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "作业记录缺少工序/单位/数量/作业日期");
        }
        if (isReversal()) {
            if (quantity.signum() >= 0) {
                throw new DomainException(ExceptionType.IMPORT_VALIDATION, "冲销数量必须为负");
            }
        } else if (quantity.signum() <= 0) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "作业数量必须为正");
        }
        if (ownership != null && ownership.type() == OwnershipType.TEMP_GROUP && ownership.members().isEmpty()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "临时作业组成员为空");
        }
    }

    /** 冲销必须附纠错原因，缺失即拒绝。 */
    public void requireReversalReason() {
        if (isReversal() && !isCorrection()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "冲销必须附纠错原因");
        }
    }

    /** 按个人、固定班组有效期或临时组成员判定作业归属计薪主体。 */
    public boolean belongsTo(Payee payee, Map<String, Team> teams) {
        Ownership ownership = ownership();
        return switch (ownership.type()) {
            case PERSONAL -> ownership.isPersonal(payee.id());
            case TEAM -> payee.teamId() != null && payee.teamId().equals(ownership.teamId())
                    && teams.containsKey(ownership.teamId())
                    && teams.get(ownership.teamId()).membersAt(workDate).stream()
                    .anyMatch(m -> m.payeeId().equals(payee.id()));
            case TEMP_GROUP -> ownership.hasMember(payee.id());
        };
    }

    /** 解析参与分摊的成员：个人、固定班组当日在册成员或临时组成员。 */
    public List<GroupMember> members(Map<String, Team> teams) {
        Ownership ownership = ownership();
        return switch (ownership.type()) {
            case PERSONAL -> List.of(new GroupMember(ownership.payeeId(), "个人"));
            case TEAM -> {
                Team team = teams.get(ownership.teamId());
                if (team == null) {
                    throw new DomainException(ExceptionType.IMPORT_VALIDATION, "班组不存在: " + ownership.teamId());
                }
                yield team.membersAt(workDate).stream()
                        .map(m -> new GroupMember(m.payeeId(), m.role())).toList();
            }
            case TEMP_GROUP -> ownership.members();
        };
    }
}
