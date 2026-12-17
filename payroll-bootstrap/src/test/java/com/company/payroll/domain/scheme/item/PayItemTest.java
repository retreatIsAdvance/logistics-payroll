package com.company.payroll.domain.scheme.item;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayItemTest {

    private PayItem item(CalcMethod method, BigDecimal fixedAmount, String externalKey) {
        return new PayItem("I1", "测试项", ItemCategory.EARNING, method, QuantitySource.NONE,
                null, null, null, fixedAmount, null, externalKey, AttributionMode.PRIMARY_ORGANIZATION, null, 1);
    }

    @Test
    void formula_item_is_rejected_in_v01() {
        assertThatThrownBy(() -> item(CalcMethod.FORMULA, null, null).validateDefinition())
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("不支持公式薪资项");
    }

    @Test
    void fixed_item_requires_amount() {
        assertThatThrownBy(() -> item(CalcMethod.FIXED, null, null).validateDefinition())
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("固定额薪资项缺少金额");

        assertThatCode(() -> TestData.fixedItem("BASE", "底薪", "3000", 1).validateDefinition())
                .doesNotThrowAnyException();
    }

    @Test
    void external_item_requires_known_external_key() {
        assertThatThrownBy(() -> item(CalcMethod.EXTERNAL, null, " ").validateDefinition())
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("外部传入薪资项缺少 externalKey");

        assertThatThrownBy(() -> item(CalcMethod.EXTERNAL, null, "UNKNOWN").validateDefinition())
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("不支持的外部传入项键");

        assertThatCode(() -> item(CalcMethod.EXTERNAL, null, "TAX").validateDefinition())
                .doesNotThrowAnyException();
    }

    @Test
    void fixed_and_external_items_require_attribution_mode() {
        PayItem fixedWithoutMode = new PayItem("F1", "底薪", ItemCategory.EARNING, CalcMethod.FIXED,
                QuantitySource.NONE, null, null, null, new BigDecimal("3000"), null, null, 1);
        assertThatThrownBy(fixedWithoutMode::validateDefinition)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("固定额/外部项缺少归属方式");

        PayItem externalWithoutMode = new PayItem("E1", "个税", ItemCategory.DEDUCTION, CalcMethod.EXTERNAL,
                QuantitySource.NONE, null, null, null, null, null, "TAX", 2);
        assertThatThrownBy(externalWithoutMode::validateDefinition)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("固定额/外部项缺少归属方式");

        PayItem specifiedWithoutOrg = new PayItem("F2", "补贴", ItemCategory.EARNING, CalcMethod.FIXED,
                QuantitySource.NONE, null, null, null, new BigDecimal("100"), null, null,
                AttributionMode.SPECIFIED_ORGANIZATION, " ", 3);
        assertThatThrownBy(specifiedWithoutOrg::validateDefinition)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("指定组织归属缺少组织");

        assertThatCode(() -> TestData.fixedItem("F3", "底薪", "3000",
                AttributionMode.BY_DAYS, null, 4).validateDefinition()).doesNotThrowAnyException();
        assertThatCode(() -> TestData.fixedItem("F4", "补贴", "100",
                AttributionMode.SPECIFIED_ORGANIZATION, "F2", 5).validateDefinition()).doesNotThrowAnyException();
    }

    @Test
    void quantity_item_definition_passes_intrinsic_validation() {
        PayItem work = TestData.workItem("W1", "装卸计件", "装卸", "件", Shift.DAY, "PR_X", null, 1);
        assertThatCode(work::validateDefinition).doesNotThrowAnyException();
    }
}
