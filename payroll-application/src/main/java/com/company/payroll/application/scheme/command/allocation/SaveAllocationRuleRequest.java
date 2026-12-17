package com.company.payroll.application.scheme.command.allocation;

import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.common.RuleVersion;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record SaveAllocationRuleRequest(String id, AllocationMethod method, Map<String, BigDecimal> roleRatios,
                                        WeightSource weightSource, List<RuleVersion> versions) {

    public static SaveAllocationRuleRequest from(AllocationRule r) {
        return new SaveAllocationRuleRequest(r.id(), r.method(), r.roleRatios(), r.weightSource(), r.versions());
    }

    public AllocationRule toDomain() {
        return new AllocationRule(id, method, roleRatios, weightSource, versions == null ? List.of() : versions);
    }
}
