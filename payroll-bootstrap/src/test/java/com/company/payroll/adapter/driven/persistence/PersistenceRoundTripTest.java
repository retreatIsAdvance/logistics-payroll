package com.company.payroll.adapter.driven.persistence;


import com.company.payroll.adapter.driven.support.JsonSupport;
import com.company.payroll.domain.TestData;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.paydetail.AllocationSnapshot;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.PayslipItem;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceVersion;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.paydetail.RuleVersionRefs;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.payrollrun.RunStatus;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamMember;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.work.WorkRecord;
import com.company.payroll.domain.allocation.AllocationRuleRepository;
import com.company.payroll.domain.attendance.AttendanceRepository;
import com.company.payroll.domain.exception.ExceptionRepository;
import com.company.payroll.domain.paydetail.PayDetailRepository;
import com.company.payroll.domain.scheme.PaySchemeRepository;
import com.company.payroll.domain.payee.PayeeRepository;
import com.company.payroll.domain.payrollrun.PayrollRunRepository;
import com.company.payroll.domain.payslip.PayslipRepository;
import com.company.payroll.domain.price.PriceRuleRepository;
import com.company.payroll.domain.team.TeamRepository;
import com.company.payroll.domain.work.WorkRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:roundtrip;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false"
})
class PersistenceRoundTripTest {

    @Autowired
    PayeeRepository payeeRepo;
    @Autowired
    TeamRepository teamRepo;
    @Autowired
    PaySchemeRepository schemeRepo;
    @Autowired
    PriceRuleRepository priceRuleRepo;
    @Autowired
    AllocationRuleRepository allocationRuleRepo;
    @Autowired
    WorkRecordRepository workRepo;
    @Autowired
    AttendanceRepository attendanceRepo;
    @Autowired
    PayrollRunRepository runRepo;
    @Autowired
    PayDetailRepository detailRepo;
    @Autowired
    PayslipRepository slipRepo;
    @Autowired
    ExceptionRepository exceptionRepo;

    @Test
    void aggregates_round_trip_through_mybatis_plus_json_payload() {
        Payee payee = new Payee("P1", "张三", com.company.payroll.domain.payee.EmploymentType.REGULAR,
                "装卸工", "S1", "T1", LocalDate.of(2020, 1, 1), null);
        payeeRepo.save(payee);
        assertThat(payeeRepo.findById("P1")).contains(payee);

        Team team = new Team("T1", "S1", "装卸班",
                List.of(new TeamMember("P1", "组长", LocalDate.of(2026, 1, 1), null)));
        teamRepo.save(team);
        assertThat(teamRepo.findById("T1")).contains(team);

        PayScheme scheme = com.company.payroll.domain.TestData.scheme("SCH",
                com.company.payroll.domain.TestData.anyApplicability(),
                com.company.payroll.domain.TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        com.company.payroll.domain.TestData.fixedItem("BASE", "底薪", "3000", 1)));
        schemeRepo.save(scheme);
        assertThat(schemeRepo.findById("SCH")).contains(scheme);

        PriceRule priceRule = new PriceRule("PR1", "装卸", "吨", Shift.NIGHT, null,
                List.of(new PriceVersion("v1", new BigDecimal("18"), LocalDate.of(2026, 1, 1), null)));
        priceRuleRepo.save(priceRule);
        assertThat(priceRuleRepo.findById("PR1")).contains(priceRule);

        AllocationRule allocationRule = new AllocationRule("AR1", AllocationMethod.WEIGHT,
                Map.of("主驾", new BigDecimal("0.6")),
                new WeightSource(QuantitySource.ATTENDANCE, "出勤", "小时"),
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null)));
        allocationRuleRepo.save(allocationRule);
        assertThat(allocationRuleRepo.findById("AR1")).contains(allocationRule);

        WorkRecord work = new WorkRecord(new IdempotencyKey("WMS", "DOC1", "1"), "F1",
                Ownership.tempGroup(List.of(new GroupMember("P1", "主驾"), new GroupMember("P2", "副驾"))),
                "驾驶", new BigDecimal("1000"), "公里", LocalDate.of(2026, 11, 10), Shift.DAY, null,
                FactStatus.VALIDATED, null, null);
        workRepo.save(work);
        assertThat(workRepo.findByKey(work.key())).contains(work);
        assertThat(workRepo.findByWorkDateBetween(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .containsExactly(work);
        assertThat(workRepo.findBySourceDocNo("DOC1")).containsExactly(work);

        AttendanceRecord attendance = new AttendanceRecord(new IdempotencyKey("HR", "ATT1", "1"), "F1",
                "P1", LocalDate.of(2026, 11, 10), Shift.DAY, AttendanceStatus.PRESENT,
                new BigDecimal("8"), new BigDecimal("1"), new BigDecimal("1"));
        attendanceRepo.save(attendance);
        assertThat(attendanceRepo.findByKey(attendance.key())).contains(attendance);
        assertThat(attendanceRepo.findByPayeeIdAndDateBetween("P1", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .containsExactly(attendance);

        Period november = new Period(PeriodType.MONTH, "2026-11");
        PayrollRun run = new PayrollRun("R1", november, RunScope.all(), 1, RunStatus.COMPLETED,
                Instant.parse("2026-12-14T00:00:00Z"));
        runRepo.save(run);
        assertThat(runRepo.findById("R1")).contains(run);
        assertThat(runRepo.findByPeriod(november)).containsExactly(run);

        PayDetail detail = new PayDetail("D1", "R1", 1, "P1", "F1", "TRIP", DetailSourceType.WORK,
                List.of("WMS|DOC1|1", "HR|ATT1|1"),
                new AllocationSnapshot("ROLE_RATIO", "WMS|DOC1|1", Map.of(),
                        Map.of("P1", new BigDecimal("0.6")), new BigDecimal("600")),
                new BigDecimal("600"), new BigDecimal("0.8"), null,
                new RuleVersionRefs("SCH", "v1", "PR", "v1", "AR", "v1"), new BigDecimal("480.00"),
                LocalDate.of(2026, 11, 10), null, null);
        detailRepo.saveAll(List.of(detail));
        assertThat(detailRepo.findByRunIdAndRunVersion("R1", 1)).containsExactly(detail);
        assertThat(detailRepo.findBySourceRecordKey("WMS|DOC1|1")).containsExactly(detail);

        Payslip slip = new Payslip("SL1", "P1", november, "R1", 1,
                List.of(new PayslipItem("TRIP", "驾驶里程", com.company.payroll.domain.scheme.item.ItemCategory.EARNING,
                        new BigDecimal("480.00"))),
                new BigDecimal("480.00"), BigDecimal.ZERO, new BigDecimal("480.00"), PayslipStatus.DRAFT);
        slipRepo.save(slip);
        assertThat(slipRepo.findById("SL1")).contains(slip);
        assertThat(slipRepo.findByPayeeIdAndPeriod("P1", november)).containsExactly(slip);

        ExceptionRecord exception = new ExceptionRecord("E1", ExceptionType.SCHEME_RESOLUTION, "P9", november,
                null, "命中 0 个方案", ExceptionStatus.OPEN, null, Instant.parse("2026-12-14T00:00:00Z"));
        exceptionRepo.save(exception);
        assertThat(exceptionRepo.findById("E1")).contains(exception);
        assertThat(exceptionRepo.findByStatus(ExceptionStatus.OPEN)).containsExactly(exception);
        assertThat(exceptionRepo.findByPayeeIdAndPeriod("P9", november)).containsExactly(exception);
    }

    @Test
    void legacy_rule_version_refs_payload_without_rule_ids_still_deserializes() {
        RuleVersionRefs refs = new PayloadCodec(new JsonSupport()).read(
                "{\"schemeVersionNo\":\"v1\",\"priceVersionNo\":\"v2\",\"allocationVersionNo\":null}",
                RuleVersionRefs.class);

        assertThat(refs.schemeId()).isNull();
        assertThat(refs.schemeVersionNo()).isEqualTo("v1");
        assertThat(refs.priceRuleId()).isNull();
        assertThat(refs.priceVersionNo()).isEqualTo("v2");
        assertThat(refs.allocationRuleId()).isNull();
        assertThat(refs.allocationVersionNo()).isNull();
    }
}
