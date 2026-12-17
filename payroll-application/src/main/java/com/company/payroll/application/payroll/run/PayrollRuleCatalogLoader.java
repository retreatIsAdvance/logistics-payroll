package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.allocation.AllocationRuleRepository;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceRuleRepository;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.scheme.PaySchemeRepository;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.company.payroll.application.payroll.model.PayrollRuleCatalog;

@Component
/**
 * 跑批规则目录加载协作者：加载方案、单价规则与分摊规则供计价解析使用。
 */
public class PayrollRuleCatalogLoader {

    private final TeamRepository teamRepo;
    private final PaySchemeRepository schemeRepo;
    private final PriceRuleRepository priceRuleRepo;
    private final AllocationRuleRepository allocationRuleRepo;

    public PayrollRuleCatalogLoader(TeamRepository teamRepo, PaySchemeRepository schemeRepo,
                                    PriceRuleRepository priceRuleRepo,
                                    AllocationRuleRepository allocationRuleRepo) {
        this.teamRepo = teamRepo;
        this.schemeRepo = schemeRepo;
        this.priceRuleRepo = priceRuleRepo;
        this.allocationRuleRepo = allocationRuleRepo;
    }

    public PayrollRuleCatalog load() {
        List<PayScheme> schemes = schemeRepo.findAll();
        List<PriceRule> priceRules = priceRuleRepo.findAll();
        Map<String, AllocationRule> allocationRules = allocationRuleRepo.findAll().stream()
                .collect(Collectors.toMap(AllocationRule::id, Function.identity()));
        Map<String, Team> teams = teamRepo.findAll().stream()
                .collect(Collectors.toMap(Team::id, Function.identity()));
        return new PayrollRuleCatalog(schemes, priceRules, allocationRules, teams);
    }
}
