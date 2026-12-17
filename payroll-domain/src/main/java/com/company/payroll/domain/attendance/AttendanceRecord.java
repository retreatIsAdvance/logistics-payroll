package com.company.payroll.domain.attendance;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.exception.ExceptionType;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 考勤记录聚合根：按幂等键唯一标识某计薪主体某天的出勤状态、工时与天数；出勤/加班计入考勤，可提供「小时」或「天」数量供计价。
 */
public record AttendanceRecord(IdempotencyKey key, String organizationId, String payeeId, LocalDate date, Shift shift,
                               AttendanceStatus status, BigDecimal hours, BigDecimal days, BigDecimal scheduledDays) {

    /** 出勤与加班计入考勤，其余状态不计入。 */
    public boolean countsAsAttendance() {
        return status == AttendanceStatus.PRESENT || status == AttendanceStatus.OVERTIME;
    }

    /** 导入前校验日期、工时与天数必填。 */
    public void validateForImport() {
        if (organizationId == null || organizationId.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "考勤记录缺少组织");
        }
        if (date == null || hours == null || days == null) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "考勤记录缺少日期/工时/天数");
        }
    }

    /** 按计价单位返回考勤数量：小时取工时、天取天数，其余单位拒绝。 */
    public BigDecimal quantityOf(String unit) {
        return switch (unit) {
            case "小时" -> hours;
            case "天" -> days;
            default -> throw new DomainException(ExceptionType.IMPORT_VALIDATION, "考勤不支持的单位: " + unit);
        };
    }
}
