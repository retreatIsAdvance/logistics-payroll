package com.company.payroll.application.payroll.model;

import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.team.Team;

import java.util.List;
import java.util.Map;

public record PayrollRuleCatalog(List<PayScheme> schemes, List<PriceRule> priceRules,
                                 Map<String, AllocationRule> allocationRules, Map<String, Team> teams) {
}
