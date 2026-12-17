package com.company.payroll.common.config;

import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.ImportAttendanceRequest;
import com.company.payroll.application.fact.ImportResultResponse;
import com.company.payroll.application.fact.ImportWorkRequest;
import com.company.payroll.application.party.PartyAdminCommandService;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleRequest;
import com.company.payroll.application.scheme.command.SavePaySchemeRequest;
import com.company.payroll.application.party.SavePayeeRequest;
import com.company.payroll.application.scheme.command.price.SavePriceRuleRequest;
import com.company.payroll.application.party.SaveTeamRequest;
import com.company.payroll.application.scheme.SchemeAdminCommandService;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceVersion;
import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.scheme.item.ProcessFilter;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.scheme.VersionStatus;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamMember;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.work.WorkRecord;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class DemoDataSeeder {

    static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");
    private static final LocalDate EFFECTIVE = LocalDate.of(2026, 1, 1);
    private static final String CORRECTION_REASON = "纠错：11月装卸3吨更正为2吨";

    private final SchemeAdminCommandService admin;
    private final PartyAdminCommandService parties;
    private final FactImportCommandService facts;
    private final SchemeAdminQueryService queries;

    public DemoDataSeeder(SchemeAdminCommandService admin, PartyAdminCommandService parties,
                          FactImportCommandService facts, SchemeAdminQueryService queries) {
        this.admin = admin;
        this.parties = parties;
        this.facts = facts;
        this.queries = queries;
    }

    boolean hasPayees() {
        return !queries.payees().isEmpty();
    }

    void seedMasterData() {
        loadPayeesAndTeams();
        loadRules();
        loadSchemes();
    }

    void seedNovemberFacts() {
        importNovemberWork();
        importNovemberAttendance();
    }

    void seedCorrections() {
        importCorrections();
    }

    private void loadPayeesAndTeams() {
        savePayee(new PayeeSeed("P_ZS", "张三", EmploymentType.REGULAR, "装卸工", "S1", null));
        List<TeamMember> members = new ArrayList<>();
        String[] names = {"组员一", "组员二", "组员三", "组员四", "组员五"};
        for (int i = 1; i <= 5; i++) {
            String id = "P_T" + i;
            savePayee(new PayeeSeed(id, names[i - 1], EmploymentType.REGULAR, "装卸工", "S2", "T1"));
            members.add(new TeamMember(id, "组员", EFFECTIVE, null));
        }
        parties.saveTeam(SaveTeamRequest.from(new Team("T1", "S2", "装卸班", members)));
        savePayee(new PayeeSeed("P_DA", "司机A", EmploymentType.REGULAR, "司机", "F1", null));
        savePayee(new PayeeSeed("P_DB", "司机B", EmploymentType.REGULAR, "司机", "F1", null));
        savePayee(new PayeeSeed("P_LS", "李四", EmploymentType.DAILY, "临时工", "S1", null));
        savePayee(new PayeeSeed("P_XS", "小时工", EmploymentType.TEMP, "小时工", "S1", null));
        savePayee(new PayeeSeed("P_M1", "调价装卸工", EmploymentType.REGULAR, "装卸工", "S4", null));
    }

    private void savePayee(PayeeSeed seed) {
        parties.savePayee(SavePayeeRequest.from(new Payee(seed.id(), seed.name(), seed.type(),
                seed.position(), seed.organizationId(), seed.teamId(), LocalDate.of(2020, 1, 1), null)));
    }

    private void loadRules() {
        loadPriceRules();
        loadAllocationRules();
    }

    private void loadPriceRules() {
        savePriceRule(new PriceSeed("PR_SORT", "分拣", "件", Shift.DAY, "v1", "0.05"));
        savePriceRule(new PriceSeed("PR_LOAD_DAY", "装卸", "吨", Shift.DAY, "v1", "15"));
        savePriceRule(new PriceSeed("PR_LOAD_NIGHT", "装卸", "吨", Shift.NIGHT, "v1", "18"));
        admin.savePriceRule(SavePriceRuleRequest.from(new PriceRule("PR_LOAD_ANY", "装卸", "吨", Shift.ANY,
                null, List.of(priceVersion("v1", "15", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 14)),
                priceVersion("v2", "18", LocalDate.of(2026, 11, 15), null)))));
        savePriceRule(new PriceSeed("PR_KM", "驾驶", "公里", Shift.ANY, "v1", "0.8"));
        savePriceRule(new PriceSeed("PR_DAY", "出勤", "天", Shift.ANY, "v1", "200"));
        savePriceRule(new PriceSeed("PR_HOUR", "出勤", "小时", Shift.ANY, "v1", "25"));
    }

    private void savePriceRule(PriceSeed seed) {
        admin.savePriceRule(SavePriceRuleRequest.from(new PriceRule(seed.id(), seed.process(), seed.unit(),
                seed.shift(), null, List.of(priceVersion(seed.versionNo(), seed.price(), EFFECTIVE, null)))));
    }

    private void loadAllocationRules() {
        saveAllocationRule("AR_EQUAL", AllocationMethod.EQUAL, Map.of(), null);
        saveAllocationRule("AR_WEIGHT", AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.ATTENDANCE, "出勤", "小时"));
        saveAllocationRule("AR_ROLE", AllocationMethod.ROLE_RATIO,
                Map.of("主驾", new BigDecimal("0.6"), "副驾", new BigDecimal("0.4")), null);
        saveAllocationRule("AR_DRIVE_WEIGHT", AllocationMethod.WEIGHT, Map.of(),
                new WeightSource(QuantitySource.WORK, "驾驶", "小时"));
    }

    private void saveAllocationRule(String id, AllocationMethod method, Map<String, BigDecimal> ratios,
                                    WeightSource weightSource) {
        admin.saveAllocationRule(SaveAllocationRuleRequest.from(new AllocationRule(id, method, ratios,
                weightSource, List.of(new RuleVersion("v1", EFFECTIVE, null)))));
    }

    private void loadSchemes() {
        loadPieceSchemes();
        loadAttendanceAndDriverSchemes();
    }

    private void loadPieceSchemes() {
        admin.saveScheme(SavePaySchemeRequest.from(scheme("SCH_S1", "装卸计件方案",
                new Applicability(List.of("装卸工"), List.of("REGULAR"), List.of("S1")),
                fixedItem("BASE", "底薪", "3000", 1),
                workItem(new WorkItemSeed("SORT", "分拣计件", "分拣", "件", Shift.DAY, "PR_SORT", null, 2)),
                workItem(new WorkItemSeed("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD_DAY", null, 3)),
                externalItem("TAX", "个税", "TAX", 4),
                externalItem("SOCIAL", "社保", "SOCIAL", 5))));
        admin.saveScheme(SavePaySchemeRequest.from(scheme("SCH_S2", "班组装卸方案",
                new Applicability(List.of("装卸工"), List.of("REGULAR"), List.of("S2")),
                workItem(new WorkItemSeed("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD_DAY", "AR_EQUAL", 1)))));
    }

    private void loadAttendanceAndDriverSchemes() {
        admin.saveScheme(SavePaySchemeRequest.from(scheme("SCH_S3", "司机里程方案",
                new Applicability(List.of("司机"), List.of("REGULAR"), List.of("F1")),
                workItem(new WorkItemSeed("TRIP", "驾驶里程", "驾驶", "公里", Shift.ANY, "PR_KM", "AR_ROLE", 1)))));
        admin.saveScheme(SavePaySchemeRequest.from(scheme("SCH_S4", "日结方案",
                new Applicability(List.of(), List.of("DAILY"), List.of()),
                attendanceItem(new AttendanceItemSeed("DAYWAGE", "日薪", "天", "PR_DAY", 1)))));
        admin.saveScheme(SavePaySchemeRequest.from(scheme("SCH_S5", "小时工方案",
                new Applicability(List.of("小时工"), List.of("TEMP"), List.of()),
                attendanceItem(new AttendanceItemSeed("HOURWAGE", "小时工资", "小时", "PR_HOUR", 1)))));
        admin.saveScheme(SavePaySchemeRequest.from(scheme("SCH_M1", "调价装卸方案",
                new Applicability(List.of("装卸工"), List.of("REGULAR"), List.of("S4")),
                workItem(new WorkItemSeed("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD_ANY", null, 1)))));
    }

    private void importNovemberWork() {
        List<WorkRecord> work = List.of(
                work(new WorkSeed("LS-S1", "1", "S1", Ownership.personal("P_ZS"), "分拣", "1000", "件", LocalDate.of(2026, 11, 5), Shift.DAY)),
                work(new WorkSeed("LS-S1", "2", "S1", Ownership.personal("P_ZS"), "装卸", "3", "吨", LocalDate.of(2026, 11, 6), Shift.NIGHT)),
                work(new WorkSeed("LS-S2", "1", "S2", Ownership.team("T1"), "装卸", "10", "吨", LocalDate.of(2026, 11, 10), Shift.DAY)),
                work(new WorkSeed("LS-S3", "1", "F1", Ownership.tempGroup(List.of(
                        new GroupMember("P_DA", "主驾"), new GroupMember("P_DB", "副驾"))),
                        "驾驶", "1000", "公里", LocalDate.of(2026, 11, 10), Shift.DAY)),
                work(new WorkSeed("LS-S3", "2", "F1", Ownership.personal("P_DA"), "驾驶", "6", "小时", LocalDate.of(2026, 11, 10), Shift.DAY)),
                work(new WorkSeed("LS-S3", "3", "F1", Ownership.personal("P_DB"), "驾驶", "4", "小时", LocalDate.of(2026, 11, 10), Shift.DAY)),
                work(new WorkSeed("LS-M1", "1", "S4", Ownership.personal("P_M1"), "装卸", "10", "吨", LocalDate.of(2026, 11, 10), Shift.ANY)),
                work(new WorkSeed("LS-M1", "2", "S4", Ownership.personal("P_M1"), "装卸", "10", "吨", LocalDate.of(2026, 11, 20), Shift.ANY)));
        requireAllAccepted(facts.importWork(ImportWorkRequest.of(work)));
    }

    private void importNovemberAttendance() {
        List<AttendanceRecord> attendance = new ArrayList<>();
        attendance.add(attendance("P_ZS", "S1", LocalDate.of(2026, 11, 5), "8"));
        attendance.add(attendance("P_ZS", "S1", LocalDate.of(2026, 11, 6), "8"));
        String[] teamHours = {"10", "8", "6", "8", "8"};
        for (int i = 1; i <= 5; i++) {
            attendance.add(attendance("P_T" + i, "S2", LocalDate.of(2026, 11, 10), teamHours[i - 1]));
        }
        attendance.add(attendance("P_DA", "F1", LocalDate.of(2026, 11, 10), "8"));
        attendance.add(attendance("P_DB", "F1", LocalDate.of(2026, 11, 10), "8"));
        attendance.add(attendance("P_LS", "S1", LocalDate.of(2026, 11, 10), "8"));
        attendance.add(attendance("P_XS", "S1", LocalDate.of(2026, 11, 10), "8"));
        attendance.add(attendance("P_M1", "S4", LocalDate.of(2026, 11, 10), "8"));
        attendance.add(attendance("P_M1", "S4", LocalDate.of(2026, 11, 20), "8"));
        requireAllAccepted(facts.importAttendance(ImportAttendanceRequest.of(attendance)));
    }

    private void importCorrections() {
        // 冲销/更正与原记录同班次（夜班 18），冲销原金额：-54+36=-18
        WorkRecord reversal = new WorkRecord(key("LS-S1-FIX", "1"), "S1", Ownership.personal("P_ZS"), "装卸",
                new BigDecimal("-3"), "吨", LocalDate.of(2026, 11, 6), Shift.NIGHT, null, FactStatus.RECEIVED,
                "DEMO|LS-S1|2", CORRECTION_REASON);
        WorkRecord corrected = new WorkRecord(key("LS-S1-FIX", "2"), "S1", Ownership.personal("P_ZS"), "装卸",
                new BigDecimal("2"), "吨", LocalDate.of(2026, 11, 6), Shift.NIGHT, null, FactStatus.RECEIVED,
                null, CORRECTION_REASON);
        requireAllAccepted(facts.importWork(ImportWorkRequest.of(List.of(reversal, corrected))));
    }

    private void requireAllAccepted(ImportResultResponse result) {
        if (!result.rejected().isEmpty()) {
            throw new IllegalStateException("演示数据被拒收: " + result.rejected());
        }
    }

    private PriceVersion priceVersion(String no, String price, LocalDate from, LocalDate to) {
        return new PriceVersion(no, new BigDecimal(price), from, to);
    }

    private PayScheme scheme(String id, String name, Applicability applicability, PayItem... items) {
        return new PayScheme(id, name, applicability,
                List.of(new SchemeVersion("v1", EFFECTIVE, null, VersionStatus.PUBLISHED, List.of(items))));
    }

    private PayItem fixedItem(String id, String name, String amount, int order) {
        return new PayItem(id, name, ItemCategory.EARNING, CalcMethod.FIXED, QuantitySource.NONE,
                null, null, null, new BigDecimal(amount), null, null,
                AttributionMode.BY_DAYS, null, order);
    }

    private PayItem workItem(WorkItemSeed seed) {
        return new PayItem(seed.id(), seed.name(), ItemCategory.EARNING, CalcMethod.QUANTITY, QuantitySource.WORK,
                new ProcessFilter(seed.process(), seed.unit(), seed.shift()), seed.priceRuleRef(),
                seed.allocationRuleRef(), null, null, null, seed.order());
    }

    private PayItem attendanceItem(AttendanceItemSeed seed) {
        return new PayItem(seed.id(), seed.name(), ItemCategory.EARNING, CalcMethod.QUANTITY,
                QuantitySource.ATTENDANCE, new ProcessFilter("出勤", seed.unit(), Shift.ANY),
                seed.priceRuleRef(), null, null, null, null, seed.order());
    }

    private PayItem externalItem(String id, String name, String externalKey, int order) {
        return new PayItem(id, name, ItemCategory.DEDUCTION, CalcMethod.EXTERNAL, QuantitySource.NONE,
                null, null, null, null, null, externalKey, AttributionMode.PRIMARY_ORGANIZATION, null, order);
    }

    private IdempotencyKey key(String docNo, String lineNo) {
        return new IdempotencyKey("DEMO", docNo, lineNo);
    }

    private WorkRecord work(WorkSeed seed) {
        return new WorkRecord(key(seed.docNo(), seed.lineNo()), seed.organizationId(), seed.ownership(),
                seed.process(), new BigDecimal(seed.quantity()), seed.unit(), seed.date(), seed.shift(), null,
                FactStatus.RECEIVED, null, null);
    }

    private AttendanceRecord attendance(String payeeId, String organizationId, LocalDate date, String hours) {
        return new AttendanceRecord(new IdempotencyKey("DEMO", "ATT-" + payeeId + "-" + date, "1"),
                organizationId, payeeId, date, Shift.ANY, AttendanceStatus.PRESENT,
                new BigDecimal(hours), BigDecimal.ONE, BigDecimal.ONE);
    }

    private record PayeeSeed(String id, String name, EmploymentType type, String position,
                             String organizationId, String teamId) {
    }

    private record PriceSeed(String id, String process, String unit, Shift shift,
                             String versionNo, String price) {
    }

    private record WorkItemSeed(String id, String name, String process, String unit, Shift shift,
                                String priceRuleRef, String allocationRuleRef, int order) {
    }

    private record AttendanceItemSeed(String id, String name, String unit, String priceRuleRef, int order) {
    }

    private record WorkSeed(String docNo, String lineNo, String organizationId, Ownership ownership,
                            String process, String quantity, String unit, LocalDate date, Shift shift) {
    }
}
