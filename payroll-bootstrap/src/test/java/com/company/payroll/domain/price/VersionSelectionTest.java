package com.company.payroll.domain.price;


import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.common.Shift;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class VersionSelectionTest {

    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_15 = LocalDate.of(2026, 11, 15);
    private static final LocalDate NOV_20 = LocalDate.of(2026, 11, 20);
    private static final LocalDate NOV_10 = LocalDate.of(2026, 11, 10);

    @Test
    void price_rule_latest_effective_version_wins_on_overlap() {
        PriceVersion v1 = new PriceVersion("v1", new BigDecimal("15"), NOV_1, null);
        PriceVersion v2 = new PriceVersion("v2", new BigDecimal("18"), NOV_15, null);
        PriceRule rule = new PriceRule("PR", "装卸", "吨", Shift.ANY, null, List.of(v1, v2));

        assertThat(rule.versionAt(NOV_20)).contains(v2);
        assertThat(rule.versionAt(NOV_10)).contains(v1);
    }

    @Test
    void price_rule_selection_independent_of_list_order() {
        PriceVersion v1 = new PriceVersion("v1", new BigDecimal("15"), NOV_1, null);
        PriceVersion v2 = new PriceVersion("v2", new BigDecimal("18"), NOV_15, null);
        PriceRule rule = new PriceRule("PR", "装卸", "吨", Shift.ANY, null, List.of(v2, v1));

        assertThat(rule.versionAt(NOV_20)).contains(v2);
    }

    @Test
    void allocation_rule_latest_effective_version_wins_on_overlap() {
        RuleVersion v1 = new RuleVersion("v1", NOV_1, null);
        RuleVersion v2 = new RuleVersion("v2", NOV_15, null);
        AllocationRule rule = new AllocationRule("AR", AllocationMethod.EQUAL, null, null, List.of(v1, v2));

        assertThat(rule.versionAt(NOV_20)).contains(v2);
        assertThat(rule.versionAt(NOV_10)).contains(v1);
    }
}
