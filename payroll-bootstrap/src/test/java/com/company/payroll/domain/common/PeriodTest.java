package com.company.payroll.domain.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodTest {

    @Test
    void month_period_spans_first_to_last_day() {
        Period period = new Period(PeriodType.MONTH, "2026-11");

        assertThat(period.start()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(period.end()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(period.contains(LocalDate.of(2026, 11, 15))).isTrue();
        assertThat(period.contains(LocalDate.of(2026, 12, 1))).isFalse();
    }

    @Test
    void day_period_is_single_date() {
        Period period = new Period(PeriodType.DAY, "2026-11-15");

        assertThat(period.start()).isEqualTo(period.end());
        assertThat(period.contains(LocalDate.of(2026, 11, 15))).isTrue();
    }

    @Test
    void invalid_value_is_rejected_at_construction() {
        assertThatThrownBy(() -> new Period(PeriodType.MONTH, "2026-13"))
                .isInstanceOf(DateTimeParseException.class);
        assertThatThrownBy(() -> new Period(PeriodType.DAY, "2026-11"))
                .isInstanceOf(DateTimeParseException.class);
    }

    @Test
    void idempotency_key_round_trips() {
        IdempotencyKey key = new IdempotencyKey("WMS", "DOC1", "3");

        assertThat(key.asString()).isEqualTo("WMS|DOC1|3");
        assertThat(IdempotencyKey.parse(key.asString())).isEqualTo(key);
    }
}
