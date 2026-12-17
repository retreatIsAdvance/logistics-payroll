package com.company.payroll.adapter.driven.support;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JsonSupportTest {

    private final JsonSupport json = new JsonSupport();

    @Test
    void shares_iso_dates_unknown_field_tolerance_and_exact_decimal_reading() throws Exception {
        Sample sample = json.read(
                "{\"at\":\"2026-12-16T02:00:00Z\",\"amount\":3104.00,\"legacy\":\"ignored\"}",
                Sample.class);

        assertThat(sample.at()).isEqualTo(Instant.parse("2026-12-16T02:00:00Z"));
        assertThat(sample.amount()).isEqualTo(new BigDecimal("3104.00"));
        assertThat(json.write(sample)).doesNotContain("legacy")
                .contains("\"at\":\"2026-12-16T02:00:00Z\"");
    }

    record Sample(Instant at, Object amount) {
    }
}
