package com.company.payroll.domain.service;


import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.TestData;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.scheme.VersionStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchemeResolverTest {

    private final SchemeResolver resolver = new SchemeResolver();
    private final Payee payee = TestData.payee("P1", EmploymentType.REGULAR, "装卸工", "S1", null);
    private final Period november = new Period(PeriodType.MONTH, "2026-11");

    @Test
    void resolves_single_matching_published_version() {
        PayScheme scheme = TestData.scheme("SCH1", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1)));

        SchemeResolver.ResolvedScheme resolved = resolver.resolve(payee, november, List.of(scheme));

        assertThat(resolved.scheme().id()).isEqualTo("SCH1");
        assertThat(resolved.version().versionNo()).isEqualTo("v1");
    }

    @Test
    void zero_hits_raises_scheme_resolution_exception() {
        assertThatThrownBy(() -> resolver.resolve(payee, november, List.of()))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).type())
                .isEqualTo(ExceptionType.SCHEME_RESOLUTION);
    }

    @Test
    void multiple_hits_raises_scheme_resolution_exception() {
        PayScheme a = TestData.scheme("A", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null));
        PayScheme b = TestData.scheme("B", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null));

        assertThatThrownBy(() -> resolver.resolve(payee, november, List.of(a, b)))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void resolves_scheme_by_working_organization_for_same_payee() {
        PayScheme fleet1 = TestData.scheme("SCH_F1",
                new Applicability(List.of("装卸工"), List.of("REGULAR"), List.of("F1")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null));
        PayScheme fleet2 = TestData.scheme("SCH_F2",
                new Applicability(List.of("装卸工"), List.of("REGULAR"), List.of("F2")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null));

        assertThat(resolver.resolve(payee, "F1", november, List.of(fleet1, fleet2)).scheme().id())
                .isEqualTo("SCH_F1");
        assertThat(resolver.resolve(payee, "F2", november, List.of(fleet1, fleet2)).scheme().id())
                .isEqualTo("SCH_F2");
    }

    @Test
    void organization_without_matching_scheme_raises_scheme_resolution_exception() {
        PayScheme fleet1 = TestData.scheme("SCH_F1",
                new Applicability(List.of("装卸工"), List.of("REGULAR"), List.of("F1")),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null));

        assertThatThrownBy(() -> resolver.resolve(payee, "F3", november, List.of(fleet1)))
                .isInstanceOf(DomainException.class)
                .extracting(e -> ((DomainException) e).type())
                .isEqualTo(ExceptionType.SCHEME_RESOLUTION);
    }

    @Test
    void draft_versions_and_non_matching_applicability_are_ignored() {
        SchemeVersion draft = new SchemeVersion("v2", LocalDate.of(2026, 1, 1), null,
                VersionStatus.DRAFT, List.of());
        PayScheme draftOnly = TestData.scheme("D", TestData.anyApplicability(), draft);
        PayScheme otherPosition = TestData.scheme("O",
                new com.company.payroll.domain.scheme.Applicability(List.of("司机"), List.of(), List.of()),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null));

        assertThatThrownBy(() -> resolver.resolve(payee, november, List.of(draftOnly, otherPosition)))
                .isInstanceOf(DomainException.class);
    }
}
