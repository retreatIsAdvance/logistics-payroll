package com.company.payroll.application.scheme.command.allocation;

public record SaveAllocationRuleFormRequest(String id, String method, String roleRatios, String weightSourceType,
                                            String weightProcess, String weightUnit, String effectiveFrom) {

    public static SaveAllocationRuleFormRequest of(String id, String method, String roleRatios,
                                                   String weightSourceType, String weightProcess,
                                                   String weightUnit, String effectiveFrom) {
        return new SaveAllocationRuleFormRequest(id, method, roleRatios, weightSourceType, weightProcess,
                weightUnit, effectiveFrom);
    }
}
