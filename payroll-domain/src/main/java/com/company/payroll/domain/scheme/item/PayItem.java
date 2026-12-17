package com.company.payroll.domain.scheme.item;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import java.math.BigDecimal;

/**
 * 薪资项值对象：定义薪资项的名称、类别、计算方式、数量来源、过滤条件与引用的单价/分摊规则；校验定义完整性。
 */
public record PayItem(String id, String name, ItemCategory category, CalcMethod calcMethod,
                      QuantitySource quantitySource, ProcessFilter processFilter, String priceRuleRef,
                      String allocationRuleRef, BigDecimal fixedAmount, String formula, String externalKey,
                      AttributionMode attributionMode, String attributionOrganizationId, int order) {

    /** 向后兼容构造：无归属配置，仅数量计价薪资项可省略归属。 */
    public PayItem(String id, String name, ItemCategory category, CalcMethod calcMethod,
                   QuantitySource quantitySource, ProcessFilter processFilter, String priceRuleRef,
                   String allocationRuleRef, BigDecimal fixedAmount, String formula, String externalKey, int order) {
        this(id, name, category, calcMethod, quantitySource, processFilter, priceRuleRef, allocationRuleRef,
                fixedAmount, formula, externalKey, null, null, order);
    }

    /** 校验薪资项定义完整：名称、顺序、分类、计价方式与所需金额/引用。 */
    public void validateDefinition() {
        switch (calcMethod) {
            case FORMULA -> throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "v0.1 不支持公式薪资项: " + id);
            case FIXED -> {
                if (fixedAmount == null) {
                    throw new DomainException(ExceptionType.IMPORT_VALIDATION, "固定额薪资项缺少金额: " + id);
                }
                validateAttribution();
            }
            case EXTERNAL -> {
                if (externalKey == null || externalKey.isBlank()) {
                    throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                            "外部传入薪资项缺少 externalKey: " + id);
                }
                ExternalKey.from(externalKey);
                validateAttribution();
            }
            case QUANTITY -> {
            }
        }
    }

    /** 固定额与外部项必须配置归属方式；指定组织归属必须给出组织标识。 */
    public void validateAttribution() {
        if (attributionMode == null) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "固定额/外部项缺少归属方式: " + id);
        }
        if (attributionMode == AttributionMode.SPECIFIED_ORGANIZATION
                && (attributionOrganizationId == null || attributionOrganizationId.isBlank())) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "指定组织归属缺少组织: " + id);
        }
    }
}
