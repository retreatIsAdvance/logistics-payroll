package com.company.payroll.common.config;

import com.company.payroll.application.payroll.payslip.ConfirmPayslipRequest;
import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.payslip.PayslipCommandService;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payrollrun.RunScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "payroll.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);
    private static final Period NOVEMBER = DemoDataSeeder.NOVEMBER;
    private static final Period DAILY = new Period(PeriodType.DAY, "2026-11-10");

    private final DemoDataSeeder seeder;
    private final PayrollRunCommandService runs;
    private final PayslipCommandService slipCommands;
    private final PayslipQueryService slips;

    public DemoDataLoader(DemoDataSeeder seeder, PayrollRunCommandService runs,
                          PayslipCommandService slipCommands, PayslipQueryService slips) {
        this.seeder = seeder;
        this.runs = runs;
        this.slipCommands = slipCommands;
        this.slips = slips;
    }

    @Override
    public void run(String... args) {
        if (seeder.hasPayees()) {
            return;
        }
        seeder.seedMasterData();
        seeder.seedNovemberFacts();
        confirmNovemberRun();
        seeder.seedCorrections();
        runs.run(StartPayrollRunRequest.of(DAILY, RunScope.all()));

        log.info("演示数据已就绪：2026-11 月结批次已确认（10 张工资单），2026-11-10 日结批次草稿（李四 200.00），12 月纠错事实已导入");
    }

    private void confirmNovemberRun() {
        PayrollRunResponse november = runs.run(StartPayrollRunRequest.of(NOVEMBER, RunScope.all()));
        slips.listByRun(november.id(), november.version())
                .forEach(s -> slipCommands.confirm(ConfirmPayslipRequest.of(s.id())));
    }
}
