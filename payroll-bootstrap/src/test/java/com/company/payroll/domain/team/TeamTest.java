package com.company.payroll.domain.team;

import com.company.payroll.domain.common.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamTest {

    @Test
    void organization_is_required() {
        assertThatThrownBy(() -> new Team("T1", " ", "装卸班", List.of()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("班组缺少组织");
    }
}
