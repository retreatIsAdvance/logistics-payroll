package com.company.payroll.domain.allocation;


import java.util.List;
import java.util.Optional;

/**
 * 分摊规则仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface AllocationRuleRepository {
    AllocationRule save(AllocationRule rule);

    Optional<AllocationRule> findById(String id);

    List<AllocationRule> findAll();
}
