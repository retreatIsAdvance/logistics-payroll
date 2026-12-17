package com.company.payroll.domain.work;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamMember;
import com.company.payroll.domain.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkRecordTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);

    @Test
    void valid_personal_work_record_passes_import_validation() {
        WorkRecord record = TestData.personalWork("DOC1", "1", "P1", "装卸", "3", "吨", DATE, Shift.DAY);
        assertThatCode(record::validateForImport).doesNotThrowAnyException();
    }

    @Test
    void organization_is_required_for_import() {
        WorkRecord noOrganization = new WorkRecord(TestData.key("DOC0", "1"), " ", Ownership.personal("P1"), "装卸",
                new BigDecimal("3"), "吨", DATE, Shift.DAY, null, FactStatus.VALIDATED, null, null);
        assertThatThrownBy(noOrganization::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("作业记录缺少组织");
    }

    @Test
    void missing_required_work_fields_are_rejected() {
        WorkRecord noProcess = new WorkRecord(TestData.key("DOC2", "1"), "S1", Ownership.personal("P1"), " ",
                new BigDecimal("3"), "吨", DATE, Shift.DAY, null, FactStatus.VALIDATED, null, null);
        assertThatThrownBy(noProcess::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("缺少工序/单位/数量/作业日期");

        WorkRecord noDate = new WorkRecord(TestData.key("DOC3", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("3"), "吨", null, Shift.DAY, null, FactStatus.VALIDATED, null, null);
        assertThatThrownBy(noDate::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("缺少工序/单位/数量/作业日期");
    }

    @Test
    void normal_work_record_requires_positive_quantity() {
        WorkRecord zero = TestData.personalWork("DOC4", "1", "P1", "装卸", "0", "吨", DATE, Shift.DAY);
        assertThatThrownBy(zero::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("作业数量必须为正");

        WorkRecord negative = TestData.personalWork("DOC5", "1", "P1", "装卸", "-1", "吨", DATE, Shift.DAY);
        assertThatThrownBy(negative::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("作业数量必须为正");
    }

    @Test
    void reversal_requires_negative_quantity_and_reason() {
        WorkRecord positiveReversal = new WorkRecord(TestData.key("DOC6", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("3"), "吨", DATE, Shift.DAY, null, FactStatus.VALIDATED,
                TestData.key("DOC1", "1").asString(), "数量录错");
        assertThatThrownBy(positiveReversal::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("冲销数量必须为负");

        WorkRecord validReversal = new WorkRecord(TestData.key("DOC7", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("-3"), "吨", DATE, Shift.DAY, null, FactStatus.VALIDATED,
                TestData.key("DOC1", "1").asString(), "数量录错");
        assertThatCode(validReversal::validateForImport).doesNotThrowAnyException();
        assertThatCode(validReversal::requireReversalReason).doesNotThrowAnyException();

        WorkRecord noReason = new WorkRecord(TestData.key("DOC8", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("-3"), "吨", DATE, Shift.DAY, null, FactStatus.VALIDATED,
                TestData.key("DOC1", "1").asString(), " ");
        assertThatThrownBy(noReason::requireReversalReason)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("冲销必须附纠错原因");
    }

    @Test
    void temp_group_requires_at_least_one_member() {
        WorkRecord emptyGroup = new WorkRecord(TestData.key("DOC9", "1"), "S1", Ownership.tempGroup(List.of()),
                "驾驶", new BigDecimal("100"), "公里", DATE, Shift.DAY, null, FactStatus.VALIDATED, null, null);
        assertThatThrownBy(emptyGroup::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("临时作业组成员为空");
    }

    @Test
    void personal_record_belongs_only_to_its_payee_and_members_is_self() {
        WorkRecord record = TestData.personalWork("DOC10", "1", "P1", "装卸", "3", "吨", DATE, Shift.DAY);
        Payee owner = new Payee("P1", "张三", EmploymentType.REGULAR, "装卸工", "S1", null, DATE, null);
        Payee other = new Payee("P2", "李四", EmploymentType.REGULAR, "装卸工", "S1", null, DATE, null);

        assertThat(record.belongsTo(owner, java.util.Map.of())).isTrue();
        assertThat(record.belongsTo(other, java.util.Map.of())).isFalse();
        assertThat(record.members(java.util.Map.of()))
                .containsExactly(new GroupMember("P1", "个人"));
    }

    @Test
    void team_record_belongs_to_member_active_on_work_date_and_lists_active_members() {
        Team team = new Team("T1", "S1", "装卸班", List.of(
                new TeamMember("P1", "组长", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 31)),
                new TeamMember("P2", "组员", LocalDate.of(2026, 1, 1), null)));
        java.util.Map<String, Team> teams = java.util.Map.of("T1", team);
        WorkRecord record = TestData.teamWork("DOC11", "1", "T1", "装卸", "10", "吨", DATE, Shift.DAY);
        Payee leftMember = new Payee("P1", "张三", EmploymentType.REGULAR, "装卸工", "S1", "T1", DATE, null);
        Payee activeMember = new Payee("P2", "李四", EmploymentType.REGULAR, "装卸工", "S1", "T1", DATE, null);
        Payee otherTeam = new Payee("P3", "王五", EmploymentType.REGULAR, "装卸工", "S1", "T2", DATE, null);
        Payee noTeam = new Payee("P4", "赵六", EmploymentType.REGULAR, "装卸工", "S1", null, DATE, null);

        assertThat(record.belongsTo(leftMember, teams)).isFalse();
        assertThat(record.belongsTo(activeMember, teams)).isTrue();
        assertThat(record.belongsTo(otherTeam, teams)).isFalse();
        assertThat(record.belongsTo(noTeam, teams)).isFalse();
        assertThat(record.belongsTo(activeMember, java.util.Map.of())).isFalse();
        assertThat(record.members(teams)).containsExactly(new GroupMember("P2", "组员"));
    }

    @Test
    void temp_group_record_belongs_to_listed_members() {
        List<GroupMember> members = List.of(new GroupMember("P1", "主驾"), new GroupMember("P2", "副驾"));
        WorkRecord record = TestData.groupWork("DOC12", "1", members, "驾驶", "100", "公里", DATE, Shift.DAY);
        Payee first = new Payee("P1", "张三", EmploymentType.REGULAR, "司机", "S1", null, DATE, null);
        Payee second = new Payee("P2", "李四", EmploymentType.REGULAR, "司机", "S1", null, DATE, null);
        Payee outsider = new Payee("P3", "王五", EmploymentType.REGULAR, "司机", "S1", null, DATE, null);

        assertThat(record.belongsTo(first, java.util.Map.of())).isTrue();
        assertThat(record.belongsTo(second, java.util.Map.of())).isTrue();
        assertThat(record.belongsTo(outsider, java.util.Map.of())).isFalse();
        assertThat(record.members(java.util.Map.of())).containsExactlyElementsOf(members);
    }

    @Test
    void members_of_team_record_requires_team_to_exist() {
        WorkRecord record = TestData.teamWork("DOC13", "1", "T_MISSING", "装卸", "10", "吨", DATE, Shift.DAY);
        assertThatThrownBy(() -> record.members(java.util.Map.of()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("班组不存在");
    }
}
