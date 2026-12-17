package com.company.payroll.domain.service;

import com.company.payroll.domain.TestData;
import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.work.WorkRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AllocationEngineTest {

    private final AllocationEngine engine = new AllocationEngine();
    private final LocalDate date = LocalDate.of(2026, 11, 10);

    private final List<GroupMember> teamMembers = List.of(
            new GroupMember("P1", "组员"), new GroupMember("P2", "组员"), new GroupMember("P3", "组员"),
            new GroupMember("P4", "组员"), new GroupMember("P5", "组员"));

    private final List<AttendanceRecord> teamAttendance = List.of(
            TestData.attendance("P1", date, "10", "1"), TestData.attendance("P2", date, "8", "1"),
            TestData.attendance("P3", date, "6", "1"), TestData.attendance("P4", date, "8", "1"),
            TestData.attendance("P5", date, "8", "1"));

    private AllocationRule rule(AllocationMethod method, Map<String, BigDecimal> roleRatios, WeightSource weightSource) {
        return new AllocationRule("AR1", method, roleRatios, weightSource,
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null)));
    }

    @Test
    void s2_equal_split_gives_each_member_two_tons() {
        WorkRecord record = TestData.teamWork("W2", "1", "T1", "装卸", "10", "吨", date, Shift.DAY);

        Map<String, AllocationEngine.Share> shares = engine.allocate(record, teamMembers,
                rule(AllocationMethod.EQUAL, Map.of(), null), new AllocationFacts(List.of(), List.of()));

        assertThat(shares).hasSize(5);
        for (AllocationEngine.Share share : shares.values()) {
            assertThat(share.quantity()).isEqualByComparingTo("2");
        }
    }

    @Test
    void s2_weight_by_attendance_hours_splits_10_tons_as_2_5_2_1_5_2_2() {
        WorkRecord record = TestData.teamWork("W2", "1", "T1", "装卸", "10", "吨", date, Shift.DAY);
        AllocationRule weightRule = rule(AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.ATTENDANCE, "出勤", "小时"));

        Map<String, AllocationEngine.Share> shares = engine.allocate(record, teamMembers, weightRule,
                new AllocationFacts(List.of(), teamAttendance));

        assertThat(shares.get("P1").quantity()).isEqualByComparingTo("2.5");
        assertThat(shares.get("P2").quantity()).isEqualByComparingTo("2");
        assertThat(shares.get("P3").quantity()).isEqualByComparingTo("1.5");
        assertThat(shares.get("P4").quantity()).isEqualByComparingTo("2");
        assertThat(shares.get("P5").quantity()).isEqualByComparingTo("2");
        assertThat(shares.get("P1").weightSourceKeys()).hasSize(1);
    }

    @Test
    void s3_role_ratio_6_4_splits_1000km_into_600_400() {
        List<GroupMember> drivers = List.of(new GroupMember("A", "主驾"), new GroupMember("B", "副驾"));
        WorkRecord trip = TestData.groupWork("TRIP1", "1", drivers, "驾驶", "1000", "公里", date, Shift.DAY);
        AllocationRule roleRule = rule(AllocationMethod.ROLE_RATIO,
                Map.of("主驾", new BigDecimal("0.6"), "副驾", new BigDecimal("0.4")), null);

        Map<String, AllocationEngine.Share> shares = engine.allocate(trip, drivers, roleRule, new AllocationFacts(List.of(), List.of()));

        assertThat(shares.get("A").quantity()).isEqualByComparingTo("600");
        assertThat(shares.get("B").quantity()).isEqualByComparingTo("400");
    }

    @Test
    void s3_weight_by_driving_hours_matches_role_ratio_result() {
        List<GroupMember> drivers = List.of(new GroupMember("A", "主驾"), new GroupMember("B", "副驾"));
        WorkRecord trip = TestData.groupWork("TRIP1", "1", drivers, "驾驶", "1000", "公里", date, Shift.DAY);
        List<WorkRecord> hourFacts = List.of(
                TestData.personalWork("TRIP1", "2", "A", "驾驶", "6", "小时", date, Shift.DAY),
                TestData.personalWork("TRIP1", "3", "B", "驾驶", "4", "小时", date, Shift.DAY));
        AllocationRule weightRule = rule(AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.WORK, "驾驶", "小时"));

        Map<String, AllocationEngine.Share> shares = engine.allocate(trip, drivers, weightRule, new AllocationFacts(hourFacts, List.of()));

        assertThat(shares.get("A").quantity()).isEqualByComparingTo("600");
        assertThat(shares.get("B").quantity()).isEqualByComparingTo("400");
    }

    @Test
    void temp_group_weights_match_by_source_doc_not_by_date_only() {
        List<GroupMember> drivers = List.of(new GroupMember("A", "主驾"), new GroupMember("B", "副驾"));
        WorkRecord trip1 = TestData.groupWork("TRIP1", "1", drivers, "驾驶", "1000", "公里", date, Shift.DAY);
        List<WorkRecord> hourFacts = List.of(
                TestData.personalWork("TRIP1", "2", "A", "驾驶", "6", "小时", date, Shift.DAY),
                TestData.personalWork("TRIP1", "3", "B", "驾驶", "4", "小时", date, Shift.DAY),
                TestData.personalWork("TRIP2", "2", "A", "驾驶", "2", "小时", date, Shift.DAY),
                TestData.personalWork("TRIP2", "3", "B", "驾驶", "2", "小时", date, Shift.DAY));
        AllocationRule weightRule = rule(AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.WORK, "驾驶", "小时"));

        Map<String, AllocationEngine.Share> shares = engine.allocate(trip1, drivers, weightRule, new AllocationFacts(hourFacts, List.of()));

        assertThat(shares.get("A").quantity()).isEqualByComparingTo("600");
        assertThat(shares.get("B").quantity()).isEqualByComparingTo("400");
    }

    @Test
    void zero_total_weight_raises_allocation_exception() {
        WorkRecord record = TestData.teamWork("W2", "1", "T1", "装卸", "10", "吨", date, Shift.DAY);
        AllocationRule weightRule = rule(AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.ATTENDANCE, "出勤", "小时"));

        assertThatThrownBy(() -> engine.allocate(record, teamMembers, weightRule, new AllocationFacts(List.of(), List.of())))
                .isInstanceOf(DomainException.class);
    }
}
