package com.company.payroll.domain.common;

import java.time.Instant;

/**
 * 时钟端口：领域层与编排需要「当前时间」时经此获取，便于测试固定时间。
 */
@FunctionalInterface
public interface ClockPort {
    Instant now();
}
