package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payrollrun.event.PayrollRunStarted;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payrollrun.RunScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.company.payroll.application.payroll.model.PayrollFacts;
import com.company.payroll.application.payroll.model.PayrollRuleCatalog;
import com.company.payroll.application.payroll.query.PayrollRunResponse;

/**
 * 算薪跑批命令服务：编排批次创建、事实与规则加载、逐人计价与批次完成；领域事件「算薪批次已开始」「算薪批次已完成」触发点。
 */
@Service
public class PayrollRunCommandService {

    private final PayrollRunFactsLoader factsLoader;
    private final PayrollRuleCatalogLoader ruleCatalogLoader;
    private final PayrollRunStore store;
    private final PayrollRunRuntime runtime;

    public PayrollRunCommandService(PayrollRunFactsLoader factsLoader, PayrollRuleCatalogLoader ruleCatalogLoader,
                                    PayrollRunStore store, PayrollRunRuntime runtime) {
        this.factsLoader = factsLoader;
        this.ruleCatalogLoader = ruleCatalogLoader;
        this.store = store;
        this.runtime = runtime;
    }

    @Transactional
    /** 发起新版本算薪批次：创建运行中批次、加载事实规则、逐人计价并完成批次。 */
    public PayrollRunResponse run(StartPayrollRunRequest request) {
        return PayrollRunResponse.from(execute(request.period(), request.scope()));
    }

    @Transactional
    /** 按既有批次周期与范围重算生成新版本批次。 */
    public PayrollRunResponse recalculate(RecalculatePayrollRunRequest request) {
        PayrollRun run = store.requireRun(request.runId());
        return PayrollRunResponse.from(execute(run.period(), run.scope()));
    }

    private PayrollRun execute(Period period, RunScope scope) {
        PayrollRun run = store.startRun(period, scope, runtime.events().now());
        // 领域事件：算薪批次已开始（同周期新版本批次运行中）
        runtime.events().publish(new PayrollRunStarted(runtime.events().now(), run.id(), run.period(),
                run.version(), run.scope()));
        PayrollFacts facts = factsLoader.load(period, scope);
        PayrollRuleCatalog rules = ruleCatalogLoader.load();
        PayrollRunContext context = new PayrollRunContext(run, facts, rules, runtime);
        return new PayrollRunProcessor(context, store, factsLoader).execute();
    }
}
