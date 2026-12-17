package com.company.payroll.adapter.driving.web.support;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 领域事件页面的中文展示词典与时间格式化：事件名映射为统一语言中文名，发生时间按本地时区展示。
 */
@Component("eventLabels")
public class EventLabels {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Map<String, String> CHINESE_NAMES = Map.ofEntries(
            Map.entry("PayeeSaved", "计薪主体已保存"),
            Map.entry("TeamMembersSaved", "班组成员已保存"),
            Map.entry("SchemeCreated", "薪酬方案已创建"),
            Map.entry("SchemeItemsSaved", "薪资项已保存"),
            Map.entry("SchemeVersionPublished", "方案版本已发布"),
            Map.entry("SchemeVersionCopied", "方案版本已复制"),
            Map.entry("SchemeApplicabilityUpdated", "薪酬方案适用范围已更新"),
            Map.entry("PriceRuleCreated", "单价规则已创建"),
            Map.entry("PriceVersionPublished", "单价新版本已发布"),
            Map.entry("AllocationRuleSaved", "分摊规则已保存"),
            Map.entry("WorkRecordImported", "作业记录已导入"),
            Map.entry("WorkRecordReversed", "作业已冲销"),
            Map.entry("AttendanceImported", "考勤记录已导入"),
            Map.entry("PayrollRunStarted", "算薪批次已开始"),
            Map.entry("PayDetailGenerated", "计价明细已生成"),
            Map.entry("AdjustmentIncluded", "调整项已计入"),
            Map.entry("ExceptionRaised", "异常记录已生成"),
            Map.entry("PayslipGenerated", "工资单已生成"),
            Map.entry("PayrollRunCompleted", "算薪批次已完成"),
            Map.entry("PayslipConfirmed", "工资单已确认"),
            Map.entry("ExceptionResolved", "异常记录已处理"),
            Map.entry("TaxSocialEntered", "外部税费已录入"));

    /** 领域事件英文名对应的中文业务名，未知事件回退为英文名。 */
    public String eventName(String eventName) {
        return CHINESE_NAMES.getOrDefault(eventName, eventName);
    }

    /** 将事件发生瞬间按服务器本地时区格式化为 yyyy-MM-dd HH:mm:ss。 */
    public String dateTime(Instant occurredAt) {
        return DATE_TIME.format(occurredAt.atZone(ZoneId.systemDefault()));
    }
}
