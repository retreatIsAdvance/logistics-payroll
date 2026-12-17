package com.company.payroll.domain.service;

import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.paydetail.AllocationSnapshot;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.work.OwnershipType;
import com.company.payroll.domain.work.WorkRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分摊领域服务：按分摊规则把一条作业记录的数量分给作业组各成员，支持平均、角色比例与按权重（从作业/考勤事实汇总），并输出可追溯的分摊快照。
 */
public class AllocationEngine {

    public record Share(String payeeId, BigDecimal quantity, AllocationSnapshot snapshot, List<String> weightSourceKeys) {
    }

    public Map<String, Share> allocate(WorkRecord record, List<GroupMember> members, AllocationRule rule,
                                       AllocationFacts facts) {
        if (members.isEmpty()) {
            throw new DomainException(ExceptionType.ALLOCATION_WEIGHT_MISSING,
                    "作业记录 " + record.key().asString() + " 无可分摊成员");
        }
        return new AllocationComputation(record, members, rule, facts).shares();
    }

    private static final class AllocationComputation {
        private final WorkRecord record;
        private final List<GroupMember> members;
        private final AllocationRule rule;
        private final AllocationFacts facts;
        private final Map<String, BigDecimal> weights = new LinkedHashMap<>();
        private final Map<String, BigDecimal> ratios = new LinkedHashMap<>();
        private final Map<String, List<String>> weightKeys = new LinkedHashMap<>();

        private AllocationComputation(WorkRecord record, List<GroupMember> members, AllocationRule rule,
                                      AllocationFacts facts) {
            this.record = record;
            this.members = members;
            this.rule = rule;
            this.facts = facts;
        }

        private Map<String, Share> shares() {
            computeRatios();
            Map<String, Share> shares = new LinkedHashMap<>();
            for (GroupMember member : members) {
                shares.put(member.payeeId(), shareOf(member));
            }
            return shares;
        }

        private void computeRatios() {
            switch (rule.method()) {
                case WEIGHT -> weightRatios();
                case ROLE_RATIO -> roleRatios();
                default -> equalRatios();
            }
        }

        private void weightRatios() {
            for (GroupMember member : members) {
                List<String> keys = new ArrayList<>();
                weights.put(member.payeeId(), weightOf(member, keys));
                weightKeys.put(member.payeeId(), keys);
            }
            BigDecimal totalWeight = weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalWeight.signum() == 0) {
                throw new DomainException(ExceptionType.ALLOCATION_WEIGHT_MISSING,
                        "作业记录 " + record.key().asString() + " 权重事实合计为 0");
            }
            for (GroupMember member : members) {
                ratios.put(member.payeeId(),
                        weights.get(member.payeeId()).divide(totalWeight, 6, RoundingMode.HALF_UP));
            }
        }

        private void roleRatios() {
            for (GroupMember member : members) {
                BigDecimal ratio = rule.roleRatios().get(member.role());
                if (ratio == null) {
                    throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                            "分摊规则 " + rule.id() + " 缺少角色比例: " + member.role());
                }
                ratios.put(member.payeeId(), ratio);
            }
        }

        private void equalRatios() {
            BigDecimal equal = BigDecimal.ONE.divide(BigDecimal.valueOf(members.size()), 6, RoundingMode.HALF_UP);
            for (GroupMember member : members) {
                ratios.put(member.payeeId(), equal);
            }
        }

        private Share shareOf(GroupMember member) {
            BigDecimal shareQty = record.quantity().multiply(ratios.get(member.payeeId()))
                    .setScale(6, RoundingMode.HALF_UP);
            AllocationSnapshot snapshot = new AllocationSnapshot(rule.method().name(), record.key().asString(),
                    Map.copyOf(weights), Map.copyOf(ratios), shareQty);
            return new Share(member.payeeId(), shareQty, snapshot,
                    weightKeys.getOrDefault(member.payeeId(), List.of()));
        }

        private BigDecimal weightOf(GroupMember member, List<String> matchedKeys) {
            WeightSource source = rule.weightSource();
            if (source == null) {
                throw new DomainException(ExceptionType.IMPORT_VALIDATION, "WEIGHT 分摊缺少 weightSource 配置");
            }
            if (source.sourceType() == QuantitySource.ATTENDANCE) {
                return attendanceWeight(member, source, matchedKeys);
            }
            return workWeight(member, source, matchedKeys);
        }

        private BigDecimal attendanceWeight(GroupMember member, WeightSource source, List<String> matchedKeys) {
            BigDecimal sum = BigDecimal.ZERO;
            for (AttendanceRecord attendance : facts.attendanceFacts()) {
                if (matchesAttendance(member, attendance)) {
                    sum = sum.add(attendance.quantityOf(source.unit()));
                    matchedKeys.add(attendance.key().asString());
                }
            }
            return sum;
        }

        private boolean matchesAttendance(GroupMember member, AttendanceRecord attendance) {
            return attendance.payeeId().equals(member.payeeId())
                    && attendance.date().equals(record.workDate())
                    && attendance.countsAsAttendance();
        }

        private BigDecimal workWeight(GroupMember member, WeightSource source, List<String> matchedKeys) {
            BigDecimal sum = BigDecimal.ZERO;
            for (WorkRecord fact : facts.workFacts()) {
                if (!matchesWork(member, source, fact)) {
                    continue;
                }
                sum = sum.add(fact.quantity());
                matchedKeys.add(fact.key().asString());
            }
            return sum;
        }

        private boolean matchesWork(GroupMember member, WeightSource source, WorkRecord fact) {
            if (!fact.ownership().isPersonal(member.payeeId())
                    || !source.process().equals(fact.process())
                    || !source.unit().equals(fact.unit())) {
                return false;
            }
            // 临时作业组按「同源单号 + 成员」匹配，固定班组按「人 + 作业日期」匹配，防同日多趟串数
            return record.ownership().type() == OwnershipType.TEMP_GROUP
                    ? fact.sourceDocNo().equals(record.sourceDocNo())
                    : fact.workDate().equals(record.workDate());
        }
    }
}
