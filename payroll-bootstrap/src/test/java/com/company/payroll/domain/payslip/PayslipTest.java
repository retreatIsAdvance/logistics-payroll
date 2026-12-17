package com.company.payroll.domain.payslip;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.scheme.item.ItemCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayslipTest {

    private static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");

    private Payslip draft() {
        return new Payslip("SL1", "P1", NOVEMBER, "R1", 1,
                List.of(new PayslipItem("BASE", "底薪", ItemCategory.EARNING, new BigDecimal("3000.00"))),
                new BigDecimal("3000.00"), BigDecimal.ZERO, new BigDecimal("3000.00"), PayslipStatus.DRAFT);
    }

    @Test
    void confirm_marks_draft_slip_confirmed() {
        Payslip confirmed = draft().confirm();

        assertThat(confirmed.status()).isEqualTo(PayslipStatus.CONFIRMED);
        assertThat(confirmed.id()).isEqualTo("SL1");
        assertThat(confirmed.net()).isEqualByComparingTo("3000.00");
    }

    @Test
    void confirm_rejects_non_draft_slip() {
        Payslip confirmed = draft().confirm();

        assertThatThrownBy(confirmed::confirm)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("仅草稿工资单可确认");
    }

    @Test
    void copy_for_run_creates_new_identity_and_keeps_content_and_status() {
        Payslip confirmed = draft().confirm();

        Payslip copied = confirmed.copyForRun("R2", 2);

        assertThat(copied.id()).isNotEqualTo(confirmed.id());
        assertThat(copied.runId()).isEqualTo("R2");
        assertThat(copied.runVersion()).isEqualTo(2);
        assertThat(copied.status()).isEqualTo(PayslipStatus.CONFIRMED);
        assertThat(copied.items()).isEqualTo(confirmed.items());
        assertThat(copied.net()).isEqualByComparingTo(confirmed.net());
    }
}
