package com.company.payroll.adapter.driving.importer;

import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.OwnershipExistenceChecker;
import com.company.payroll.application.InMemoryQueryDao;
import com.company.payroll.application.InMemoryRepositories;
import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.run.PayrollRunFactsLoader;
import com.company.payroll.application.payroll.run.PayrollRunRuntime;
import com.company.payroll.application.payroll.run.PayrollRunStore;
import com.company.payroll.application.payroll.run.PayrollRuleCatalogLoader;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.party.PartyAdminCommandService;
import com.company.payroll.application.scheme.SchemeAdminCommandService;
import com.company.payroll.domain.TestData;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.application.fact.ImportResultResponse;
import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.application.scheme.command.SavePaySchemeRequest;
import com.company.payroll.application.party.SavePayeeRequest;
import com.company.payroll.application.scheme.command.price.SavePriceRuleRequest;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.common.Shift;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelFactsParserTest {

    private InMemoryRepositories db;
    private SchemeAdminCommandService admin;
    private PartyAdminCommandService parties;
    private PayrollRunCommandService runner;
    private PayslipQueryService slips;
    private FactImportCommandService importer;

    @BeforeEach
    void setUp() {
        db = new InMemoryRepositories();
        InMemoryQueryDao queryDao = new InMemoryQueryDao(db);
        admin = new SchemeAdminCommandService(db.schemeRepo, db.priceRuleRepo, db.allocationRuleRepo, db.domainEvents);
        parties = new PartyAdminCommandService(db.payeeRepo, db.teamRepo, db.domainEvents);
        importer = new FactImportCommandService(db.workRepo, db.attendanceRepo, new OwnershipExistenceChecker(db.payeeRepo, db.teamRepo), db.domainEvents);
        runner = new PayrollRunCommandService(
                new PayrollRunFactsLoader(db.payeeRepo, db.workRepo, db.attendanceRepo),
                new PayrollRuleCatalogLoader(db.teamRepo, db.schemeRepo, db.priceRuleRepo, db.allocationRuleRepo),
                new PayrollRunStore(db.runRepo, db.detailRepo, db.slipRepo, db.exceptionRepo),
                new PayrollRunRuntime(db.domainEvents, db.taxPort, Set.of()));
        slips = new PayslipQueryService(queryDao);

        parties.savePayee(SavePayeeRequest.from(TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null)));
        admin.savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_SORT", "分拣", "件", Shift.DAY,
                TestData.priceVersion("v1", "0.05", LocalDate.of(2026, 1, 1), null))));
        admin.savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD_N", "装卸", "吨", Shift.NIGHT,
                TestData.priceVersion("v1", "18", LocalDate.of(2026, 1, 1), null))));
        admin.savePriceRule(SavePriceRuleRequest.from(TestData.priceRule("PR_LOAD_D", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null))));
        admin.saveScheme(SavePaySchemeRequest.from(TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1),
                        TestData.workItem("SORT", "分拣计件", "分拣", "件", Shift.DAY, "PR_SORT", null, 2),
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD_D", null, 3)))));
    }

    private byte[] workXlsx(List<List<String>> rows) {
        return XlsxSupport.workXlsx(rows);
    }

    @Test
    void s1_work_and_attendance_xlsx_import_prices_correctly() {
        ImportResultResponse workResult = ExcelFactsParser.importWork(new ByteArrayInputStream(workXlsx(List.of(
                List.of("WMS", "DOC1", "1", "S1", "PERSONAL", "P1", "", "", "分拣", "1000", "件", "2026-11-05", "DAY", "", ""),
                List.of("WMS", "DOC1", "2", "S1", "PERSONAL", "P1", "", "", "装卸", "3", "吨", "2026-11-06", "NIGHT", "", "")))), importer);
        assertThat(workResult.accepted()).isEqualTo(2);
        assertThat(workResult.rejected()).isEmpty();

        ImportResultResponse attendanceResult = ExcelFactsParser.importAttendance(new ByteArrayInputStream(
                XlsxSupport.attendanceXlsx(List.of(
                        List.of("HR", "ATT-P1-05", "1", "S1", "P1", "2026-11-05", "ANY", "PRESENT", "8", "1", "1"),
                        List.of("HR", "ATT-P1-06", "1", "S1", "P1", "2026-11-06", "ANY", "PRESENT", "8", "1", "1")))), importer);
        assertThat(attendanceResult.accepted()).isEqualTo(2);
        assertThat(attendanceResult.rejected()).isEmpty();

        PayrollRunResponse run = runner.run(StartPayrollRunRequest.of(new Period(PeriodType.MONTH, "2026-11"), RunScope.all()));
        PayslipResponse slip = slips.listByRun(run.id(), run.version()).stream()
                .filter(s -> s.payeeId().equals("P1")).findFirst().orElseThrow();

        assertThat(slip.net()).isEqualByComparingTo("3104.00");
        List<PayDetailResponse> details = slips.detailsOf(slip.id());
        PayDetailResponse sort = details.stream().filter(d -> d.payItemId().equals("SORT")).findFirst().orElseThrow();
        assertThat(sort.amount()).isEqualByComparingTo("50.00");
        PayDetailResponse nightLoad = details.stream().filter(d -> d.payItemId().equals("LOAD")).findFirst().orElseThrow();
        assertThat(nightLoad.amount()).isEqualByComparingTo("54.00");
        assertThat(nightLoad.unitPriceSnapshot()).isEqualByComparingTo("18");
    }

    @Test
    void m2_duplicate_xlsx_import_is_rejected() {
        byte[] bytes = workXlsx(List.of(
                List.of("WMS", "DOC1", "2", "S1", "PERSONAL", "P1", "", "", "装卸", "3", "吨", "2026-11-06", "NIGHT", "", "")));
        assertThat(ExcelFactsParser.importWork(new ByteArrayInputStream(bytes), importer).accepted()).isEqualTo(1);

        ImportResultResponse second = ExcelFactsParser.importWork(new ByteArrayInputStream(bytes), importer);

        assertThat(second.accepted()).isZero();
        assertThat(second.rejected()).hasSize(1);
        assertThat(second.rejected().get(0).reason()).contains("重复");
    }

    @Test
    void bad_date_and_number_rows_become_rejected_entries_without_throwing() {
        byte[] bytes = workXlsx(List.of(
                List.of("WMS", "DOC2", "1", "S1", "PERSONAL", "P1", "", "", "装卸", "3", "吨", "2026-13-99", "DAY", "", ""),
                List.of("WMS", "DOC2", "2", "S1", "PERSONAL", "P1", "", "", "装卸", "abc", "吨", "2026-11-10", "DAY", "", ""),
                List.of("WMS", "DOC2", "3", "S1", "PERSONAL", "P1", "", "", "装卸", "2", "吨", "2026-11-10", "DAY", "", "")));

        ImportResultResponse result = ExcelFactsParser.importWork(new ByteArrayInputStream(bytes), importer);

        assertThat(result.accepted()).isEqualTo(1);
        assertThat(result.rejected()).hasSize(2);
        assertThat(result.rejected()).extracting(ImportResultResponse.RejectedResponse::key)
                .containsExactlyInAnyOrder("WMS|DOC2|1", "WMS|DOC2|2");
    }

    @Test
    void missing_organization_column_is_rejected() {
        ImportResultResponse work = ExcelFactsParser.importWork(new ByteArrayInputStream(workXlsx(List.of(
                List.of("WMS", "DOC3", "1", "", "PERSONAL", "P1", "", "", "分拣", "1000", "件", "2026-11-05", "DAY", "", "")))), importer);
        assertThat(work.accepted()).isZero();
        assertThat(work.rejected()).extracting(ImportResultResponse.RejectedResponse::reason)
                .containsExactly("缺少必填列: 组织");

        ImportResultResponse attendance = ExcelFactsParser.importAttendance(new ByteArrayInputStream(
                XlsxSupport.attendanceXlsx(List.of(
                        List.of("HR", "ATT3", "1", "", "P1", "2026-11-05", "ANY", "PRESENT", "8", "1", "1")))), importer);
        assertThat(attendance.accepted()).isZero();
        assertThat(attendance.rejected()).extracting(ImportResultResponse.RejectedResponse::reason)
                .containsExactly("缺少必填列: 组织");
    }
}
