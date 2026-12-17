package com.company.payroll.application.event;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DomainEventQueryServiceTest {

    @Test
    void records_events_and_returns_views_newest_first() {
        DomainEventQueryService queries = new DomainEventQueryService();
        PayslipConfirmed first = new PayslipConfirmed(Instant.parse("2026-12-16T02:00:00Z"), "PS-1", "P_ZS",
                new Period(PeriodType.MONTH, "2026-11"), new BigDecimal("3104.00"));
        PayslipConfirmed second = new PayslipConfirmed(Instant.parse("2026-12-16T02:01:00Z"), "PS-2", "P_T1",
                new Period(PeriodType.MONTH, "2026-11"), new BigDecimal("30.00"));

        queries.onDomainEvent(first);
        queries.onDomainEvent(second);

        assertThat(queries.events()).containsExactly(first, second);
        assertThat(queries.recent(1)).singleElement().satisfies(view -> {
            assertThat(view.eventName()).isEqualTo("PayslipConfirmed");
            assertThat(view.occurredAt()).isEqualTo(second.occurredAt());
            assertThat(view.detail()).contains("P_T1").contains("30.00");
        });
    }
}
