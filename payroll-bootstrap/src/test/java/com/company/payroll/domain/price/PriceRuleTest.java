package com.company.payroll.domain.price;


import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.TestData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PriceRuleTest {

    private PriceRule rule(String id, String process, String unit, Shift shift) {
        return TestData.priceRule(id, process, unit, shift,
                TestData.priceVersion("v1", "10", LocalDate.of(2026, 1, 1), null));
    }

    @Test
    void same_key_compares_process_unit_and_shift_only() {
        PriceRule base = rule("PR1", "装卸", "吨", Shift.DAY);

        assertThat(base.sameKeyAs(rule("PR2", "装卸", "吨", Shift.DAY))).isTrue();
        assertThat(base.sameKeyAs(rule("PR1", "装卸", "吨", Shift.DAY))).isTrue();
        assertThat(base.sameKeyAs(rule("PR3", "装卸", "件", Shift.DAY))).isFalse();
        assertThat(base.sameKeyAs(rule("PR4", "驾驶", "吨", Shift.DAY))).isFalse();
        assertThat(base.sameKeyAs(rule("PR5", "装卸", "吨", Shift.NIGHT))).isFalse();
    }
}
