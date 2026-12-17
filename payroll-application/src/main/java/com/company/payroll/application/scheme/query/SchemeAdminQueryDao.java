package com.company.payroll.application.scheme.query;

import java.util.List;
import java.util.Optional;
import com.company.payroll.application.party.PayeeResponse;
import com.company.payroll.application.party.TeamResponse;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;

public interface SchemeAdminQueryDao {

    List<PayeeResponse> findPayees();

    List<TeamResponse> findTeams();

    List<PaySchemeResponse> findSchemes();

    List<PriceRuleResponse> findPriceRules();

    List<AllocationRuleResponse> findAllocationRules();

    Optional<PaySchemeResponse> findScheme(String id);

    Optional<PriceRuleResponse> findPriceRule(String id);
}
