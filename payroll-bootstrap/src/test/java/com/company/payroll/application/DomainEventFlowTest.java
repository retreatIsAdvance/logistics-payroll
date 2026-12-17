package com.company.payroll.application;

import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.application.exception.ExceptionCommandService;
import com.company.payroll.application.exception.ResolveExceptionRequest;
import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.ImportAttendanceRequest;
import com.company.payroll.application.fact.ImportWorkRequest;
import com.company.payroll.application.fact.OwnershipExistenceChecker;
import com.company.payroll.application.party.PartyAdminCommandService;
import com.company.payroll.application.party.SavePayeeRequest;
import com.company.payroll.application.party.SaveTeamRequest;
import com.company.payroll.application.payroll.payslip.ConfirmPayslipRequest;
import com.company.payroll.application.payroll.payslip.PayslipCommandService;
import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.run.PayrollRunFactsLoader;
import com.company.payroll.application.payroll.run.PayrollRunRuntime;
import com.company.payroll.application.payroll.run.PayrollRunStore;
import com.company.payroll.application.payroll.run.PayrollRuleCatalogLoader;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.application.scheme.SchemeAdminCommandService;
import com.company.payroll.application.scheme.command.CopySchemeVersionRequest;
import com.company.payroll.application.scheme.command.CreateSchemeRequest;
import com.company.payroll.application.scheme.command.PublishSchemeVersionRequest;
import com.company.payroll.application.scheme.command.SaveSchemeItemsRequest;
import com.company.payroll.application.scheme.command.SchemeItemRequest;
import com.company.payroll.application.scheme.command.UpdateSchemeRequest;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleRequest;
import com.company.payroll.application.scheme.command.price.AddPriceVersionRequest;
import com.company.payroll.application.scheme.command.price.CreatePriceRuleRequest;
import com.company.payroll.application.scheme.command.price.SavePriceRuleRequest;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.tax.TaxCommandService;
import com.company.payroll.application.tax.TaxEntryRequest;
import com.company.payroll.domain.TestData;
import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamMember;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.work.WorkRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DomainEventFlowTest {

    private static final LocalDate NOV_10 = LocalDate.of(2026, 11, 10);
    private static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");
    private static final Period DECEMBER = new Period(PeriodType.MONTH, "2026-12");

    private record Rig(InMemoryRepositories db, SchemeAdminCommandService admin, PartyAdminCommandService parties,
                       FactImportCommandService importer, PayrollRunCommandService runner,
                       PayslipCommandService slips, ExceptionCommandService exceptions, TaxCommandService tax) {
    }

    private Rig newRig() {
        InMemoryRepositories db = new InMemoryRepositories();
        DomainEvents events = db.domainEvents;
        SchemeAdminCommandService admin = new SchemeAdminCommandService(
                db.schemeRepo, db.priceRuleRepo, db.allocationRuleRepo, events);
        PartyAdminCommandService parties = new PartyAdminCommandService(db.payeeRepo, db.teamRepo, events);
        FactImportCommandService importer = new FactImportCommandService(db.workRepo, db.attendanceRepo,
                new OwnershipExistenceChecker(db.payeeRepo, db.teamRepo), events);
        PayrollRunCommandService runner = new PayrollRunCommandService(
                new PayrollRunFactsLoader(db.payeeRepo, db.workRepo, db.attendanceRepo),
                new PayrollRuleCatalogLoader(db.teamRepo, db.schemeRepo, db.priceRuleRepo, db.allocationRuleRepo),
                new PayrollRunStore(db.runRepo, db.detailRepo, db.slipRepo, db.exceptionRepo),
                new PayrollRunRuntime(events, db.taxPort, Set.of()));
        return new Rig(db, admin, parties, importer, runner,
                new PayslipCommandService(db.slipRepo, events),
                new ExceptionCommandService(db.exceptionRepo, events),
                new TaxCommandService(db.taxPort, events));
    }

    private List<String> eventNames(Rig rig) {
        return rig.db().publisher.published().stream().map(e -> e.eventName()).toList();
    }

    @Test
    void configuration_commands_publish_domain_events() {
        Rig rig = newRig();
        rig.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", "T1")));
        rig.parties().saveTeam(SaveTeamRequest.from(new Team("T1", "S1", "班组",
                List.of(new TeamMember("P1", "组员", LocalDate.of(2020, 1, 1), null)))));

        rig.admin().createScheme(CreateSchemeRequest.of("SCH", "方案", List.of(), List.of(), List.of(), "2026-01-01"));
        rig.admin().updateScheme(UpdateSchemeRequest.of("SCH", "方案2", List.of(), List.of(), List.of()));
        rig.admin().saveItems(SaveSchemeItemsRequest.of("SCH", "v1", List.of(
                SchemeItemRequest.of("BASE", "底薪", "1", "FIXED", "EARNING", "NONE",
                        null, null, null, null, null, "3000", null))));
        rig.admin().publishVersion(PublishSchemeVersionRequest.of("SCH", "v1"));
        rig.admin().copyVersion(CopySchemeVersionRequest.of("SCH", "v1", "2026-02-01"));
        rig.admin().createPriceRule(CreatePriceRuleRequest.of("PR1", "装卸", "吨", "DAY", "15", "2026-01-01"));
        rig.admin().addPriceVersion(AddPriceVersionRequest.of("PR1", "18", "2026-06-01"));
        rig.admin().saveAllocationRule(SaveAllocationRuleRequest.from(new AllocationRule("AR1",
                AllocationMethod.EQUAL, Map.of(), null,
                List.of(new RuleVersion("v1", LocalDate.of(2026, 1, 1), null)))));

        assertThat(eventNames(rig)).contains(
                "PayeeSaved", "TeamMembersSaved", "SchemeCreated", "SchemeApplicabilityUpdated",
                "SchemeItemsSaved", "SchemeVersionPublished", "SchemeVersionCopied",
                "PriceRuleCreated", "PriceVersionPublished", "AllocationRuleSaved");
    }

    @Test
    void runtime_commands_publish_domain_events() {
        Rig rig = newRig();
        rig.parties().savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        rig.parties().savePayee(SavePayeeRequest.from(TestData.payee("P2", EmploymentType.REGULAR, "扫描工", "S1", null)));
        rig.admin().savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        rig.admin().saveScheme(SavePaySchemeRequestMapper.scheme(
                new Applicability(List.of("装卸工"), List.of(), List.of()),
                TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD", null, 1)));
        rig.importer().importWork(ImportWorkRequest.of(List.of(
                TestData.personalWork("W1", "1", "P1", "装卸", "3", "吨", NOV_10, Shift.DAY))));
        rig.importer().importAttendance(ImportAttendanceRequest.of(List.of(
                TestData.attendance("P1", NOV_10, "8", "1"))));
        rig.tax().enter(new TaxEntryRequest("P1", NOVEMBER, BigDecimal.TEN, BigDecimal.ONE));

        rig.runner().run(StartPayrollRunRequest.of(NOVEMBER, com.company.payroll.domain.payrollrun.RunScope.all()));
        Payslip novSlip = rig.db().slipRepo.findByPayeeIdAndPeriod("P1", NOVEMBER).get(0);
        rig.slips().confirm(ConfirmPayslipRequest.of(novSlip.id()));
        var open = rig.db().exceptionRepo.findAll().stream()
                .filter(e -> e.payeeId().equals("P2")).findFirst().orElseThrow();
        rig.exceptions().resolve(ResolveExceptionRequest.of(open.id(), "已补配方案"));

        WorkRecord reversal = new WorkRecord(TestData.key("W1R", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("-3"), "吨", NOV_10, Shift.DAY, null, FactStatus.RECEIVED,
                "TEST|W1|1", "纠错：3吨改2吨");
        WorkRecord corrected = new WorkRecord(TestData.key("W2", "1"), "S1", Ownership.personal("P1"), "装卸",
                new BigDecimal("2"), "吨", NOV_10, Shift.DAY, null, FactStatus.RECEIVED, null, "纠错：3吨改2吨");
        rig.importer().importWork(ImportWorkRequest.of(List.of(reversal, corrected)));
        rig.runner().run(StartPayrollRunRequest.of(DECEMBER, com.company.payroll.domain.payrollrun.RunScope.all()));

        assertThat(eventNames(rig)).contains(
                "WorkRecordImported", "WorkRecordReversed", "AttendanceImported", "TaxSocialEntered",
                "PayrollRunStarted", "PayDetailGenerated", "PayslipGenerated", "PayrollRunCompleted",
                "ExceptionRaised", "ExceptionResolved", "PayslipConfirmed", "AdjustmentIncluded");
    }

    private static final class SavePaySchemeRequestMapper {
        static com.company.payroll.application.scheme.command.SavePaySchemeRequest scheme(
                Applicability applicability, com.company.payroll.domain.scheme.item.PayItem... items) {
            return com.company.payroll.application.scheme.command.SavePaySchemeRequest.from(
                    TestData.scheme("SCH", applicability,
                            TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null, items)));
        }
    }
}
