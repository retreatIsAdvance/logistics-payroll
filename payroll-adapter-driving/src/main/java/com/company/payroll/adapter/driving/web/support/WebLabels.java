package com.company.payroll.adapter.driving.web.support;

import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.work.OwnershipType;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.payrollrun.RunStatus;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.scheme.VersionStatus;
import org.springframework.stereotype.Component;

@Component("labels")
public class WebLabels {

    public String category(ItemCategory v) {
        return switch (v) {
            case EARNING -> "收入";
            case DEDUCTION -> "扣减";
        };
    }

    public String sourceType(DetailSourceType v) {
        return switch (v) {
            case FIXED -> "固定额";
            case WORK -> "作业";
            case ATTENDANCE -> "考勤";
            case EXTERNAL -> "外部传入";
            case ADJUSTMENT -> "调整项";
        };
    }

    public String calcMethod(CalcMethod v) {
        return switch (v) {
            case FIXED -> "固定额";
            case QUANTITY -> "单价×数量";
            case EXTERNAL -> "外部传入";
            case FORMULA -> "公式";
        };
    }

    public String attributionMode(AttributionMode v) {
        if (v == null) {
            return "-";
        }
        return switch (v) {
            case BY_DAYS -> "按天拆分";
            case PRIMARY_ORGANIZATION -> "归主组织";
            case SPECIFIED_ORGANIZATION -> "归指定组织";
        };
    }

    public String quantitySource(QuantitySource v) {
        return switch (v) {
            case WORK -> "作业";
            case ATTENDANCE -> "考勤";
            case NONE -> "无";
        };
    }

    public String shift(Shift v) {
        return switch (v) {
            case DAY -> "白班";
            case NIGHT -> "夜班";
            case ANY -> "不限班次";
        };
    }

    public String periodType(PeriodType v) {
        return switch (v) {
            case MONTH -> "月结";
            case DAY -> "日结";
        };
    }

    public String runStatus(RunStatus v) {
        return switch (v) {
            case RUNNING -> "运行中";
            case COMPLETED -> "已完成";
            case FAILED -> "失败";
        };
    }

    public String payslipStatus(PayslipStatus v) {
        return switch (v) {
            case DRAFT -> "草稿";
            case CONFIRMED -> "已确认";
            case EXCEPTION -> "异常";
        };
    }

    public String exceptionType(ExceptionType v) {
        return switch (v) {
            case SCHEME_RESOLUTION -> "方案套用失败";
            case WORK_WITHOUT_ATTENDANCE -> "有作业无考勤";
            case ATTENDANCE_WITHOUT_WORK -> "有考勤无作业";
            case PRICE_NOT_FOUND -> "单价缺失";
            case ALLOCATION_WEIGHT_MISSING -> "分摊权重缺失";
            case IMPORT_VALIDATION -> "导入校验失败";
        };
    }

    public String exceptionStatus(ExceptionStatus v) {
        return switch (v) {
            case OPEN -> "待处理";
            case RESOLVED -> "已处理";
        };
    }

    public String versionStatus(VersionStatus v) {
        return switch (v) {
            case DRAFT -> "草稿";
            case PUBLISHED -> "已发布";
            case RETIRED -> "已停用";
        };
    }

    public String allocationMethod(AllocationMethod v) {
        return switch (v) {
            case EQUAL -> "均分";
            case WEIGHT -> "按权重数量";
            case ROLE_RATIO -> "按角色比例";
        };
    }

    public String employmentType(EmploymentType v) {
        return switch (v) {
            case REGULAR -> "正式工";
            case TEMP -> "临时工";
            case DAILY -> "日结临时工";
        };
    }

    public String employmentType(String name) {
        try {
            return employmentType(EmploymentType.valueOf(name));
        } catch (IllegalArgumentException e) {
            return name;
        }
    }

    public String ownershipType(OwnershipType v) {
        return switch (v) {
            case PERSONAL -> "个人";
            case TEAM -> "固定班组";
            case TEMP_GROUP -> "临时组";
        };
    }

    public String factStatus(FactStatus v) {
        return switch (v) {
            case RECEIVED -> "已接收";
            case VALIDATED -> "已校验";
            case PRICED -> "已计价";
            case REVERSED -> "已冲销";
        };
    }

    public String attendanceStatus(AttendanceStatus v) {
        return switch (v) {
            case PRESENT -> "出勤";
            case ABSENT -> "缺勤";
            case LEAVE -> "请假";
            case OVERTIME -> "加班";
        };
    }
}
