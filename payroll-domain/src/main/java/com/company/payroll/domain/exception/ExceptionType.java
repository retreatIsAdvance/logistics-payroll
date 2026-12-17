package com.company.payroll.domain.exception;

/**
 * 异常类型：方案解析失败、有作业无考勤、有考勤无作业、单价缺失、分摊权重缺失、导入校验失败。
 */
public enum ExceptionType {
    SCHEME_RESOLUTION, WORK_WITHOUT_ATTENDANCE, ATTENDANCE_WITHOUT_WORK,
    PRICE_NOT_FOUND, ALLOCATION_WEIGHT_MISSING, IMPORT_VALIDATION
}
