package com.company.payroll.domain.paydetail;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 计价明细聚合根：一次算薪中某计薪主体某薪资项的一笔金额及其计算依据（数量、单价/系数快照、规则版本、分摊快照），可按新批次版本复制。
 */
public record PayDetail(String id, String runId, int runVersion, String payeeId, String organizationId, String payItemId,
                        DetailSourceType sourceType, List<String> sourceRecordKeys, AllocationSnapshot allocationSnapshot,
                        BigDecimal quantity, BigDecimal unitPriceSnapshot, BigDecimal coefficientSnapshot,
                        RuleVersionRefs ruleVersionRefs, BigDecimal amount, LocalDate workDate,
                        String reason, String sourceRef) {

    /** 把计价明细复制到新批次版本（保持来源与金额依据）。 */
    public PayDetail copyForRun(String newRunId, int newRunVersion) {
        return new PayDetail(java.util.UUID.randomUUID().toString(), newRunId, newRunVersion, payeeId, organizationId, payItemId,
                sourceType, sourceRecordKeys, allocationSnapshot, quantity, unitPriceSnapshot, coefficientSnapshot,
                ruleVersionRefs, amount, workDate, reason, sourceRef);
    }
}
