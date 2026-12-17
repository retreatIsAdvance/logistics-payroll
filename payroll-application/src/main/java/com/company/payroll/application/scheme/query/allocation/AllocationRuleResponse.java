package com.company.payroll.application.scheme.query.allocation;

import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.company.payroll.application.scheme.query.RuleVersionResponse;

public record AllocationRuleResponse(String id, AllocationMethod method, Map<String, BigDecimal> roleRatios,
                                     WeightSourceResponse weightSource, List<RuleVersionResponse> versions) {

    public static AllocationRuleResponse from(AllocationRule r) {
        return new AllocationRuleResponse(r.id(), r.method(), r.roleRatios(),
                WeightSourceResponse.from(r.weightSource()),
                r.versions().stream().map(RuleVersionResponse::from).toList());
    }
}
