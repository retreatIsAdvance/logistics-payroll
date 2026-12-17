package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.application.payroll.model.PayrollFacts;
import com.company.payroll.application.payroll.model.PayrollRuleCatalog;

/**
 * 跑批上下文：承载本次批次、事实、规则目录与运行时依赖。
 */
record PayrollRunContext(PayrollRun run, PayrollFacts facts, PayrollRuleCatalog rules, PayrollRunRuntime runtime) {

    Period period() {
        return run.period();
    }

    RunScope scope() {
        return run.scope();
    }
}
