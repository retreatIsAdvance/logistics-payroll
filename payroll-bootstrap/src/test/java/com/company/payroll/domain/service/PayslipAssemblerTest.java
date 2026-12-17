package com.company.payroll.domain.service;


import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.TestData;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.payrollrun.RunStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PayslipAssemblerTest {

    private final PayslipAssembler assembler = new PayslipAssembler();
    private final Period november = new Period(PeriodType.MONTH, "2026-11");
    private final PayrollRun run = new PayrollRun("R1", november, RunScope.all(), 1, RunStatus.COMPLETED, Instant.now());

    private PayDetail detail(String payItemId, DetailSourceType type, String amount) {
        return detail("S1", payItemId, type, amount);
    }

    private PayDetail detail(String organizationId, String payItemId, DetailSourceType type, String amount) {
        return new PayDetail("D-" + organizationId + "-" + payItemId + "-" + amount, "R1", 1, "P1", organizationId,
                payItemId, type, List.of(), null, null, null, null, null, new BigDecimal(amount),
                LocalDate.of(2026, 11, 10), null, null);
    }

    @Test
    void s1_gross_is_base_plus_piece_plus_night_tonnage() {
        Map<String, PayItem> items = Map.of(
                "BASE", TestData.fixedItem("BASE", "底薪", "3000", 1),
                "SORT", TestData.workItem("SORT", "分拣计件", "分拣", "件", com.company.payroll.domain.common.Shift.DAY, "PR1", null, 2),
                "LOAD", TestData.workItem("LOAD", "装卸计重", "装卸", "吨", com.company.payroll.domain.common.Shift.ANY, "PR2", null, 3));

        Payslip slip = assembler.assemble(new PayslipAssembler.Assembly("SL1", "P1", november, run,
                List.of(detail("BASE", DetailSourceType.FIXED, "3000"),
                        detail("SORT", DetailSourceType.WORK, "50"),
                        detail("LOAD", DetailSourceType.WORK, "54")),
                items, false));

        assertThat(slip.gross()).isEqualByComparingTo("3104.00");
        assertThat(slip.deductions()).isEqualByComparingTo("0");
        assertThat(slip.net()).isEqualByComparingTo("3104.00");
        assertThat(slip.status()).isEqualTo(PayslipStatus.DRAFT);
        assertThat(slip.items()).hasSize(3);
    }

    @Test
    void deduction_items_reduce_net() {
        PayItem tax = new PayItem("TAX", "个税", ItemCategory.DEDUCTION,
                com.company.payroll.domain.scheme.item.CalcMethod.EXTERNAL,
                com.company.payroll.domain.scheme.item.QuantitySource.NONE, null, null, null, null, null, "TAX", 9);

        Payslip slip = assembler.assemble(new PayslipAssembler.Assembly("SL1", "P1", november, run,
                List.of(detail("BASE", DetailSourceType.FIXED, "3000"),
                        detail("TAX", DetailSourceType.EXTERNAL, "100")),
                Map.of("BASE", TestData.fixedItem("BASE", "底薪", "3000", 1), "TAX", tax), false));

        assertThat(slip.gross()).isEqualByComparingTo("3000.00");
        assertThat(slip.deductions()).isEqualByComparingTo("100.00");
        assertThat(slip.net()).isEqualByComparingTo("2900.00");
    }

    @Test
    void m3_adjustment_details_aggregate_into_single_adjustment_line() {
        PayDetail reversal = new PayDetail("D1", "R2", 1, "P1", "S1", "LOAD", DetailSourceType.ADJUSTMENT,
                List.of("TEST|W1|1"), null, new BigDecimal("-3"), new BigDecimal("15"), null, null,
                new BigDecimal("-45.00"), LocalDate.of(2026, 11, 10), "纠错：3吨改2吨", "W1");
        PayDetail corrected = new PayDetail("D2", "R2", 1, "P1", "S1", "LOAD", DetailSourceType.ADJUSTMENT,
                List.of("TEST|W2|1"), null, new BigDecimal("2"), new BigDecimal("15"), null, null,
                new BigDecimal("30.00"), LocalDate.of(2026, 11, 10), "纠错：3吨改2吨", "W1");

        Payslip slip = assembler.assemble(new PayslipAssembler.Assembly("SL1", "P1", new Period(PeriodType.MONTH, "2026-12"), run,
                List.of(reversal, corrected), Map.of(), false));

        assertThat(slip.items()).hasSize(1);
        assertThat(slip.items().get(0).payItemId()).isEqualTo(PayslipAssembler.ADJUSTMENT_ITEM_ID);
        assertThat(slip.items().get(0).amount()).isEqualByComparingTo("-15.00");
        assertThat(slip.net()).isEqualByComparingTo("-15.00");
    }

    @Test
    void organization_subtotals_group_details_by_organization() {
        PayItem tax = new PayItem("TAX", "个税", ItemCategory.DEDUCTION,
                com.company.payroll.domain.scheme.item.CalcMethod.EXTERNAL,
                com.company.payroll.domain.scheme.item.QuantitySource.NONE, null, null, null, null, null, "TAX",
                com.company.payroll.domain.scheme.item.AttributionMode.PRIMARY_ORGANIZATION, null, 9);
        Map<String, PayItem> items = Map.of(
                "BASE", TestData.fixedItem("BASE", "底薪", "3000", 1),
                "BONUS", TestData.fixedItem("BONUS", "补贴", "101", 2),
                "TAX", tax);

        Payslip slip = assembler.assemble(new PayslipAssembler.Assembly("SL1", "P1", november, run,
                List.of(detail("F1", "BASE", DetailSourceType.FIXED, "2000"),
                        detail("F1", "TAX", DetailSourceType.EXTERNAL, "300"),
                        detail("F2", "BASE", DetailSourceType.FIXED, "1000"),
                        detail("F2", "BONUS", DetailSourceType.FIXED, "101")),
                items, false));

        assertThat(slip.gross()).isEqualByComparingTo("3101.00");
        assertThat(slip.deductions()).isEqualByComparingTo("300.00");
        assertThat(slip.net()).isEqualByComparingTo("2801.00");
        assertThat(slip.organizationSubtotals()).hasSize(2);
        assertThat(slip.organizationSubtotals().get(0).organizationId()).isEqualTo("F1");
        assertThat(slip.organizationSubtotals().get(0).gross()).isEqualByComparingTo("2000.00");
        assertThat(slip.organizationSubtotals().get(0).deductions()).isEqualByComparingTo("300.00");
        assertThat(slip.organizationSubtotals().get(0).net()).isEqualByComparingTo("1700.00");
        assertThat(slip.organizationSubtotals().get(1).organizationId()).isEqualTo("F2");
        assertThat(slip.organizationSubtotals().get(1).gross()).isEqualByComparingTo("1101.00");
        assertThat(slip.organizationSubtotals().get(1).net()).isEqualByComparingTo("1101.00");
    }

    @Test
    void open_exception_marks_slip_exception() {
        Payslip slip = assembler.assemble(new PayslipAssembler.Assembly("SL1", "P1", november, run, List.of(), Map.of(), true));

        assertThat(slip.status()).isEqualTo(PayslipStatus.EXCEPTION);
    }
}
