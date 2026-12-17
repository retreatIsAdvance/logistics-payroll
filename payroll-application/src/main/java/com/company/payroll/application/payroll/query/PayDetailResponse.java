package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.paydetail.AllocationSnapshot;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.paydetail.RuleVersionRefs;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PayDetailResponse(String id, String runId, int runVersion, String payeeId, String organizationId,
                                String payItemId, DetailSourceType sourceType, List<String> sourceRecordKeys,
                                AllocationSnapshot allocationSnapshot, BigDecimal quantity,
                                BigDecimal unitPriceSnapshot, BigDecimal coefficientSnapshot,
                                RuleVersionRefs ruleVersionRefs, BigDecimal amount, LocalDate workDate,
                                String reason, String sourceRef) {

    public static PayDetailResponse from(PayDetail d) {
        return new PayDetailResponse(d.id(), d.runId(), d.runVersion(), d.payeeId(), d.organizationId(), d.payItemId(),
                d.sourceType(), d.sourceRecordKeys(), d.allocationSnapshot(), d.quantity(), d.unitPriceSnapshot(),
                d.coefficientSnapshot(), d.ruleVersionRefs(), d.amount(), d.workDate(), d.reason(), d.sourceRef());
    }
}
