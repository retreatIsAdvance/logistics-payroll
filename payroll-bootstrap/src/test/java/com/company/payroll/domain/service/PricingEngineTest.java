package com.company.payroll.domain.service;

import com.company.payroll.domain.TestData;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.common.Shift;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingEngineTest {

    private final PricingEngine engine = new PricingEngine();

    @Test
    void s1_piece_and_night_tonnage_amounts() {
        PriceRule sorting = TestData.priceRule("PR1", "分拣", "件", Shift.DAY,
                TestData.priceVersion("v1", "0.05", LocalDate.of(2026, 1, 1), null));
        PriceRule nightLoading = TestData.priceRule("PR2", "装卸", "吨", Shift.NIGHT,
                TestData.priceVersion("v1", "18", LocalDate.of(2026, 1, 1), null));

        assertThat(engine.amount(new BigDecimal("1000"), sorting.versionAt(LocalDate.of(2026, 11, 10)).orElseThrow().unitPrice()))
                .isEqualByComparingTo("50.00");
        assertThat(engine.amount(new BigDecimal("3"), nightLoading.versionAt(LocalDate.of(2026, 11, 10)).orElseThrow().unitPrice()))
                .isEqualByComparingTo("54.00");
    }

    @Test
    void m1_mid_month_price_change_prices_by_work_date() {
        PriceRule rule = TestData.priceRule("PR", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 14)),
                TestData.priceVersion("v2", "18", LocalDate.of(2026, 11, 15), null));

        BigDecimal early = engine.amount(new BigDecimal("10"), engine.priceVersion(rule, LocalDate.of(2026, 11, 10)).unitPrice());
        BigDecimal late = engine.amount(new BigDecimal("10"), engine.priceVersion(rule, LocalDate.of(2026, 11, 20)).unitPrice());

        assertThat(early).isEqualByComparingTo("150.00");
        assertThat(late).isEqualByComparingTo("180.00");
        assertThat(early.add(late)).isEqualByComparingTo("330.00");
        assertThat(engine.priceVersion(rule, LocalDate.of(2026, 11, 10)).versionNo()).isEqualTo("v1");
        assertThat(engine.priceVersion(rule, LocalDate.of(2026, 11, 20)).versionNo()).isEqualTo("v2");
    }

    @Test
    void exact_shift_rule_wins_over_any_shift_rule() {
        PriceRule any = TestData.priceRule("ANY", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null));
        PriceRule night = TestData.priceRule("NIGHT", "装卸", "吨", Shift.NIGHT,
                TestData.priceVersion("v1", "18", LocalDate.of(2026, 1, 1), null));

        assertThat(engine.selectRule(List.of(any, night), "装卸", "吨", Shift.NIGHT).orElseThrow().id())
                .isEqualTo("NIGHT");
        assertThat(engine.selectRule(List.of(any, night), "装卸", "吨", Shift.DAY).orElseThrow().id())
                .isEqualTo("ANY");
    }

    @Test
    void missing_effective_version_raises_price_not_found() {
        PriceRule rule = TestData.priceRule("PR", "装卸", "吨", Shift.ANY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 11, 15), null));

        assertThatThrownBy(() -> engine.priceVersion(rule, LocalDate.of(2026, 11, 1)))
                .isInstanceOf(DomainException.class);
    }
}
