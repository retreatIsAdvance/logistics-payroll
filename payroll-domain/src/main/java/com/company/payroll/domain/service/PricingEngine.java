package com.company.payroll.domain.service;

import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceVersion;
import com.company.payroll.domain.common.Shift;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 计价领域服务：为作业事实选择单价规则（精确班次优先于任意班次）、取生效单价版本并按数量×单价计算金额。
 */
public class PricingEngine {

    /** 从规则目录选出匹配工序×单位×班次的唯一单价规则。 */
    public Optional<PriceRule> selectRule(List<PriceRule> rules, String process, String unit, Shift shift) {
        return rules.stream()
                .filter(r -> r.matches(process, unit, shift))
                .min(Comparator.comparingInt(r -> r.shift() == Shift.ANY ? 1 : 0));
    }

    public PriceVersion priceVersion(PriceRule rule, LocalDate workDate) {
        return rule.versionAt(workDate).orElseThrow(() -> new DomainException(ExceptionType.PRICE_NOT_FOUND,
                "单价规则 " + rule.id() + " 在 " + workDate + " 无生效版本"));
    }

    /** 计算计价金额并按两位小数四舍五入。 */
    public BigDecimal amount(BigDecimal quantity, BigDecimal unitPrice) {
        return quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }
}
