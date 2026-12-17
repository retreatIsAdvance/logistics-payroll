package com.company.payroll.domain.work;

/**
 * 临时作业组成员值对象：计薪主体与角色。
 */
public record GroupMember(String payeeId, String role) {
}
