package com.company.payroll.application.payroll.run;

import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.tax.TaxSocialInputPort;

import java.util.Set;

/**
 * 跑批运行时依赖：领域事件发射器（含时钟）、考勤豁免岗位配置与税费端口。
 */
public record PayrollRunRuntime(DomainEvents events, TaxSocialInputPort taxSocialPort, Set<String> exemptPositions) {

    public PayrollRunRuntime {
        exemptPositions = Set.copyOf(exemptPositions);
    }

    public boolean exempt(String position) {
        return exemptPositions.contains(position);
    }
}
