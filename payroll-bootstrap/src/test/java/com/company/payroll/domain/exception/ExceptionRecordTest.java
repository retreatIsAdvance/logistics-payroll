package com.company.payroll.domain.exception;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExceptionRecordTest {

    private ExceptionRecord open() {
        return new ExceptionRecord("E1", ExceptionType.PRICE_NOT_FOUND, "P1",
                new Period(PeriodType.MONTH, "2026-11"), "ITEM1", "无匹配单价规则",
                ExceptionStatus.OPEN, null, Instant.parse("2026-12-14T00:00:00Z"));
    }

    @Test
    void resolve_with_note_marks_resolved_and_keeps_note() {
        ExceptionRecord resolved = open().resolve("已补录单价版本");

        assertThat(resolved.status()).isEqualTo(ExceptionStatus.RESOLVED);
        assertThat(resolved.resolutionNote()).isEqualTo("已补录单价版本");
        assertThat(resolved.id()).isEqualTo("E1");
        assertThat(resolved.message()).isEqualTo("无匹配单价规则");
    }

    @Test
    void resolve_without_note_is_rejected() {
        assertThatThrownBy(() -> open().resolve(null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("处理说明必填");
        assertThatThrownBy(() -> open().resolve("  "))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("处理说明必填");
    }
}
