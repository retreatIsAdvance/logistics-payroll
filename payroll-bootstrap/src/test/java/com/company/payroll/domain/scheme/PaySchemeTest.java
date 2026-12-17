package com.company.payroll.domain.scheme;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.TestData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import com.company.payroll.domain.scheme.item.PayItem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaySchemeTest {

    private static final PayItem BASE = TestData.fixedItem("BASE", "底薪", "3000", 1);

    private SchemeVersion version(String no, LocalDate from, LocalDate to, VersionStatus status, PayItem... items) {
        return new SchemeVersion(no, from, to, status, List.of(items));
    }

    private PayScheme scheme(SchemeVersion... versions) {
        return TestData.scheme("SCH", TestData.anyApplicability(), versions);
    }

    @Test
    void publish_closes_previous_published_version_to_day_before_new_from() {
        PayScheme scheme = scheme(
                version("v1", LocalDate.of(2026, 1, 1), null, VersionStatus.PUBLISHED, BASE),
                version("v2", LocalDate.of(2026, 11, 1), null, VersionStatus.DRAFT, BASE));

        PayScheme published = scheme.publish("v2");

        assertThat(published.versions()).extracting(SchemeVersion::versionNo).containsExactly("v1", "v2");
        assertThat(published.versions().get(0).effectiveTo()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(published.versions().get(1).status()).isEqualTo(VersionStatus.PUBLISHED);
        assertThat(published.versions().get(1).effectiveTo()).isNull();
    }

    @Test
    void publish_keeps_draft_versions_and_already_closed_published_versions_unchanged() {
        SchemeVersion closed = version("v0", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                VersionStatus.PUBLISHED, BASE);
        SchemeVersion current = version("v1", LocalDate.of(2026, 1, 1), null, VersionStatus.PUBLISHED, BASE);
        SchemeVersion draft = version("v2", LocalDate.of(2026, 11, 1), null, VersionStatus.DRAFT, BASE);
        SchemeVersion laterDraft = version("v3", LocalDate.of(2027, 1, 1), null, VersionStatus.DRAFT, BASE);
        PayScheme scheme = scheme(closed, current, draft, laterDraft);

        PayScheme published = scheme.publish("v2");

        assertThat(published.versions().get(0)).isEqualTo(closed);
        assertThat(published.versions().get(1).effectiveTo()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(published.versions().get(2).status()).isEqualTo(VersionStatus.PUBLISHED);
        assertThat(published.versions().get(3)).isEqualTo(laterDraft);
    }

    @Test
    void publish_rejects_version_without_items() {
        PayScheme scheme = scheme(version("v1", LocalDate.of(2026, 1, 1), null, VersionStatus.DRAFT));

        assertThatThrownBy(() -> scheme.publish("v1"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("薪资项");
    }

    @Test
    void publish_rejects_when_existing_published_version_starts_not_before_new_version() {
        PayScheme sameStart = scheme(
                version("v1", LocalDate.of(2026, 11, 1), null, VersionStatus.PUBLISHED, BASE),
                version("v2", LocalDate.of(2026, 11, 1), null, VersionStatus.DRAFT, BASE));
        assertThatThrownBy(() -> sameStart.publish("v2"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("生效日期不早于新版本");

        PayScheme laterStart = scheme(
                version("v1", LocalDate.of(2026, 12, 1), null, VersionStatus.PUBLISHED, BASE),
                version("v2", LocalDate.of(2026, 11, 1), null, VersionStatus.DRAFT, BASE));
        assertThatThrownBy(() -> laterStart.publish("v2"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("生效日期不早于新版本");
    }

    @Test
    void publish_rejects_unknown_version() {
        PayScheme scheme = scheme(version("v1", LocalDate.of(2026, 1, 1), null, VersionStatus.PUBLISHED, BASE));

        assertThatThrownBy(() -> scheme.publish("v9"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("方案版本不存在");
    }
}
