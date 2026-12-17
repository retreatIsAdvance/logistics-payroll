package com.company.payroll.common.config;

import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.query.PayrollRunQueryService;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.payee.PayeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:demo;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=true"
})
class DemoDataLoaderTest {

    private static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");
    private static final Period DECEMBER = new Period(PeriodType.MONTH, "2026-12");

    @Autowired
    PayrollRunQueryService runs;
    @Autowired
    PayrollRunCommandService runCommands;
    @Autowired
    PayslipQueryService slips;
    @Autowired
    PayeeRepository payeeRepo;
    @Autowired
    DemoDataLoader loader;
    @Autowired
    DomainEventAuditListener audit;

    private List<PayslipResponse> slipsOf(Period period) {
        PayrollRunResponse run = runs.listRuns().stream()
                .filter(r -> r.period().equals(period)).findFirst().orElseThrow();
        return slips.listByRun(run.id(), run.version());
    }

    private PayslipResponse slipOf(Period period, String payeeId) {
        return slipsOf(period).stream()
                .filter(s -> s.payeeId().equals(payeeId)).findFirst().orElseThrow();
    }

    @Test
    void november_scenario_pack_numbers_and_all_confirmed() {
        assertThat(slipOf(NOVEMBER, "P_ZS").net()).isEqualByComparingTo("3104.00");
        assertThat(slipOf(NOVEMBER, "P_M1").net()).isEqualByComparingTo("330.00");
        for (String id : List.of("P_T1", "P_T2", "P_T3", "P_T4", "P_T5")) {
            assertThat(slipOf(NOVEMBER, id).net()).isEqualByComparingTo("30.00");
        }
        assertThat(slipOf(NOVEMBER, "P_DA").net()).isEqualByComparingTo("480.00");
        assertThat(slipOf(NOVEMBER, "P_DB").net()).isEqualByComparingTo("320.00");
        assertThat(slipOf(NOVEMBER, "P_XS").net()).isEqualByComparingTo("200.00");
        assertThat(slipsOf(NOVEMBER)).hasSize(10)
                .allSatisfy(s -> assertThat(s.status()).isEqualTo(PayslipStatus.CONFIRMED));
        List<PayDetailResponse> m1Details = slips.detailsOf(slipOf(NOVEMBER, "P_M1").id());
        assertThat(m1Details).extracting(d -> d.ruleVersionRefs().priceVersionNo())
                .containsExactlyInAnyOrder("v1", "v2");
    }

    @Test
    void daily_batch_draft_and_december_adjustment_minus_18() {
        PayslipResponse daily = slipOf(new Period(PeriodType.DAY, "2026-11-10"), "P_LS");
        assertThat(daily.net()).isEqualByComparingTo("200.00");
        assertThat(daily.status()).isEqualTo(PayslipStatus.DRAFT);

        PayrollRunResponse december = runCommands.run(StartPayrollRunRequest.of(DECEMBER, RunScope.all()));
        PayslipResponse corrected = slips.listByRun(december.id(), december.version()).stream()
                .filter(s -> s.payeeId().equals("P_ZS")).findFirst().orElseThrow();
        assertThat(corrected.items()).anySatisfy(item -> {
            assertThat(item.name()).isEqualTo("调整项");
            assertThat(item.amount()).isEqualByComparingTo("-18.00");
        });
        List<PayDetailResponse> adjustments = slips.detailsOf(corrected.id()).stream()
                .filter(d -> d.sourceType() == DetailSourceType.ADJUSTMENT).toList();
        assertThat(adjustments).hasSize(2);
        assertThat(adjustments).extracting(d -> d.amount().stripTrailingZeros().toPlainString())
                .containsExactlyInAnyOrder("-54", "36");
        assertThat(slipOf(NOVEMBER, "P_ZS").net()).isEqualByComparingTo("3104.00");
        assertThat(slipOf(NOVEMBER, "P_ZS").status()).isEqualTo(PayslipStatus.CONFIRMED);
    }

    @Test
    void spring_publisher_dispatches_domain_events_to_audit_listener() {
        assertThat(audit.events()).extracting(e -> e.eventName())
                .contains("PayeeSaved", "WorkRecordImported", "PayrollRunStarted",
                        "PayDetailGenerated", "PayslipGenerated", "PayrollRunCompleted", "PayslipConfirmed");
    }

    @Test
    void loader_is_idempotent_when_payees_exist() throws Exception {
        int payeesBefore = payeeRepo.findAll().size();
        int runsBefore = runs.listRuns().size();

        loader.run();

        assertThat(payeeRepo.findAll()).hasSize(payeesBefore);
        assertThat(runs.listRuns()).hasSize(runsBefore);
    }
}
