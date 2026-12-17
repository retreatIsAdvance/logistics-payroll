package com.company.payroll.adapter.driving.web.support;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EventLabelsTest {

    private final EventLabels labels = new EventLabels();

    @Test
    void maps_all_domain_events_to_chinese_names_and_falls_back_for_unknown() {
        assertThat(labels.eventName("PayeeSaved")).isEqualTo("计薪主体已保存");
        assertThat(labels.eventName("TeamMembersSaved")).isEqualTo("班组成员已保存");
        assertThat(labels.eventName("SchemeCreated")).isEqualTo("薪酬方案已创建");
        assertThat(labels.eventName("SchemeItemsSaved")).isEqualTo("薪资项已保存");
        assertThat(labels.eventName("SchemeVersionPublished")).isEqualTo("方案版本已发布");
        assertThat(labels.eventName("SchemeVersionCopied")).isEqualTo("方案版本已复制");
        assertThat(labels.eventName("SchemeApplicabilityUpdated")).isEqualTo("薪酬方案适用范围已更新");
        assertThat(labels.eventName("PriceRuleCreated")).isEqualTo("单价规则已创建");
        assertThat(labels.eventName("PriceVersionPublished")).isEqualTo("单价新版本已发布");
        assertThat(labels.eventName("AllocationRuleSaved")).isEqualTo("分摊规则已保存");
        assertThat(labels.eventName("WorkRecordImported")).isEqualTo("作业记录已导入");
        assertThat(labels.eventName("WorkRecordReversed")).isEqualTo("作业已冲销");
        assertThat(labels.eventName("AttendanceImported")).isEqualTo("考勤记录已导入");
        assertThat(labels.eventName("PayrollRunStarted")).isEqualTo("算薪批次已开始");
        assertThat(labels.eventName("PayDetailGenerated")).isEqualTo("计价明细已生成");
        assertThat(labels.eventName("AdjustmentIncluded")).isEqualTo("调整项已计入");
        assertThat(labels.eventName("ExceptionRaised")).isEqualTo("异常记录已生成");
        assertThat(labels.eventName("PayslipGenerated")).isEqualTo("工资单已生成");
        assertThat(labels.eventName("PayrollRunCompleted")).isEqualTo("算薪批次已完成");
        assertThat(labels.eventName("PayslipConfirmed")).isEqualTo("工资单已确认");
        assertThat(labels.eventName("ExceptionResolved")).isEqualTo("异常记录已处理");
        assertThat(labels.eventName("TaxSocialEntered")).isEqualTo("外部税费已录入");
        assertThat(labels.eventName("FutureEvent")).isEqualTo("FutureEvent");
    }

    @Test
    void formats_occurred_at_as_local_yyyy_MM_dd_HH_mm_ss() {
        ZonedDateTime local = ZonedDateTime.of(2026, 12, 16, 14, 36, 40, 0, ZoneId.systemDefault());
        assertThat(labels.dateTime(local.toInstant())).isEqualTo("2026-12-16 14:36:40");
    }
}
