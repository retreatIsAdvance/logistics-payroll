package com.company.payroll.domain.payee;


import java.util.List;
import java.util.Optional;

/**
 * 计薪主体仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface PayeeRepository {
    Payee save(Payee payee);

    Optional<Payee> findById(String id);

    List<Payee> findAll();
}
