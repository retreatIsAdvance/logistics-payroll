package com.company.payroll.domain.scheme.item;


import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.TestData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessFilterTest {

    @Test
    void matchesAttendance_checks_only_shift() {
        ProcessFilter dayFilter = new ProcessFilter("装卸", "吨", Shift.DAY);
        assertThat(dayFilter.matchesAttendance(Shift.DAY)).isTrue();
        assertThat(dayFilter.matchesAttendance(Shift.NIGHT)).isFalse();

        ProcessFilter anyFilter = new ProcessFilter("装卸", "吨", Shift.ANY);
        assertThat(anyFilter.matchesAttendance(Shift.DAY)).isTrue();
        assertThat(anyFilter.matchesAttendance(Shift.NIGHT)).isTrue();
    }

    @Test
    void consistentWith_requires_same_process_unit_and_compatible_shift() {
        PriceRule rule = TestData.priceRule("PR_X", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v1", "10", LocalDate.of(2026, 1, 1), null));

        assertThat(new ProcessFilter("装卸", "吨", Shift.DAY).consistentWith(rule)).isTrue();
        assertThat(new ProcessFilter("装卸", "吨", Shift.ANY).consistentWith(rule)).isTrue();
        assertThat(new ProcessFilter("装卸", "件", Shift.DAY).consistentWith(rule)).isFalse();
        assertThat(new ProcessFilter("装卸", "吨", Shift.NIGHT).consistentWith(rule)).isFalse();
    }
}
