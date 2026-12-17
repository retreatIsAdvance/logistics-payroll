package com.company.payroll.domain.scheme;


import com.company.payroll.domain.payee.Payee;
import java.util.List;

/**
 * 方案适用范围值对象：按岗位、用工类型、项目点筛选计薪主体；维度为空表示不限。
 */
public record Applicability(List<String> positions, List<String> employmentTypes, List<String> organizationIds) {

    /** 按岗位、用工类型与项目点判断方案是否适用于计薪主体；空范围表示不限制。 */
    public boolean matches(Payee payee) {
        return matches(payee, payee.organizationId());
    }

    /** 按作业/考勤所在组织判断方案是否适用于计薪主体；组织未限定时空范围匹配。 */
    public boolean matches(Payee payee, String organizationId) {
        return (positions.isEmpty() || positions.contains(payee.position()))
                && (employmentTypes.isEmpty() || employmentTypes.contains(payee.employmentType().name()))
                && (organizationIds.isEmpty() || organizationIds.contains(organizationId));
    }
}
