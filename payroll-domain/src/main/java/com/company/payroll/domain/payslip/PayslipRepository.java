package com.company.payroll.domain.payslip;

import com.company.payroll.domain.common.Period;

import java.util.List;
import java.util.Optional;

/**
 * 工资单仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface PayslipRepository {
    Payslip save(Payslip slip);

    Optional<Payslip> findById(String id);

    List<Payslip> findByRunIdAndRunVersion(String runId, int runVersion);

    List<Payslip> findByPayeeIdAndPeriod(String payeeId, Period period);

    List<Payslip> findByPayeeId(String payeeId);
}
