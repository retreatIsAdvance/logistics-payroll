package com.company.payroll.domain.paydetail;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 分摊快照值对象：记录计价明细对应的分摊方式、源记录、权重、比例与份额，便于追溯与对账。
 */
public record AllocationSnapshot(String method, String sourceRecordKey, Map<String, BigDecimal> weights,
                                 Map<String, BigDecimal> ratios, BigDecimal shareQuantity) {
}
