package com.company.payroll.domain.common;

import java.util.List;

/**
 * 事实导入结果：已接收数量与逐条拒收明细（幂等键 + 原因）。
 */
public record ImportResult(int accepted, List<Rejected> rejected) {

    public record Rejected(String key, String reason) {
    }
}
