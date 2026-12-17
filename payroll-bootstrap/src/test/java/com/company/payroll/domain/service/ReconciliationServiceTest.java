package com.company.payroll.domain.service;

import com.company.payroll.domain.exception.ExceptionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ReconciliationServiceTest {

    private final ReconciliationService service = new ReconciliationService();
    private final LocalDate date = LocalDate.of(2026, 11, 10);

    @Test
    void work_without_attendance_is_flagged() {
        List<ReconciliationService.Issue> issues = service.reconcile(Set.of(date), Set.of(), true, false);

        assertThat(issues).hasSize(1);
        assertThat(issues.get(0).type()).isEqualTo(ExceptionType.WORK_WITHOUT_ATTENDANCE);
    }

    @Test
    void exempt_position_skips_work_without_attendance() {
        assertThat(service.reconcile(Set.of(date), Set.of(), false, true)).isEmpty();
    }

    @Test
    void attendance_without_work_flagged_only_when_scheme_has_work_items() {
        assertThat(service.reconcile(Set.of(), Set.of(date), true, false))
                .extracting(ReconciliationService.Issue::type)
                .containsExactly(ExceptionType.ATTENDANCE_WITHOUT_WORK);
        assertThat(service.reconcile(Set.of(), Set.of(date), false, false)).isEmpty();
    }

    @Test
    void matched_dates_produce_no_issues() {
        assertThat(service.reconcile(Set.of(date), Set.of(date), true, false)).isEmpty();
    }
}
