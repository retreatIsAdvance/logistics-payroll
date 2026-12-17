package com.company.payroll.adapter.driven.event;

import com.company.payroll.adapter.driven.support.JsonSupport;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainEventJsonCodecTest {

    private final DomainEventJsonCodec codec = new DomainEventJsonCodec(new JsonSupport());

    @Test
    void round_trips_domain_event_with_type_and_business_fields() {
        PayslipConfirmed event = new PayslipConfirmed(Instant.parse("2026-12-16T02:00:00Z"),
                "PS-1", "P_ZS", new Period(PeriodType.MONTH, "2026-11"), new BigDecimal("3104.00"));

        DomainEventEnvelope envelope = codec.decode(codec.encode(event, "evt-1"));

        assertThat(envelope.eventId()).isEqualTo("evt-1");
        assertThat(envelope.eventName()).isEqualTo("PayslipConfirmed");
        assertThat(envelope.eventType()).isEqualTo(PayslipConfirmed.class.getName());
        assertThat(codec.toEvent(envelope)).isEqualTo(event);
    }

    @Test
    void rejects_non_domain_event_type_from_external_message() throws Exception {
        String forged = "{\"eventId\":\"x\",\"eventName\":\"Attack\",\"eventType\":\"java.lang.String\","
                + "\"occurredAt\":\"2026-12-16T02:00:00Z\",\"payload\":\"boom\"}";

        DomainEventEnvelope envelope = codec.decode(forged);

        assertThatThrownBy(() -> codec.toEvent(envelope))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("非法领域事件类型");
    }
}
