package com.company.payroll.domain.common;

/**
 * 业务幂等键值对象：由来源系统、源单号、行号组成，保证事实重复导入不重复生效。
 */
public record IdempotencyKey(String sourceSystem, String sourceDocNo, String lineNo) {

    /** 幂等键的规范字符串形式（来源系统|源单号|行号）。 */
    public String asString() {
        return sourceSystem + "|" + sourceDocNo + "|" + lineNo;
    }

    /** 解析幂等键字符串，格式不合法即拒绝。 */
    public static IdempotencyKey parse(String text) {
        String[] parts = text.split("\\|");
        if (parts.length != 3) {
            throw new IllegalArgumentException("幂等键格式应为 来源系统|源单号|行号: " + text);
        }
        return new IdempotencyKey(parts[0], parts[1], parts[2]);
    }
}
