package com.company.payroll.domain.payrollrun;

import com.company.payroll.domain.common.Period;

import java.util.List;
import java.util.Optional;

/**
 * 算薪批次仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface PayrollRunRepository {
    PayrollRun save(PayrollRun run);

    Optional<PayrollRun> findById(String id);

    List<PayrollRun> findByPeriod(Period period);

    List<PayrollRun> findAll();
}
