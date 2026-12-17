package com.company.payroll.domain.payee;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayeeTest {

    private static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");

    private Payee payee(LocalDate hireDate, LocalDate leaveDate) {
        return new Payee("P1", "张三", EmploymentType.REGULAR, "装卸工", "S1", null, hireDate, leaveDate);
    }

    @Test
    void organization_is_required() {
        assertThatThrownBy(() -> new Payee("P1", "张三", EmploymentType.REGULAR, "装卸工", " ", null,
                LocalDate.of(2020, 1, 1), null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("计薪主体缺少组织");
    }

    @Test
    void employment_factor_is_one_when_hired_before_period_and_no_leave_date() {
        assertThat(payee(LocalDate.of(2020, 1, 1), null).employmentFactor(NOVEMBER))
                .isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void employment_factor_prorates_mid_month_hire() {
        // 11月30天，16日入职 → 15/30 = 0.5
        assertThat(payee(LocalDate.of(2026, 11, 16), null).employmentFactor(NOVEMBER))
                .isEqualByComparingTo("0.5");
    }

    @Test
    void employment_factor_prorates_with_leave_date() {
        // 11月30天，1-10日在职 → 10/30
        assertThat(payee(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 11, 10)).employmentFactor(NOVEMBER))
                .isEqualByComparingTo(new BigDecimal("10").divide(new BigDecimal("30"), 6, RoundingMode.HALF_UP));
    }

    @Test
    void employment_factor_counts_overlap_when_hire_and_leave_both_inside_period() {
        // 16-20日在职 → 5/30
        assertThat(payee(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20)).employmentFactor(NOVEMBER))
                .isEqualByComparingTo(new BigDecimal("5").divide(new BigDecimal("30"), 6, RoundingMode.HALF_UP));
    }

    @Test
    void employment_factor_is_one_for_day_period_when_employed_that_day() {
        Period day = new Period(PeriodType.DAY, "2026-11-10");
        assertThat(payee(LocalDate.of(2026, 11, 10), null).employmentFactor(day))
                .isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void employment_factor_is_zero_when_not_employed_in_period() {
        assertThat(payee(LocalDate.of(2026, 12, 1), null).employmentFactor(NOVEMBER))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void settlement_period_for_regular_payee_is_month_of_work_date() {
        Payee regular = payee(LocalDate.of(2020, 1, 1), null);
        assertThat(regular.settlementPeriod(LocalDate.of(2026, 11, 10)))
                .isEqualTo(new Period(PeriodType.MONTH, "2026-11"));
    }

    @Test
    void settlement_period_for_daily_payee_is_the_work_date() {
        Payee daily = new Payee("P2", "李四", EmploymentType.DAILY, "装卸工", "S1", null,
                LocalDate.of(2020, 1, 1), null);
        assertThat(daily.settlementPeriod(LocalDate.of(2026, 11, 10)))
                .isEqualTo(new Period(PeriodType.DAY, "2026-11-10"));
    }
}
