package com.company.payroll.domain.scheme.item;


import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.price.PriceRule;
/**
 * 薪资项过滤条件值对象：按工序、单位（及班次）匹配作业/考勤事实，并与单价规则键保持一致。
 */
public record ProcessFilter(String process, String unit, Shift shift) {

    /** 判断作业记录的工序、单位与班次是否匹配过滤条件。 */
    public boolean matchesWork(String process, String unit, Shift shift) {
        return this.process.equals(process) && this.unit.equals(unit)
                && (this.shift == Shift.ANY || this.shift == shift);
    }

    // 考勤记录无工序/单位维度，仅按班次过滤；process/unit 只用于单价规则键匹配
    /** 判断考勤班次是否匹配过滤条件（工序/单位条件不限制考勤时按通配处理）。 */
    public boolean matchesAttendance(Shift shift) {
        return this.shift == Shift.ANY || this.shift == shift;
    }

    /** 校验引用单价规则与过滤条件的工序、单位、班次一致。 */
    public boolean consistentWith(PriceRule rule) {
        return process.equals(rule.process()) && unit.equals(rule.unit())
                && (shift == Shift.ANY || rule.shift() == Shift.ANY || shift == rule.shift());
    }
}
