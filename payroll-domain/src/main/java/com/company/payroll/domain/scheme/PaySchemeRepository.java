package com.company.payroll.domain.scheme;


import java.util.List;
import java.util.Optional;

/**
 * 薪酬方案仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface PaySchemeRepository {
    PayScheme save(PayScheme scheme);

    Optional<PayScheme> findById(String id);

    List<PayScheme> findAll();
}
