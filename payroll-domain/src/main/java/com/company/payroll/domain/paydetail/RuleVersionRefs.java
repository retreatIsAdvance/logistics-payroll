package com.company.payroll.domain.paydetail;

/**
 * 规则版本引用值对象：记录计价明细引用的方案版本、单价版本与分摊版本，用于追溯计算依据。
 */
public record RuleVersionRefs(String schemeId, String schemeVersionNo,
                              String priceRuleId, String priceVersionNo,
                              String allocationRuleId, String allocationVersionNo) {

    public static RuleVersionRefs schemeOnly(String schemeId, String schemeVersionNo) {
        return new RuleVersionRefs(schemeId, schemeVersionNo, null, null, null, null);
    }

    public RuleVersionRefs withPrice(String priceRuleId, String priceVersionNo) {
        return new RuleVersionRefs(schemeId, schemeVersionNo, priceRuleId, priceVersionNo,
                allocationRuleId, allocationVersionNo);
    }

    public RuleVersionRefs withAllocation(String allocationRuleId, String allocationVersionNo) {
        return new RuleVersionRefs(schemeId, schemeVersionNo, priceRuleId, priceVersionNo,
                allocationRuleId, allocationVersionNo);
    }
}
