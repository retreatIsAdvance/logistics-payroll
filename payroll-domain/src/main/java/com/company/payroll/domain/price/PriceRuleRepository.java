package com.company.payroll.domain.price;


import java.util.List;
import java.util.Optional;

/**
 * 单价规则仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface PriceRuleRepository {
    PriceRule save(PriceRule rule);

    Optional<PriceRule> findById(String id);

    List<PriceRule> findAll();
}
