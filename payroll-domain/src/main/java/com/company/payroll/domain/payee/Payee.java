package com.company.payroll.domain.payee;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.exception.ExceptionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 计薪主体聚合根：员工或承包人及其岗位、所属项目点、所属班组、入离场日期；决定其在周期内是否在职、底薪折算系数与结算周期。
 */
public record Payee(String id, String name, EmploymentType employmentType, String position,
                    String organizationId, String teamId, LocalDate hireDate, LocalDate leaveDate) {

    public Payee {
        if (organizationId == null || organizationId.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "计薪主体缺少组织");
        }
    }

    /** 判断计薪主体在结算周期内是否在职（入离场日期与周期有交集）。 */
    public boolean employedDuring(Period period) {
        return !hireDate.isAfter(period.end()) && (leaveDate == null || !leaveDate.isBefore(period.start()));
    }

    /** 底薪折算系数：周期内在职天数 / 周期总天数，入离场日期决定折算比例。 */
    // 底薪折算系数：周期内在职天数 / 周期天数（入离场日期决定，规格 §3.1 底薪折算用）
    public BigDecimal employmentFactor(Period period) {
        LocalDate from = hireDate.isBefore(period.start()) ? period.start() : hireDate;
        LocalDate to = leaveDate == null || leaveDate.isAfter(period.end()) ? period.end() : leaveDate;
        if (from.isAfter(to)) {
            return BigDecimal.ZERO;
        }
        long employedDays = ChronoUnit.DAYS.between(from, to) + 1;
        long totalDays = ChronoUnit.DAYS.between(period.start(), period.end()) + 1;
        return BigDecimal.valueOf(employedDays)
                .divide(BigDecimal.valueOf(totalDays), 6, RoundingMode.HALF_UP);
    }

    /** 结算周期类型：日结用工按日，其余按月。 */
    public PeriodType settlementType() {
        return employmentType == EmploymentType.DAILY ? PeriodType.DAY : PeriodType.MONTH;
    }

    public Period settlementPeriod(LocalDate workDate) {
        if (settlementType() == PeriodType.MONTH) {
            String month = workDate.getYear() + "-" + String.format("%02d", workDate.getMonthValue());
            return new Period(PeriodType.MONTH, month);
        }
        return new Period(PeriodType.DAY, workDate.toString());
    }
}
