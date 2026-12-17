package com.company.payroll.domain.payrollrun;


import com.company.payroll.domain.common.Period;
import java.time.Instant;

/**
 * 算薪批次聚合根：某个结算周期可多次跑批（版本递增），状态标识运行中/完成/失败。
 */
public record PayrollRun(String id, Period period, RunScope scope, int version, RunStatus status, Instant createdAt) {

    /** 以新状态返回批次副本。 */
    public PayrollRun withStatus(RunStatus newStatus) {
        return new PayrollRun(id, period, scope, version, newStatus, createdAt);
    }
}
