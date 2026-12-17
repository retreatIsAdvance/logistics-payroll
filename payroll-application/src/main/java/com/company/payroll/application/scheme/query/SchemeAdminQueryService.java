package com.company.payroll.application.scheme.query;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import com.company.payroll.application.party.PayeeResponse;
import com.company.payroll.application.party.TeamResponse;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;

/**
 * 薪酬配置查询服务：直接经 SchemeAdminQueryDao 读取方案、计薪主体、班组与规则视图，不重建聚合。
 */
@Service
public class SchemeAdminQueryService {

    private final SchemeAdminQueryDao queryDao;

    public SchemeAdminQueryService(SchemeAdminQueryDao queryDao) {
        this.queryDao = queryDao;
    }

    public List<PayeeResponse> payees() {
        return queryDao.findPayees();
    }

    public List<TeamResponse> teams() {
        return queryDao.findTeams();
    }

    public List<PaySchemeResponse> schemes() {
        return queryDao.findSchemes();
    }

    public Optional<PaySchemeResponse> scheme(String id) {
        return queryDao.findScheme(id);
    }

    public List<PriceRuleResponse> priceRules() {
        return queryDao.findPriceRules();
    }

    public Optional<PriceRuleResponse> priceRule(String id) {
        return queryDao.findPriceRule(id);
    }

    public List<AllocationRuleResponse> allocationRules() {
        return queryDao.findAllocationRules();
    }
}
