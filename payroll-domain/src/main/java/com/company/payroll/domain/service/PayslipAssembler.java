package com.company.payroll.domain.service;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payslip.OrganizationSubtotal;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.PayslipItem;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.scheme.item.PayItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 工资单装配领域服务：把计价明细按薪资项汇总为工资单行，附加调整项，计算应发/扣款/实发并判定草稿或异常状态。
 */
public class PayslipAssembler {

    public static final String ADJUSTMENT_ITEM_ID = "ADJUSTMENT";

    public record Assembly(String id, String payeeId, Period period, PayrollRun run,
                           List<PayDetail> details, Map<String, PayItem> itemIndex,
                           boolean hasOpenException) {
    }

    /** 把某计薪主体明细汇总为工资单（应发/扣款/实发、行项目、按组织小计与异常状态）。 */
    public Payslip assemble(Assembly assembly) {
        Lines total = lines(assembly.details(), assembly.itemIndex());
        List<OrganizationSubtotal> subtotals = organizationSubtotals(assembly);
        PayslipStatus status = assembly.hasOpenException() ? PayslipStatus.EXCEPTION : PayslipStatus.DRAFT;
        return new Payslip(assembly.id(), assembly.payeeId(), assembly.period(), assembly.run().id(),
                assembly.run().version(), total.items(), total.gross(), total.deductions(), total.net(),
                subtotals, status);
    }

    private List<OrganizationSubtotal> organizationSubtotals(Assembly assembly) {
        Map<String, List<PayDetail>> byOrganization = new TreeMap<>();
        for (PayDetail detail : assembly.details()) {
            String organizationId = detail.organizationId() == null ? "" : detail.organizationId();
            byOrganization.computeIfAbsent(organizationId, k -> new ArrayList<>()).add(detail);
        }
        List<OrganizationSubtotal> subtotals = new ArrayList<>();
        for (Map.Entry<String, List<PayDetail>> entry : byOrganization.entrySet()) {
            Lines lines = lines(entry.getValue(), assembly.itemIndex());
            subtotals.add(new OrganizationSubtotal(entry.getKey(), lines.items(),
                    lines.gross(), lines.deductions(), lines.net()));
        }
        return List.copyOf(subtotals);
    }

    private Lines lines(List<PayDetail> details, Map<String, PayItem> itemIndex) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        BigDecimal adjustmentTotal = aggregate(details, amounts);
        List<PayslipItem> items = new ArrayList<>();
        addItemLines(items, amounts, itemIndex);
        addAdjustmentLine(items, adjustmentTotal);
        BigDecimal gross = sumByCategory(items, ItemCategory.EARNING);
        BigDecimal deductions = sumByCategory(items, ItemCategory.DEDUCTION);
        return new Lines(List.copyOf(items), gross, deductions,
                gross.subtract(deductions).setScale(2, RoundingMode.HALF_UP));
    }

    private record Lines(List<PayslipItem> items, BigDecimal gross, BigDecimal deductions, BigDecimal net) {
    }

    private BigDecimal aggregate(List<PayDetail> details, Map<String, BigDecimal> amounts) {
        BigDecimal adjustmentTotal = BigDecimal.ZERO;
        for (PayDetail detail : details) {
            if (detail.sourceType() == DetailSourceType.ADJUSTMENT) {
                adjustmentTotal = adjustmentTotal.add(detail.amount());
            } else {
                amounts.merge(detail.payItemId(), detail.amount(), BigDecimal::add);
            }
        }
        return adjustmentTotal;
    }

    private void addItemLines(List<PayslipItem> items, Map<String, BigDecimal> amounts,
                              Map<String, PayItem> itemIndex) {
        for (Map.Entry<String, BigDecimal> entry : amounts.entrySet()) {
            PayItem meta = itemIndex.get(entry.getKey());
            String name = meta != null ? meta.name() : entry.getKey();
            ItemCategory category = meta != null ? meta.category() : ItemCategory.EARNING;
            items.add(new PayslipItem(entry.getKey(), name, category,
                    entry.getValue().setScale(2, RoundingMode.HALF_UP)));
        }
    }

    private void addAdjustmentLine(List<PayslipItem> items, BigDecimal adjustmentTotal) {
        if (adjustmentTotal.signum() == 0) {
            return;
        }
        items.add(new PayslipItem(ADJUSTMENT_ITEM_ID, "调整项", ItemCategory.EARNING,
                adjustmentTotal.setScale(2, RoundingMode.HALF_UP)));
    }

    private BigDecimal sumByCategory(List<PayslipItem> items, ItemCategory category) {
        return items.stream().filter(i -> i.category() == category)
                .map(PayslipItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
