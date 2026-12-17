package com.company.payroll.application;

import com.company.payroll.domain.TestData;
import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.application.exception.ExceptionCommandService;
import com.company.payroll.application.exception.ExceptionQueryService;
import com.company.payroll.application.exception.ResolveExceptionRequest;
import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.OwnershipExistenceChecker;
import com.company.payroll.application.fact.ImportAttendanceRequest;
import com.company.payroll.application.fact.ImportResultResponse;
import com.company.payroll.application.fact.ImportWorkRequest;
import com.company.payroll.application.payroll.payslip.ConfirmPayslipRequest;
import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.run.PayrollRunFactsLoader;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.run.PayrollRunRuntime;
import com.company.payroll.application.payroll.run.PayrollRunStore;
import com.company.payroll.application.payroll.run.PayrollRuleCatalogLoader;
import com.company.payroll.application.payroll.payslip.PayslipCommandService;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.run.RecalculatePayrollRunRequest;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.application.scheme.command.PublishSchemeVersionRequest;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleRequest;
import com.company.payroll.application.scheme.command.SavePaySchemeRequest;
import com.company.payroll.application.party.SavePayeeRequest;
import com.company.payroll.application.scheme.command.price.SavePriceRuleRequest;
import com.company.payroll.application.party.SaveTeamRequest;
import com.company.payroll.application.party.PartyAdminCommandService;
import com.company.payroll.application.scheme.SchemeAdminCommandService;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamMember;
import com.company.payroll.domain.scheme.VersionStatus;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.work.WorkRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayrollPipelineTest {

    private static final LocalDate NOV_10 = LocalDate.of(2026, 11, 10);
    private static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");
    private static final Period DECEMBER = new Period(PeriodType.MONTH, "2026-12");

    record Pipeline(InMemoryRepositories db, SchemeAdminCommandService admin, PartyAdminCommandService parties,
                    SchemeAdminQueryService queries, FactImportCommandService importer,
                    PayrollRunCommandService runner, PayslipQueryService slips,
                    PayslipCommandService slipCommands, ExceptionQueryService exceptions,
                    ExceptionCommandService exceptionCommands) {
    }

    private Pipeline newPipeline() {
        InMemoryRepositories db = new InMemoryRepositories();
        InMemoryQueryDao queryDao = new InMemoryQueryDao(db);
        return new Pipeline(db,
                new SchemeAdminCommandService(db.schemeRepo, db.priceRuleRepo, db.allocationRuleRepo, db.domainEvents),
                new PartyAdminCommandService(db.payeeRepo, db.teamRepo, db.domainEvents),
                new SchemeAdminQueryService(queryDao),
                new FactImportCommandService(db.workRepo, db.attendanceRepo, new OwnershipExistenceChecker(db.payeeRepo, db.teamRepo), db.domainEvents),
                new PayrollRunCommandService(
                        new PayrollRunFactsLoader(db.payeeRepo, db.workRepo, db.attendanceRepo),
                        new PayrollRuleCatalogLoader(db.teamRepo, db.schemeRepo, db.priceRuleRepo,
                                db.allocationRuleRepo),
                        new PayrollRunStore(db.runRepo, db.detailRepo, db.slipRepo, db.exceptionRepo),
                        new PayrollRunRuntime(db.domainEvents, db.taxPort, Set.of())),
                new PayslipQueryService(queryDao),
                new PayslipCommandService(db.slipRepo, db.domainEvents),
                new ExceptionQueryService(queryDao),
                new ExceptionCommandService(db.exceptionRepo, db.domainEvents));
    }

    private PayslipResponse slipOf(Pipeline p, PayrollRunResponse run, String payeeId) {
        return p.slips().listByRun(run.id(), run.version()).stream()
                .filter(s -> s.payeeId().equals(payeeId)).findFirst().orElseThrow();
    }

    private void attendance(Pipeline p, String payeeId, LocalDate date, String hours) {
        ImportResultResponse result = p.importer().importAttendance(ImportAttendanceRequest.of(List.of(TestData.attendance(payeeId, date, hours, "1"))));
        assertThat(result.accepted()).isEqualTo(1);
    }

    @Test
    void s1_piece_rate_plus_night_tonnage_plus_base_salary() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_SORT", "分拣", "件", Shift.DAY,
                TestData.priceVersion("v1", "0.05", LocalDate.of(2026, 1, 1), null))));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD_N", "装卸", "吨", Shift.NIGHT,
                TestData.priceVersion("v1", "18", LocalDate.of(2026, 1, 1), null))));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD_D", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1),
                        TestData.workItem("SORT", "分拣计件", "分拣", "件", Shift.DAY, "PR_SORT", null, 2),
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD_D", null, 3)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(
                TestData.personalWork("W1", "1", "P1", "分拣", "1000", "件", LocalDate.of(2026, 11, 5), Shift.DAY),
                TestData.personalWork("W2", "1", "P1", "装卸", "3", "吨", LocalDate.of(2026, 11, 6), Shift.NIGHT))));
        attendance(p, "P1", LocalDate.of(2026, 11, 5), "8");
        attendance(p, "P1", LocalDate.of(2026, 11, 6), "8");

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P1");

        assertThat(slip.gross()).isEqualByComparingTo("3104.00");
        assertThat(slip.net()).isEqualByComparingTo("3104.00");
        assertThat(slip.status()).isEqualTo(PayslipStatus.DRAFT);
        List<PayDetailResponse> details = p.slips().detailsOf(slip.id());
        assertThat(details).hasSize(3);
        PayDetailResponse nightLoad = details.stream().filter(d -> d.payItemId().equals("LOAD")).findFirst().orElseThrow();
        assertThat(nightLoad.amount()).isEqualByComparingTo("54.00");
        assertThat(nightLoad.unitPriceSnapshot()).isEqualByComparingTo("18");
        assertThat(p.slips().workSource(nightLoad.sourceRecordKeys().get(0))).isPresent();
    }

    private Pipeline teamPipeline(AllocationRule allocationRule) {
        Pipeline p = newPipeline();
        List<TeamMember> members = List.of("P1", "P2", "P3", "P4", "P5").stream()
                .map(id -> new TeamMember(id, "组员", LocalDate.of(2026, 1, 1), null)).toList();
        p.parties().saveTeam(SaveTeamRequest.from(new Team("T1", "S1", "装卸班", members)));
        for (String id : List.of("P1", "P2", "P3", "P4", "P5")) {
            p.parties().savePayee(SavePayeeRequest.from(TestData.payee(id, EmploymentType.REGULAR, "装卸工", "S1", "T1")));
            attendance(p, id, NOV_10, switch (id) {
                case "P1" -> "10";
                case "P3" -> "6";
                default -> "8";
            });
        }
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveAllocationRule(SaveAllocationRuleRequest.from(allocationRule));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", "AR1", 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(TestData.teamWork("W2", "1", "T1", "装卸", "10", "吨", NOV_10, Shift.DAY))));
        return p;
    }

    @Test
    void s2_team_equal_split_each_member_gets_30() {
        Pipeline p = teamPipeline(new AllocationRule("AR1", AllocationMethod.EQUAL, Map.of(), null,
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null))));

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));

        assertThat(p.slips().listByRun(run.id(), run.version())).hasSize(5);
        for (String id : List.of("P1", "P2", "P3", "P4", "P5")) {
            assertThat(slipOf(p, run, id).net()).isEqualByComparingTo("30.00");
        }
    }

    @Test
    void s2_team_weight_by_attendance_hours() {
        Pipeline p = teamPipeline(new AllocationRule("AR1", AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.ATTENDANCE, "出勤", "小时"),
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null))));

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));

        assertThat(slipOf(p, run, "P1").net()).isEqualByComparingTo("37.50");
        assertThat(slipOf(p, run, "P2").net()).isEqualByComparingTo("30.00");
        assertThat(slipOf(p, run, "P3").net()).isEqualByComparingTo("22.50");
        assertThat(slipOf(p, run, "P4").net()).isEqualByComparingTo("30.00");
        assertThat(slipOf(p, run, "P5").net()).isEqualByComparingTo("30.00");
        PayDetailResponse detail = p.slips().detailsOf(slipOf(p, run, "P1").id()).get(0);
        assertThat(detail.allocationSnapshot()).isNotNull();
        assertThat(detail.sourceRecordKeys()).hasSize(2);
        assertThat(detail.ruleVersionRefs().schemeId()).isEqualTo("SCH");
        assertThat(detail.ruleVersionRefs().schemeVersionNo()).isEqualTo("v1");
        assertThat(detail.ruleVersionRefs().priceRuleId()).isEqualTo("PR_LOAD");
        assertThat(detail.ruleVersionRefs().priceVersionNo()).isEqualTo("v1");
        assertThat(detail.ruleVersionRefs().allocationRuleId()).isEqualTo("AR1");
        assertThat(detail.ruleVersionRefs().allocationVersionNo()).isEqualTo("v1");
    }

    private Pipeline driverPipeline(AllocationRule allocationRule, boolean withDrivingHours) {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("A", EmploymentType.REGULAR, "司机", "S1", null)));
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("B", EmploymentType.REGULAR, "司机", "S1", null)));
        attendance(p, "A", NOV_10, "8");
        attendance(p, "B", NOV_10, "8");
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_KM", "驾驶", "公里", Shift.ANY,
                TestData.priceVersion("v1", "0.8", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveAllocationRule(SaveAllocationRuleRequest.from(allocationRule));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("TRIP", "驾驶里程", "驾驶", "公里", Shift.ANY, "PR_KM", "AR1", 1)))));
        List<WorkRecord> facts = new java.util.ArrayList<>();
        facts.add(TestData.groupWork("TRIP1", "1",
                List.of(new GroupMember("A", "主驾"), new GroupMember("B", "副驾")),
                "驾驶", "1000", "公里", NOV_10, Shift.DAY));
        if (withDrivingHours) {
            facts.add(TestData.personalWork("TRIP1", "2", "A", "驾驶", "6", "小时", NOV_10, Shift.DAY));
            facts.add(TestData.personalWork("TRIP1", "3", "B", "驾驶", "4", "小时", NOV_10, Shift.DAY));
        }
        p.importer().importWork(ImportWorkRequest.of(facts));
        return p;
    }

    @Test
    void s3_co_driving_role_ratio_6_4() {
        Pipeline p = driverPipeline(new AllocationRule("AR1", AllocationMethod.ROLE_RATIO,
                Map.of("主驾", new BigDecimal("0.6"), "副驾", new BigDecimal("0.4")), null,
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null))), false);

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));

        assertThat(slipOf(p, run, "A").net()).isEqualByComparingTo("480.00");
        assertThat(slipOf(p, run, "B").net()).isEqualByComparingTo("320.00");
    }

    @Test
    void s3_co_driving_weight_by_driving_hours_same_result() {
        Pipeline p = driverPipeline(new AllocationRule("AR1", AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.WORK, "驾驶", "小时"),
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null))), true);

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));

        assertThat(slipOf(p, run, "A").net()).isEqualByComparingTo("480.00");
        assertThat(slipOf(p, run, "B").net()).isEqualByComparingTo("320.00");
    }

    @Test
    void s4_daily_worker_attendance_only_pays_normally() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("LS", EmploymentType.DAILY, "临时工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_DAY", "出勤", "天", Shift.ANY,
                TestData.priceVersion("v1", "200", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_D",
                new Applicability(List.of(), List.of("DAILY"), List.of()),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.attendanceItem("DAYWAGE", "日薪", "天", "PR_DAY", 1)))));
        attendance(p, "LS", LocalDate.of(2026, 11, 15), "8");

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(new Period(PeriodType.DAY, "2026-11-15"), RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "LS");

        assertThat(slip.net()).isEqualByComparingTo("200.00");
        assertThat(slip.status()).isEqualTo(PayslipStatus.DRAFT);
        assertThat(p.exceptions().open()).isEmpty();
    }

    @Test
    void s5_hourly_worker_from_attendance_hours() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("PH", EmploymentType.REGULAR, "小时工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_HOUR", "出勤", "小时", Shift.ANY,
                TestData.priceVersion("v1", "25", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_H", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.attendanceItem("HOURWAGE", "小时工资", "小时", "PR_HOUR", 1)))));
        attendance(p, "PH", NOV_10, "8");

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));

        assertThat(slipOf(p, run, "PH").net()).isEqualByComparingTo("200.00");
    }

    @Test
    void m1_mid_month_price_change_splits_by_work_date() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 14)),
                TestData.priceVersion("v2", "18", LocalDate.of(2026, 11, 15), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", null, 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(
                TestData.personalWork("W1", "1", "P1", "装卸", "10", "吨", LocalDate.of(2026, 11, 10), Shift.DAY),
                TestData.personalWork("W2", "1", "P1", "装卸", "10", "吨", LocalDate.of(2026, 11, 20), Shift.DAY))));
        attendance(p, "P1", LocalDate.of(2026, 11, 10), "8");
        attendance(p, "P1", LocalDate.of(2026, 11, 20), "8");

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P1");

        assertThat(slip.net()).isEqualByComparingTo("330.00");
        List<PayDetailResponse> details = p.slips().detailsOf(slip.id());
        assertThat(details).extracting(d -> d.unitPriceSnapshot().stripTrailingZeros().toPlainString())
                .containsExactlyInAnyOrder("15", "18");
        assertThat(details).extracting(d -> d.ruleVersionRefs().priceVersionNo())
                .containsExactlyInAnyOrder("v1", "v2");
        assertThat(details).extracting(d -> d.ruleVersionRefs().schemeId()).containsOnly("SCH");
        assertThat(details).extracting(d -> d.ruleVersionRefs().schemeVersionNo()).containsOnly("v1");
        assertThat(details).extracting(d -> d.ruleVersionRefs().priceRuleId()).containsOnly("PR_LOAD");
    }

    @Test
    void m2_duplicate_import_is_rejected_and_not_double_counted() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", null, 1)))));
        WorkRecord record = TestData.personalWork("W1", "1", "P1", "装卸", "3", "吨", NOV_10, Shift.DAY);
        attendance(p, "P1", NOV_10, "8");

        assertThat(p.importer().importWork(ImportWorkRequest.of(List.of(record))).accepted()).isEqualTo(1);
        ImportResultResponse second = p.importer().importWork(ImportWorkRequest.of(List.of(record)));

        assertThat(second.accepted()).isZero();
        assertThat(second.rejected()).hasSize(1);
        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        assertThat(slipOf(p, run, "P1").net()).isEqualByComparingTo("45.00");
        assertThat(p.slips().detailsOf(slipOf(p, run, "P1").id())).hasSize(1);
    }

    @Test
    void m3_post_confirmation_correction_flows_to_next_period_as_adjustment() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", null, 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(TestData.personalWork("W1", "1", "P1", "装卸", "3", "吨", NOV_10, Shift.DAY))));
        attendance(p, "P1", NOV_10, "8");
        PayrollRunResponse novRun = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse novSlip = slipOf(p, novRun, "P1");
        assertThat(novSlip.net()).isEqualByComparingTo("45.00");
        p.slipCommands().confirm(ConfirmPayslipRequest.of(novSlip.id()));

        WorkRecord reversal = new WorkRecord(TestData.key("W1R", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("-3"), "吨", NOV_10, Shift.DAY, null, FactStatus.RECEIVED,
                "TEST|W1|1", "纠错：3吨改2吨");
        WorkRecord corrected = new WorkRecord(TestData.key("W2", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("2"), "吨", NOV_10, Shift.DAY, null, FactStatus.RECEIVED, null, "纠错：3吨改2吨");
        ImportResultResponse correctionImport = p.importer().importWork(ImportWorkRequest.of(List.of(reversal, corrected)));
        assertThat(correctionImport.accepted()).isEqualTo(2);
        assertThat(p.db().workRepo.findByKey(TestData.key("W1", "1")).orElseThrow().status())
                .isEqualTo(FactStatus.REVERSED);

        PayrollRunResponse decRun = p.runner().run(StartPayrollRunRequest.of(DECEMBER, RunScope.all()));
        PayslipResponse decSlip = slipOf(p, decRun, "P1");

        assertThat(decSlip.items()).hasSize(1);
        assertThat(decSlip.items().get(0).name()).isEqualTo("调整项");
        assertThat(decSlip.net()).isEqualByComparingTo("-15.00");
        List<PayDetailResponse> adjustments = p.slips().detailsOf(decSlip.id());
        assertThat(adjustments).hasSize(2);
        assertThat(adjustments).extracting(d -> d.amount().stripTrailingZeros().toPlainString())
                .containsExactlyInAnyOrder("-45", "30");
        assertThat(adjustments).allSatisfy(d -> {
            assertThat(d.sourceType().name()).isEqualTo("ADJUSTMENT");
            assertThat(d.reason()).isEqualTo("纠错：3吨改2吨");
            assertThat(d.unitPriceSnapshot()).isEqualByComparingTo("15");
            assertThat(d.workDate()).isEqualTo(NOV_10);
        });
        assertThat(p.slips().get(novSlip.id()).orElseThrow().net()).isEqualByComparingTo("45.00");
        assertThat(p.slips().get(novSlip.id()).orElseThrow().status()).isEqualTo(PayslipStatus.CONFIRMED);

        PayrollRunResponse novRecalc = p.runner().recalculate(RecalculatePayrollRunRequest.of(novRun.id()));
        assertThat(novRecalc.version()).isEqualTo(2);
        PayslipResponse lockedCopy = slipOf(p, novRecalc, "P1");
        assertThat(lockedCopy.net()).isEqualByComparingTo("45.00");
        assertThat(lockedCopy.status()).isEqualTo(PayslipStatus.CONFIRMED);
        assertThat(p.slips().detailsOf(lockedCopy.id())).hasSize(1);
    }

    @Test
    void m3_recalculation_keeps_adjustment_and_later_period_does_not_double_count() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", null, 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(TestData.personalWork("W1", "1", "P1", "装卸", "3", "吨", NOV_10, Shift.DAY))));
        attendance(p, "P1", NOV_10, "8");
        PayrollRunResponse novRun = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        p.slipCommands().confirm(ConfirmPayslipRequest.of(slipOf(p, novRun, "P1").id()));
        WorkRecord reversal = new WorkRecord(TestData.key("W1R", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("-3"), "吨", NOV_10, Shift.DAY, null, FactStatus.RECEIVED,
                "TEST|W1|1", "纠错：3吨改2吨");
        WorkRecord corrected = new WorkRecord(TestData.key("W2", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("2"), "吨", NOV_10, Shift.DAY, null, FactStatus.RECEIVED, null, "纠错：3吨改2吨");
        p.importer().importWork(ImportWorkRequest.of(List.of(reversal, corrected)));
        PayrollRunResponse decRun = p.runner().run(StartPayrollRunRequest.of(DECEMBER, RunScope.all()));
        assertThat(slipOf(p, decRun, "P1").net()).isEqualByComparingTo("-15.00");

        PayrollRunResponse decRecalc = p.runner().recalculate(RecalculatePayrollRunRequest.of(decRun.id()));
        PayslipResponse recalcSlip = slipOf(p, decRecalc, "P1");
        assertThat(recalcSlip.net()).isEqualByComparingTo("-15.00");
        assertThat(p.slips().detailsOf(recalcSlip.id())).hasSize(2);

        PayrollRunResponse janRun = p.runner().run(StartPayrollRunRequest.of(new Period(PeriodType.MONTH, "2027-01"), RunScope.all()));
        PayslipResponse janSlip = slipOf(p, janRun, "P1");
        assertThat(janSlip.items()).isEmpty();
        assertThat(janSlip.net()).isEqualByComparingTo("0.00");
    }

    @Test
    void scheme_resolution_failure_marks_exception_without_blocking_others() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "扫描工", "S1", null)));
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P2", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH",
                new Applicability(List.of("装卸工"), List.of(), List.of()),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", null, 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(TestData.personalWork("W1", "1", "P2", "装卸", "3", "吨", NOV_10, Shift.DAY))));
        attendance(p, "P2", NOV_10, "8");

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));

        assertThat(slipOf(p, run, "P1").status()).isEqualTo(PayslipStatus.EXCEPTION);
        assertThat(slipOf(p, run, "P2").net()).isEqualByComparingTo("45.00");
        assertThat(p.exceptions().open()).hasSize(1);
        var exception = p.exceptions().open().get(0);
        p.exceptionCommands().resolve(ResolveExceptionRequest.of(exception.id(), "已补配方案"));
        assertThat(p.exceptions().open()).isEmpty();
    }

    @Test
    void tax_social_external_deductions_reduce_net() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1),
                        new com.company.payroll.domain.scheme.item.PayItem("TAX", "个税",
                                com.company.payroll.domain.scheme.item.ItemCategory.DEDUCTION,
                                com.company.payroll.domain.scheme.item.CalcMethod.EXTERNAL,
                                QuantitySource.NONE, null, null, null, null, null, "TAX", com.company.payroll.domain.scheme.item.AttributionMode.PRIMARY_ORGANIZATION, null, 2),
                        new com.company.payroll.domain.scheme.item.PayItem("SOCIAL", "社保",
                                com.company.payroll.domain.scheme.item.ItemCategory.DEDUCTION,
                                com.company.payroll.domain.scheme.item.CalcMethod.EXTERNAL,
                                QuantitySource.NONE, null, null, null, null, null, "SOCIAL", com.company.payroll.domain.scheme.item.AttributionMode.PRIMARY_ORGANIZATION, null, 3)))));
        p.db().setTaxSocial("P1", NOVEMBER, "100", "200");

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P1");

        assertThat(slip.gross()).isEqualByComparingTo("3000.00");
        assertThat(slip.deductions()).isEqualByComparingTo("300.00");
        assertThat(slip.net()).isEqualByComparingTo("2700.00");
    }

    @Test
    void fixed_base_salary_is_prorated_for_mid_month_hire() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(new Payee("P1", "张三", EmploymentType.REGULAR, "装卸工", "S1", null,
                LocalDate.of(2026, 11, 16), null)));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1)))));

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P1");

        // 11月30天，16日入职 → 15/30 × 3000 = 1500
        assertThat(slip.gross()).isEqualByComparingTo("1500.00");
        assertThat(slip.net()).isEqualByComparingTo("1500.00");
    }

    @Test
    void scheme_scope_filters_payees_including_locked_slips() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P2", EmploymentType.REGULAR, "装卸工", "S2", null)));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_A",
                new Applicability(List.of(), List.of(), List.of("S1")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "1000", 1)))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_B",
                new Applicability(List.of(), List.of(), List.of("S2")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "2000", 1)))));

        PayrollRunResponse all = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        assertThat(p.slips().listByRun(all.id(), all.version())).hasSize(2);

        p.slipCommands().confirm(ConfirmPayslipRequest.of(slipOf(p, all, "P2").id()));

        PayrollRunResponse onlyA = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, new RunScope(List.of(), List.of("SCH_A"))));
        List<PayslipResponse> slipsA = p.slips().listByRun(onlyA.id(), onlyA.version());
        assertThat(slipsA).hasSize(1);
        assertThat(slipsA.get(0).payeeId()).isEqualTo("P1");

        PayrollRunResponse onlyB = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, new RunScope(List.of(), List.of("SCH_B"))));
        List<PayslipResponse> slipsB = p.slips().listByRun(onlyB.id(), onlyB.version());
        assertThat(slipsB).hasSize(1);
        assertThat(slipsB.get(0).payeeId()).isEqualTo("P2");
        assertThat(slipsB.get(0).status()).isEqualTo(PayslipStatus.CONFIRMED);
    }

    @Test
    void duplicate_price_rule_key_is_rejected_and_ref_must_match_filter() {
        Pipeline p = newPipeline();
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_X", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v1", "10", LocalDate.of(2026, 1, 1), null))));

        assertThatThrownBy(() -> p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_Y", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v1", "11", LocalDate.of(2026, 1, 1), null)))))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("键重复");

        // 同 id 追加版本不算重复
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_X", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v2", "12", LocalDate.of(2026, 2, 1), null))));

        // 引用存在但计价键（工序×单位×班次）与规则不一致 → 拒绝
        assertThatThrownBy(() -> p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH",
                TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("W1", "装卸", "装卸", "件", Shift.DAY, "PR_X", null, 1))))))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("不一致");
    }

    @Test
    void unknown_external_key_is_rejected_at_scheme_publish() {
        Pipeline p = newPipeline();
        assertThatThrownBy(() -> p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH",
                TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        new PayItem("BONUS", "奖金", ItemCategory.EARNING, CalcMethod.EXTERNAL,
                                QuantitySource.NONE, null, null, null, null, null, "BONUS", 1))))))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("外部传入项键");
    }

    @Test
    void cumulative_income_sums_latest_slip_per_period() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1)))));

        PayrollRunResponse nov = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        p.slipCommands().confirm(ConfirmPayslipRequest.of(slipOf(p, nov, "P1").id()));
        p.runner().run(StartPayrollRunRequest.of(DECEMBER, RunScope.all()));

        assertThat(p.slips().cumulative("P1").gross()).isEqualByComparingTo("6000.00");

        // 重算 11 月产生新版本，同周期只计最新版本，不重复累计
        p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        assertThat(p.slips().cumulative("P1").gross()).isEqualByComparingTo("6000.00");
    }

    @Test
    void publishing_new_scheme_version_closes_previous_published_version() {
        Pipeline p = newPipeline();
        PayItem base = TestData.fixedItem("BASE", "底薪", "3000", 1);
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null, base))));
        PayScheme scheme = p.db().schemeMap.get("SCH");
        p.admin().saveScheme(SavePaySchemeRequest.from(scheme.withVersions(List.of(
                scheme.versions().get(0),
                new SchemeVersion("v2", LocalDate.of(2026, 11, 1), null, VersionStatus.DRAFT, List.of(base))))));

        p.admin().publishVersion(PublishSchemeVersionRequest.of("SCH", "v2"));

        PayScheme published = p.db().schemeMap.get("SCH");
        assertThat(published.versions()).extracting(SchemeVersion::versionNo).containsExactly("v1", "v2");
        assertThat(published.versions().get(0).effectiveTo()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(published.versions().get(1).status()).isEqualTo(VersionStatus.PUBLISHED);
        assertThat(published.versions().get(1).effectiveTo()).isNull();
    }

    @Test
    void publishing_scheme_version_without_items_is_rejected() {
        Pipeline p = newPipeline();
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                new SchemeVersion("v1", LocalDate.of(2026, 1, 1), null, VersionStatus.DRAFT, List.of()))));

        assertThatThrownBy(() -> p.admin().publishVersion(PublishSchemeVersionRequest.of("SCH", "v1")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("薪资项");
    }

    @Test
    void team_work_organization_must_match_team_organization() {
        Pipeline p = newPipeline();
        p.parties().saveTeam(SaveTeamRequest.from(new Team("T1", "S1", "装卸班",
                List.of(new TeamMember("P1", "组员", LocalDate.of(2026, 1, 1), null)))));
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", "T1")));

        ImportResultResponse result = p.importer().importWork(ImportWorkRequest.of(List.of(
                TestData.teamWork("S2", "W_TEAM", "1", "T1", "装卸", "10", "吨", NOV_10, Shift.DAY))));

        assertThat(result.accepted()).isZero();
        assertThat(result.rejected()).hasSize(1);
        assertThat(result.rejected().get(0).reason()).contains("作业组织与班组所属组织不一致");
    }

    private Pipeline twoFleetDriverPipeline() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P_D", EmploymentType.REGULAR, "司机", "F1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_F1", "城配驾驶", "公里", Shift.ANY,
                TestData.priceVersion("v1", "1", LocalDate.of(2026, 1, 1), null))));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_F2", "干线驾驶", "公里", Shift.ANY,
                TestData.priceVersion("v1", "2", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_F1",
                new Applicability(List.of("司机"), List.of("REGULAR"), List.of("F1")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("DRIVE", "车队一里程", "城配驾驶", "公里", Shift.ANY, "PR_F1", null, 1)))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_F2",
                new Applicability(List.of("司机"), List.of("REGULAR"), List.of("F2")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("DRIVE", "车队二里程", "干线驾驶", "公里", Shift.ANY, "PR_F2", null, 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(
                TestData.personalWork("F1", "W_F1", "1", "P_D", "城配驾驶", "100", "公里", NOV_10, Shift.ANY),
                TestData.personalWork("F2", "W_F2", "1", "P_D", "干线驾驶", "50", "公里", LocalDate.of(2026, 11, 11), Shift.ANY))));
        assertThat(p.importer().importAttendance(ImportAttendanceRequest.of(List.of(
                TestData.attendance("F1", "P_D", NOV_10, "8", "1"),
                TestData.attendance("F2", "P_D", LocalDate.of(2026, 11, 11), "8", "1")))).accepted()).isEqualTo(2);
        return p;
    }

    @Test
    void driver_working_in_two_fleets_resolves_scheme_per_organization_and_summarizes_subtotals() {
        Pipeline p = twoFleetDriverPipeline();

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P_D");

        assertThat(p.slips().listByRun(run.id(), run.version())).hasSize(1);
        assertThat(slip.status()).isEqualTo(PayslipStatus.DRAFT);
        assertThat(slip.net()).isEqualByComparingTo("200.00");
        assertThat(slip.organizationSubtotals()).hasSize(2);
        assertThat(slip.organizationSubtotals().get(0).organizationId()).isEqualTo("F1");
        assertThat(slip.organizationSubtotals().get(0).net()).isEqualByComparingTo("100.00");
        assertThat(slip.organizationSubtotals().get(1).organizationId()).isEqualTo("F2");
        assertThat(slip.organizationSubtotals().get(1).net()).isEqualByComparingTo("100.00");
        List<PayDetailResponse> details = p.slips().detailsOf(slip.id());
        assertThat(details).extracting(PayDetailResponse::organizationId).containsExactlyInAnyOrder("F1", "F2");
        assertThat(details).extracting(d -> d.ruleVersionRefs().schemeId())
                .containsExactlyInAnyOrder("SCH_F1", "SCH_F2");
    }

    @Test
    void fleet_scoped_run_prices_only_that_fleet_without_double_counting() {
        Pipeline p = twoFleetDriverPipeline();

        PayrollRunResponse fleet1 = p.runner().run(StartPayrollRunRequest.of(NOVEMBER,
                new RunScope(List.of("F1"), List.of())));
        PayslipResponse slip1 = slipOf(p, fleet1, "P_D");
        assertThat(slip1.net()).isEqualByComparingTo("100.00");
        assertThat(slip1.organizationSubtotals()).extracting(s -> s.organizationId()).containsExactly("F1");
        List<PayDetailResponse> details1 = p.slips().detailsOf(slip1.id());
        assertThat(details1).hasSize(1);
        assertThat(details1.get(0).organizationId()).isEqualTo("F1");

        PayrollRunResponse fleet2 = p.runner().run(StartPayrollRunRequest.of(NOVEMBER,
                new RunScope(List.of("F2"), List.of())));
        PayslipResponse slip2 = slipOf(p, fleet2, "P_D");
        assertThat(slip2.net()).isEqualByComparingTo("100.00");
        assertThat(slip2.organizationSubtotals()).extracting(s -> s.organizationId()).containsExactly("F2");
        assertThat(p.slips().detailsOf(slip2.id())).extracting(PayDetailResponse::organizationId)
                .containsExactly("F2");

        PayrollRunResponse all = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse fullSlip = slipOf(p, all, "P_D");
        assertThat(fullSlip.net()).isEqualByComparingTo("200.00");
        assertThat(fullSlip.organizationSubtotals()).hasSize(2);
        assertThat(fullSlip.organizationSubtotals().stream().map(s -> s.net())
                .reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("200.00");
    }

    @Test
    void scheme_resolution_failure_in_one_fleet_does_not_block_other_fleet() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P_D", EmploymentType.REGULAR, "司机", "F1", null)));
        p.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_F1", "城配驾驶", "公里", Shift.ANY,
                TestData.priceVersion("v1", "1", LocalDate.of(2026, 1, 1), null))));
        p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_F1",
                new Applicability(List.of("司机"), List.of("REGULAR"), List.of("F1")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.workItem("DRIVE", "车队一里程", "城配驾驶", "公里", Shift.ANY, "PR_F1", null, 1)))));
        p.importer().importWork(ImportWorkRequest.of(List.of(
                TestData.personalWork("F1", "W_F1", "1", "P_D", "城配驾驶", "100", "公里", NOV_10, Shift.ANY),
                TestData.personalWork("F2", "W_F2", "1", "P_D", "干线驾驶", "50", "公里", LocalDate.of(2026, 11, 11), Shift.ANY))));
        assertThat(p.importer().importAttendance(ImportAttendanceRequest.of(List.of(
                TestData.attendance("F1", "P_D", NOV_10, "8", "1"),
                TestData.attendance("F2", "P_D", LocalDate.of(2026, 11, 11), "8", "1")))).accepted()).isEqualTo(2);

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P_D");

        assertThat(slip.status()).isEqualTo(PayslipStatus.EXCEPTION);
        assertThat(slip.net()).isEqualByComparingTo("100.00");
        assertThat(slip.organizationSubtotals()).extracting(s -> s.organizationId()).containsExactly("F1");
        assertThat(p.exceptions().open()).hasSize(1);
        assertThat(p.exceptions().open().get(0).refKey()).isEqualTo("F2");
    }

    @Test
    void fixed_and_external_items_support_by_days_primary_and_specified_organization() {
        Pipeline p = newPipeline();
        p.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "司机", "F1", null)));
        for (String org : List.of("F1", "F2", "F3")) {
            p.admin().saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH_" + org,
                    new Applicability(List.of(), List.of(), List.of(org)),
                    TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                            TestData.fixedItem("BASE", "底薪", "3000", AttributionMode.BY_DAYS, null, 1),
                            new PayItem("TAX", "个税", ItemCategory.DEDUCTION, CalcMethod.EXTERNAL,
                                    QuantitySource.NONE, null, null, null, null, null, "TAX",
                                    AttributionMode.PRIMARY_ORGANIZATION, null, 2),
                            TestData.fixedItem("BONUS", "车队三补贴", "101",
                                    AttributionMode.SPECIFIED_ORGANIZATION, "F3", 3)))));
        }
        p.db().setTaxSocial("P1", NOVEMBER, "300", "0");
        assertThat(p.importer().importAttendance(ImportAttendanceRequest.of(List.of(
                TestData.attendance("F1", "P1", NOV_10, "8", "1"),
                TestData.attendance("F1", "P1", LocalDate.of(2026, 11, 11), "8", "1"),
                TestData.attendance("F2", "P1", LocalDate.of(2026, 11, 12), "8", "1")))).accepted()).isEqualTo(3);

        PayrollRunResponse run = p.runner().run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        PayslipResponse slip = slipOf(p, run, "P1");

        assertThat(slip.status()).isEqualTo(PayslipStatus.DRAFT);
        assertThat(slip.gross()).isEqualByComparingTo("3101.00");
        assertThat(slip.deductions()).isEqualByComparingTo("300.00");
        assertThat(slip.net()).isEqualByComparingTo("2801.00");
        assertThat(slip.organizationSubtotals()).extracting(s -> s.organizationId())
                .containsExactly("F1", "F2", "F3");
        assertThat(slip.organizationSubtotals().get(0).gross()).isEqualByComparingTo("2000.00");
        assertThat(slip.organizationSubtotals().get(0).deductions()).isEqualByComparingTo("300.00");
        assertThat(slip.organizationSubtotals().get(0).net()).isEqualByComparingTo("1700.00");
        assertThat(slip.organizationSubtotals().get(1).gross()).isEqualByComparingTo("1000.00");
        assertThat(slip.organizationSubtotals().get(1).net()).isEqualByComparingTo("1000.00");
        assertThat(slip.organizationSubtotals().get(2).gross()).isEqualByComparingTo("101.00");
        assertThat(slip.organizationSubtotals().get(2).net()).isEqualByComparingTo("101.00");
        List<PayDetailResponse> details = p.slips().detailsOf(slip.id());
        assertThat(details).hasSize(4);
        assertThat(details).filteredOn(d -> d.organizationId().equals("F1") && d.payItemId().equals("BASE"))
                .extracting(PayDetailResponse::amount).containsExactly(new BigDecimal("2000.00"));
        assertThat(details).filteredOn(d -> d.organizationId().equals("F1") && d.payItemId().equals("TAX"))
                .extracting(PayDetailResponse::amount).containsExactly(new BigDecimal("300.00"));
        assertThat(details).filteredOn(d -> d.organizationId().equals("F2") && d.payItemId().equals("BASE"))
                .extracting(PayDetailResponse::amount).containsExactly(new BigDecimal("1000.00"));
        assertThat(details).filteredOn(d -> d.organizationId().equals("F3") && d.payItemId().equals("BONUS"))
                .extracting(PayDetailResponse::amount).containsExactly(new BigDecimal("101.00"));
    }

}
