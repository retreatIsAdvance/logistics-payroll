package com.company.payroll.domain.work;

import java.util.List;

/**
 * 作业归属值对象：个人、固定班组或临时作业组（含成员与角色），决定作业数量归属与分摊方式。
 */
public record Ownership(OwnershipType type, String payeeId, String teamId, List<GroupMember> members) {

    public static Ownership personal(String payeeId) {
        return new Ownership(OwnershipType.PERSONAL, payeeId, null, List.of());
    }

    public static Ownership team(String teamId) {
        return new Ownership(OwnershipType.TEAM, null, teamId, List.of());
    }

    public static Ownership tempGroup(List<GroupMember> members) {
        return new Ownership(OwnershipType.TEMP_GROUP, null, null, List.copyOf(members));
    }

    public boolean isPersonal(String payeeId) {
        return type == OwnershipType.PERSONAL && this.payeeId.equals(payeeId);
    }

    public boolean hasMember(String payeeId) {
        return type == OwnershipType.TEMP_GROUP && members.stream().anyMatch(m -> m.payeeId().equals(payeeId));
    }
}
