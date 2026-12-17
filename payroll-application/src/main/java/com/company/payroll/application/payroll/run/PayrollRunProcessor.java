package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.exception.event.ExceptionRaised;
import com.company.payroll.domain.paydetail.event.AdjustmentIncluded;
import com.company.payroll.domain.paydetail.event.PayDetailGenerated;
import com.company.payroll.domain.payrollrun.event.PayrollRunCompleted;
import com.company.payroll.domain.payslip.event.PayslipGenerated;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.paydetail.AllocationSnapshot;
import com.company.payroll.domain.paydetail.DetailSourceType;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.paydetail.RuleVersionRefs;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceVersion;
import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.scheme.item.ExternalKey;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.service.AllocationEngine;
import com.company.payroll.domain.service.AllocationFacts;
import com.company.payroll.domain.service.PayslipAssembler;
import com.company.payroll.domain.service.PricingEngine;
import com.company.payroll.domain.service.ReconciliationService;
import com.company.payroll.domain.service.SchemeResolver;
import com.company.payroll.domain.tax.TaxSocial;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.work.WorkRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 跑批处理协作者：逐计薪主体解析方案、对账、计价（固定额/外部/数量/调整项）、装配工资单并收集异常。
 */
final class PayrollRunProcessor {

    private final PayrollRunContext context;
    private final PayrollRunStore store;
    private final PayrollRunFactsLoader factsLoader;
    private final AllocationFacts allocationFacts;
    private final SchemeResolver resolver = new SchemeResolver();
    private final PricingEngine pricingEngine = new PricingEngine();
    private final AllocationEngine allocationEngine = new AllocationEngine();
    private final ReconciliationService reconciliation = new ReconciliationService();
    private final PayslipAssembler assembler = new PayslipAssembler();
    private final List<PayDetail> details = new ArrayList<>();
    private final List<Payslip> slips = new ArrayList<>();
    private final List<ExceptionRecord> exceptions = new ArrayList<>();
    private final Set<String> pricedWorkKeys = new HashSet<>();

    PayrollRunProcessor(PayrollRunContext context, PayrollRunStore store, PayrollRunFactsLoader factsLoader) {
        this.context = context;
        this.store = store;
        this.factsLoader = factsLoader;
        this.allocationFacts = new AllocationFacts(context.facts().allWork(), context.facts().allAttendance());
    }

    PayrollRun execute() {
        for (Payee payee : context.facts().payees()) {
            processPayee(payee);
        }
        factsLoader.markPriced(pricedWorkKeys);
        PayrollRun completed = store.completeRun(context.run(), details, slips, exceptions);
        // 领域事件：算薪批次已完成（计价明细、工资单与异常记录同时落库）
        context.runtime().events().publish(new PayrollRunCompleted(context.runtime().events().now(),
                completed.id(), completed.version(), details.size(), slips.size(), exceptions.size()));
        return completed;
    }

    private void processPayee(Payee payee) {
        List<String> candidates = candidateOrganizations(payee);
        Map<String, SchemeResolver.ResolvedScheme> active = new LinkedHashMap<>();
        List<OrganizationFailure> failures = new ArrayList<>();
        resolveActiveOrganizations(payee, candidates, active, failures);
        if (active.isEmpty() && failures.isEmpty()) {
            return;
        }
        if (copyLocked(payee)) {
            return;
        }
        if (active.isEmpty()) {
            recordFailures(payee, failures);
            slips.add(assemble(payee, List.of(), Map.of(), true));
            return;
        }
        recordFailures(payee, failures);
        finishPayee(payee, priceAll(payee, active));
    }

    private void resolveActiveOrganizations(Payee payee, List<String> candidates,
                                            Map<String, SchemeResolver.ResolvedScheme> active,
                                            List<OrganizationFailure> failures) {
        for (String organizationId : candidates) {
            if (!context.scope().includesOrganization(organizationId)) {
                continue;
            }
            tryResolve(payee, organizationId, active, failures);
        }
    }

    private void tryResolve(Payee payee, String organizationId,
                            Map<String, SchemeResolver.ResolvedScheme> active,
                            List<OrganizationFailure> failures) {
        try {
            SchemeResolver.ResolvedScheme resolved = resolver.resolve(payee, organizationId,
                    context.period(), context.rules().schemes());
            if (context.scope().includesScheme(resolved.scheme().id())) {
                active.put(organizationId, resolved);
            }
        } catch (DomainException e) {
            failures.add(new OrganizationFailure(organizationId, e));
        }
    }

    private void recordFailures(Payee payee, List<OrganizationFailure> failures) {
        for (OrganizationFailure failure : failures) {
            exceptions.add(newException(failure.error().type(), payee.id(), failure.organizationId(),
                    failure.error().getMessage()));
        }
    }

    private List<PayeePricing> priceAll(Payee payee, Map<String, SchemeResolver.ResolvedScheme> active) {
        Map<String, Long> daysByOrganization = daysByOrganization(payee);
        List<PayeePricing> pricings = new ArrayList<>();
        for (Map.Entry<String, SchemeResolver.ResolvedScheme> entry : active.entrySet()) {
            PayeePricing pricing = preparePayee(payee, entry.getKey(), entry.getValue(), daysByOrganization);
            reconcile(pricing);
            pricings.add(pricing);
        }
        return pricings;
    }

    /** 候选组织：主组织 + 周期内作业/考勤所在组织 + 跨期纠错作业组织 + 方案指定归属组织。 */
    private List<String> candidateOrganizations(Payee payee) {
        TreeSet<String> organizations = new TreeSet<>();
        addPrimaryOrganization(payee, organizations);
        collectFactOrganizations(payee, organizations);
        addSpecifiedAttributionOrganizations(payee, organizations);
        return List.copyOf(organizations);
    }

    private void addPrimaryOrganization(Payee payee, Set<String> organizations) {
        if (payee.organizationId() != null && !payee.organizationId().isBlank()) {
            organizations.add(payee.organizationId());
        }
    }

    private void collectFactOrganizations(Payee payee, Set<String> organizations) {
        context.facts().periodWork().stream()
                .filter(w -> w.belongsTo(payee, context.rules().teams()))
                .forEach(w -> organizations.add(w.organizationId()));
        context.facts().periodAttendance().stream()
                .filter(a -> a.payeeId().equals(payee.id()))
                .forEach(a -> organizations.add(a.organizationId()));
        context.facts().allWork().stream()
                .filter(w -> w.isCorrection() && w.belongsTo(payee, context.rules().teams()))
                .forEach(w -> organizations.add(w.organizationId()));
    }

    private void addSpecifiedAttributionOrganizations(Payee payee, Set<String> organizations) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String organizationId : List.copyOf(organizations)) {
                for (String specified : specifiedOrganizations(payee, organizationId)) {
                    if (organizations.add(specified)) {
                        changed = true;
                    }
                }
            }
        }
    }

    private List<String> specifiedOrganizations(Payee payee, String organizationId) {
        try {
            SchemeResolver.ResolvedScheme resolved = resolver.resolve(payee, organizationId,
                    context.period(), context.rules().schemes());
            return resolved.version().items().stream()
                    .filter(i -> (i.calcMethod() == CalcMethod.FIXED || i.calcMethod() == CalcMethod.EXTERNAL)
                            && i.attributionMode() == AttributionMode.SPECIFIED_ORGANIZATION
                            && i.attributionOrganizationId() != null)
                    .map(PayItem::attributionOrganizationId).toList();
        } catch (DomainException ignored) {
            return List.of();
        }
    }

    /** 按计薪主体周期内作业/考勤事实统计各组织天数，用于按天拆分固定额与外部项（不随跑批范围裁剪）。 */
    private Map<String, Long> daysByOrganization(Payee payee) {
        Map<String, Set<LocalDate>> dates = new TreeMap<>();
        for (WorkRecord record : context.facts().periodWork()) {
            if (record.status() != FactStatus.REVERSED && record.belongsTo(payee, context.rules().teams())) {
                dates.computeIfAbsent(record.organizationId(), k -> new HashSet<>()).add(record.workDate());
            }
        }
        for (AttendanceRecord attendance : context.facts().periodAttendance()) {
            if (attendance.payeeId().equals(payee.id()) && attendance.countsAsAttendance()) {
                dates.computeIfAbsent(attendance.organizationId(), k -> new HashSet<>()).add(attendance.date());
            }
        }
        Map<String, Long> days = new TreeMap<>();
        dates.forEach((organizationId, value) -> days.put(organizationId, (long) value.size()));
        return days;
    }

    private boolean copyLocked(Payee payee) {
        Optional<Payslip> confirmed = store.confirmedSlip(payee.id(), context.period());
        if (confirmed.isEmpty()) {
            return false;
        }
        store.saveCopiedSlip(confirmed.get(), context.run());
        details.addAll(store.copyDetails(confirmed.get(), context.run()));
        return true;
    }

    private PayeePricing preparePayee(Payee payee, String organizationId, SchemeResolver.ResolvedScheme resolved,
                                      Map<String, Long> daysByOrganization) {
        SchemeVersion schemeVersion = resolved.version();
        List<WorkRecord> myWork = context.facts().periodWork().stream()
                .filter(w -> organizationId.equals(w.organizationId())
                        && w.belongsTo(payee, context.rules().teams())).toList();
        List<AttendanceRecord> myAttendance = context.facts().periodAttendance().stream()
                .filter(a -> payee.id().equals(a.payeeId()) && organizationId.equals(a.organizationId())).toList();
        return new PayeePricing(payee, organizationId, resolved.scheme().id(), schemeVersion, myWork, myAttendance,
                daysByOrganization);
    }

    private void reconcile(PayeePricing pricing) {
        boolean hasWorkItems = pricing.schemeVersion().items().stream()
                .anyMatch(i -> i.calcMethod() == CalcMethod.QUANTITY && i.quantitySource() == QuantitySource.WORK);
        Set<LocalDate> workDates = pricing.myWork().stream().filter(w -> w.status() != FactStatus.REVERSED)
                .map(WorkRecord::workDate).collect(Collectors.toSet());
        Set<LocalDate> attendanceDates = pricing.myAttendance().stream().filter(AttendanceRecord::countsAsAttendance)
                .map(AttendanceRecord::date).collect(Collectors.toSet());
        boolean exempt = context.runtime().exempt(pricing.payee().position());
        for (var issue : reconciliation.reconcile(workDates, attendanceDates, hasWorkItems, exempt)) {
            exceptions.add(newException(issue.type(), pricing.payee().id(), issue.date().toString(), issue.message()));
        }
    }

    private void finishPayee(Payee payee, List<PayeePricing> pricings) {
        List<PayDetail> payeeDetails = new ArrayList<>();
        Map<String, PayItem> itemIndex = new LinkedHashMap<>();
        for (PayeePricing pricing : pricings) {
            pricePayee(pricing, payeeDetails);
            itemIndex.putAll(itemIndex(pricing.schemeVersion()));
        }
        boolean hasOpenException = exceptions.stream().anyMatch(e -> e.payeeId().equals(payee.id()))
                || store.hasOpenException(payee.id(), context.period());
        slips.add(assemble(payee, payeeDetails, itemIndex, hasOpenException));
        payeeDetails.forEach(this::publishDetail);
        details.addAll(payeeDetails);
    }

    private void pricePayee(PayeePricing pricing, List<PayDetail> payeeDetails) {
        for (PayItem item : orderedItems(pricing.schemeVersion())) {
            priceItemSafely(pricing, item, payeeDetails);
        }
        payeeDetails.addAll(adjustments(pricing));
    }

    private List<PayItem> orderedItems(SchemeVersion schemeVersion) {
        return schemeVersion.items().stream().sorted(Comparator.comparingInt(PayItem::order)).toList();
    }

    private void priceItemSafely(PayeePricing pricing, PayItem item, List<PayDetail> out) {
        try {
            out.addAll(priceItem(pricing, item));
        } catch (DomainException e) {
            exceptions.add(newException(e.type(), pricing.payee().id(), item.id(), e.getMessage()));
        }
    }

    private Map<String, PayItem> itemIndex(SchemeVersion schemeVersion) {
        return schemeVersion.items().stream().collect(Collectors.toMap(PayItem::id, Function.identity()));
    }

    private Payslip assemble(Payee payee, List<PayDetail> payeeDetails, Map<String, PayItem> itemIndex,
                             boolean hasOpenException) {
        PayslipAssembler.Assembly assembly = new PayslipAssembler.Assembly(UUID.randomUUID().toString(),
                payee.id(), context.period(), context.run(), payeeDetails, itemIndex, hasOpenException);
        Payslip slip = assembler.assemble(assembly);
        // 领域事件：工资单已生成（存在未处理异常时为异常状态）
        context.runtime().events().publish(new PayslipGenerated(context.runtime().events().now(),
                slip.id(), slip.payeeId(), slip.period(), slip.runId(), slip.runVersion(), slip.net(), slip.status()));
        return slip;
    }

    private void publishDetail(PayDetail detail) {
        var events = context.runtime().events();
        if (detail.sourceType() == DetailSourceType.ADJUSTMENT) {
            // 领域事件：调整项已计入（已确认周期的纠错作业进入后续批次）
            events.publish(new AdjustmentIncluded(events.now(), detail.runId(), detail.runVersion(),
                    detail.payeeId(), detail.amount(), detail.reason(), detail.sourceRef()));
            return;
        }
        // 领域事件：计价明细已生成
        events.publish(new PayDetailGenerated(events.now(), detail.runId(), detail.runVersion(),
                detail.payeeId(), detail.payItemId(), detail.sourceType(), detail.quantity(), detail.amount()));
    }

    private List<PayDetail> priceItem(PayeePricing pricing, PayItem item) {
        return switch (item.calcMethod()) {
            case FIXED -> priceFixed(pricing, item);
            case EXTERNAL -> priceExternal(pricing, item);
            case QUANTITY -> priceQuantity(pricing, item);
            case FORMULA -> throw new DomainException(ExceptionType.IMPORT_VALIDATION, "v0.1 不支持公式薪资项");
        };
    }

    private List<PayDetail> priceFixed(PayeePricing pricing, PayItem item) {
        if (!pricing.payee().employedDuring(context.period())) {
            return List.of();
        }
        BigDecimal fullAmount = item.fixedAmount().multiply(pricing.payee().employmentFactor(context.period()));
        BigDecimal amount = attributedAmount(pricing, item, fullAmount);
        if (amount == null) {
            return List.of();
        }
        return List.of(draft(pricing, item.id(), DetailSourceType.FIXED)
                .refs(RuleVersionRefs.schemeOnly(pricing.schemeId(), pricing.schemeVersion().versionNo()))
                .amount(amount).workDate(context.period().start()).build(context.run()));
    }

    private List<PayDetail> priceExternal(PayeePricing pricing, PayItem item) {
        TaxSocial taxSocial = context.runtime().taxSocialPort().amounts(pricing.payee().id(), context.period());
        BigDecimal fullAmount = switch (ExternalKey.from(item.externalKey())) {
            case TAX -> taxSocial.tax();
            case SOCIAL -> taxSocial.social();
        };
        BigDecimal amount = attributedAmount(pricing, item, fullAmount);
        if (amount == null) {
            return List.of();
        }
        return List.of(draft(pricing, item.id(), DetailSourceType.EXTERNAL)
                .refs(RuleVersionRefs.schemeOnly(pricing.schemeId(), pricing.schemeVersion().versionNo()))
                .amount(amount).workDate(context.period().start()).build(context.run()));
    }

    /** 按固定额/外部项归属方式计算当前组织应得金额：主组织全额、指定组织全额或按组织事实天数拆分（最后组织吸收舍入差）。 */
    private BigDecimal attributedAmount(PayeePricing pricing, PayItem item, BigDecimal fullAmount) {
        BigDecimal total = fullAmount.setScale(2, RoundingMode.HALF_UP);
        AttributionMode mode = item.attributionMode() == null
                ? AttributionMode.PRIMARY_ORGANIZATION : item.attributionMode();
        return switch (mode) {
            case PRIMARY_ORGANIZATION -> pricing.organizationId().equals(pricing.payee().organizationId())
                    ? total : null;
            case SPECIFIED_ORGANIZATION -> pricing.organizationId().equals(item.attributionOrganizationId())
                    ? total : null;
            case BY_DAYS -> shareByDays(pricing, total);
        };
    }

    private BigDecimal shareByDays(PayeePricing pricing, BigDecimal total) {
        Map<String, Long> days = pricing.daysByOrganization();
        List<String> organizations = organizationsWithDays(days);
        if (organizations.isEmpty()) {
            return pricing.organizationId().equals(pricing.payee().organizationId()) ? total : null;
        }
        if (!organizations.contains(pricing.organizationId())) {
            return null;
        }
        return shareForOrganization(pricing.organizationId(), organizations, days, total);
    }

    private BigDecimal shareForOrganization(String targetOrganizationId, List<String> organizations,
                                            Map<String, Long> days, BigDecimal total) {
        long totalDays = organizations.stream().mapToLong(organizationId -> days.get(organizationId)).sum();
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < organizations.size(); i++) {
            String organizationId = organizations.get(i);
            BigDecimal share = i == organizations.size() - 1
                    ? total.subtract(allocated)
                    : proportionalShare(total, days.get(organizationId), totalDays);
            if (organizationId.equals(targetOrganizationId)) {
                return share;
            }
            allocated = allocated.add(share);
        }
        return null;
    }

    private List<String> organizationsWithDays(Map<String, Long> days) {
        return days.entrySet().stream().filter(e -> e.getValue() > 0)
                .map(Map.Entry::getKey).sorted().toList();
    }

    private BigDecimal proportionalShare(BigDecimal total, long days, long totalDays) {
        return total.multiply(BigDecimal.valueOf(days))
                .divide(BigDecimal.valueOf(totalDays), 2, RoundingMode.HALF_UP);
    }

    private List<PayDetail> priceQuantity(PayeePricing pricing, PayItem item) {
        if (item.quantitySource() == QuantitySource.WORK) {
            return priceWorkRecords(pricing, item);
        }
        if (item.quantitySource() == QuantitySource.ATTENDANCE) {
            return priceAttendance(pricing, item);
        }
        return List.of();
    }

    private List<PayDetail> priceWorkRecords(PayeePricing pricing, PayItem item) {
        List<PayDetail> out = new ArrayList<>();
        for (WorkRecord record : pricing.myWork()) {
            if (record.status() == FactStatus.REVERSED
                    || !item.processFilter().matchesWork(record.process(), record.unit(), record.shift())) {
                continue;
            }
            out.add(priceWorkRecord(pricing, item, record, new DetailOrigin(DetailSourceType.WORK, null, null)));
        }
        return out;
    }

    private List<PayDetail> priceAttendance(PayeePricing pricing, PayItem item) {
        List<PayDetail> out = new ArrayList<>();
        for (AttendanceRecord attendance : pricing.myAttendance()) {
            if (!attendance.countsAsAttendance()
                    || !item.processFilter().matchesAttendance(attendance.shift())) {
                continue;
            }
            out.add(priceAttendanceRecord(pricing, item, attendance));
        }
        return out;
    }

    private PayDetail priceAttendanceRecord(PayeePricing pricing, PayItem item, AttendanceRecord attendance) {
        BigDecimal quantity = attendance.quantityOf(item.processFilter().unit());
        SelectedPrice price = attendancePrice(item, attendance);
        RuleVersionRefs refs = RuleVersionRefs.schemeOnly(pricing.schemeId(), pricing.schemeVersion().versionNo())
                .withPrice(price.rule().id(), price.version().versionNo());
        return draft(pricing, item.id(), DetailSourceType.ATTENDANCE)
                .sources(List.of(attendance.key().asString()))
                .quantity(quantity).unitPrice(price.version().unitPrice())
                .refs(refs)
                .amount(pricingEngine.amount(quantity, price.version().unitPrice()))
                .workDate(attendance.date()).build(context.run());
    }

    private SelectedPrice attendancePrice(PayItem item, AttendanceRecord attendance) {
        PriceRule rule = pricingEngine.selectRule(context.rules().priceRules(), item.processFilter().process(),
                        item.processFilter().unit(), attendance.shift())
                .orElseThrow(() -> new DomainException(ExceptionType.PRICE_NOT_FOUND,
                        "无匹配单价规则: " + item.processFilter()));
        return new SelectedPrice(rule, pricingEngine.priceVersion(rule, attendance.date()));
    }

    private PayDetail priceWorkRecord(PayeePricing pricing, PayItem item, WorkRecord record, DetailOrigin origin) {
        AllocationPart part = allocationPart(pricing, item, record);
        SelectedPrice price = workPrice(record, item);
        String payItemId = item != null ? item.id() : PayslipAssembler.ADJUSTMENT_ITEM_ID;
        pricedWorkKeys.add(record.key().asString());
        RuleVersionRefs refs = RuleVersionRefs.schemeOnly(pricing.schemeId(), pricing.schemeVersion().versionNo())
                .withPrice(price.rule().id(), price.version().versionNo())
                .withAllocation(part.allocationRuleId(), part.allocationVersion());
        BigDecimal amount = pricingEngine.amount(part.quantity(), price.version().unitPrice());
        return draft(pricing, payItemId, origin.sourceType())
                .sources(part.sourceKeys()).snapshot(part.snapshot())
                .quantity(part.quantity()).unitPrice(price.version().unitPrice())
                .refs(refs).amount(amount).workDate(record.workDate())
                .origin(origin.reason(), origin.sourceRef())
                .build(context.run());
    }

    private AllocationPart allocationPart(PayeePricing pricing, PayItem item, WorkRecord record) {
        List<GroupMember> members = record.members(context.rules().teams());
        List<String> sourceKeys = new ArrayList<>(List.of(record.key().asString()));
        if (members.size() <= 1) {
            return new AllocationPart(record.quantity(), null, null, null, sourceKeys);
        }
        if (item == null || item.allocationRuleRef() == null) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "组级作业记录必须显式配置分摊规则: " + record.key().asString());
        }
        AllocationRule rule = requireAllocationRule(item.allocationRuleRef());
        RuleVersion ruleVersion = allocationVersion(rule, record.workDate());
        var share = requireShare(pricing.payee().id(), allocationEngine.allocate(record, members, rule, allocationFacts));
        sourceKeys.addAll(share.weightSourceKeys());
        return new AllocationPart(share.quantity(), share.snapshot(), rule.id(), ruleVersion.versionNo(), sourceKeys);
    }

    private AllocationRule requireAllocationRule(String id) {
        AllocationRule rule = context.rules().allocationRules().get(id);
        if (rule == null) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "分摊规则不存在: " + id);
        }
        return rule;
    }

    private RuleVersion allocationVersion(AllocationRule rule, LocalDate workDate) {
        return rule.versionAt(workDate)
                .orElseThrow(() -> new DomainException(ExceptionType.IMPORT_VALIDATION,
                        "分摊规则 " + rule.id() + " 在 " + workDate + " 无生效版本"));
    }

    private AllocationEngine.Share requireShare(String payeeId, Map<String, AllocationEngine.Share> shares) {
        AllocationEngine.Share share = shares.get(payeeId);
        if (share == null) {
            throw new DomainException(ExceptionType.ALLOCATION_WEIGHT_MISSING, "分摊结果缺少成员份额: " + payeeId);
        }
        return share;
    }

    private SelectedPrice workPrice(WorkRecord record, PayItem item) {
        ProcessFilterKey filterKey = item != null
                ? new ProcessFilterKey(item.processFilter().process(), item.processFilter().unit())
                : new ProcessFilterKey(record.process(), record.unit());
        PriceRule rule = pricingEngine.selectRule(context.rules().priceRules(), filterKey.process(), filterKey.unit(),
                        record.shift())
                .orElseThrow(() -> new DomainException(ExceptionType.PRICE_NOT_FOUND,
                        "无匹配单价规则: " + filterKey.process() + "/" + filterKey.unit() + "/" + record.shift()));
        return new SelectedPrice(rule, pricingEngine.priceVersion(rule, record.workDate()));
    }

    private List<PayDetail> adjustments(PayeePricing pricing) {
        List<PayDetail> out = new ArrayList<>();
        for (WorkRecord record : context.facts().allWork()) {
            if (!record.organizationId().equals(pricing.organizationId()) || !isAdjustmentCandidate(pricing, record)) {
                continue;
            }
            PayItem matchedItem = matchingWorkItem(pricing.schemeVersion(), record);
            String sourceRef = record.isReversal()
                    ? IdempotencyKey.parse(record.reversalOf()).sourceDocNo()
                    : record.sourceDocNo();
            DetailOrigin origin = new DetailOrigin(DetailSourceType.ADJUSTMENT, record.correctionReason(), sourceRef);
            out.add(priceWorkRecord(pricing, matchedItem, record, origin));
        }
        return out;
    }

    private boolean isAdjustmentCandidate(PayeePricing pricing, WorkRecord record) {
        return record.isCorrection()
                && record.status() != FactStatus.REVERSED
                && record.workDate().isBefore(context.period().start())
                && record.belongsTo(pricing.payee(), context.rules().teams())
                && !adjustedInOtherPeriod(record)
                && targetPeriodConfirmed(pricing.payee(), record);
    }

    // 同周期旧版本的调整明细由新版本取代；只有已挂到其他周期才防重复
    private boolean adjustedInOtherPeriod(WorkRecord record) {
        return store.adjustedInOtherPeriod(record, context.period());
    }

    private boolean targetPeriodConfirmed(Payee payee, WorkRecord record) {
        Period targetPeriod = payee.settlementPeriod(record.workDate());
        return store.hasConfirmedSlip(payee.id(), targetPeriod);
    }

    private PayItem matchingWorkItem(SchemeVersion schemeVersion, WorkRecord record) {
        return schemeVersion.items().stream()
                .filter(i -> i.calcMethod() == CalcMethod.QUANTITY && i.quantitySource() == QuantitySource.WORK
                        && i.processFilter().matchesWork(record.process(), record.unit(), record.shift()))
                .findFirst().orElse(null);
    }

    private ExceptionRecord newException(ExceptionType type, String payeeId, String refKey, String message) {
        ExceptionRecord record = new ExceptionRecord(UUID.randomUUID().toString(), type, payeeId,
                context.period(), refKey, message, ExceptionStatus.OPEN, null,
                context.runtime().events().now());
        // 领域事件：异常记录已生成
        context.runtime().events().publish(new ExceptionRaised(context.runtime().events().now(),
                record.id(), record.type(), record.payeeId(), record.period(), record.refKey(), record.message()));
        return record;
    }

    private DetailDraft draft(PayeePricing pricing, String payItemId, DetailSourceType sourceType) {
        return new DetailDraft(pricing.payee().id(), pricing.organizationId(), payItemId, sourceType);
    }

    private record PayeePricing(Payee payee, String organizationId, String schemeId, SchemeVersion schemeVersion,
                                List<WorkRecord> myWork, List<AttendanceRecord> myAttendance,
                                Map<String, Long> daysByOrganization) {
    }

    private record OrganizationFailure(String organizationId, DomainException error) {
    }

    private record DetailOrigin(DetailSourceType sourceType, String reason, String sourceRef) {
    }

    private record SelectedPrice(PriceRule rule, PriceVersion version) {
    }

    private record AllocationPart(BigDecimal quantity, AllocationSnapshot snapshot, String allocationRuleId,
                                  String allocationVersion, List<String> sourceKeys) {
    }

    private record ProcessFilterKey(String process, String unit) {
    }

    private static final class DetailDraft {
        private final String payeeId;
        private final String organizationId;
        private final String payItemId;
        private final DetailSourceType sourceType;
        private List<String> sourceKeys = List.of();
        private AllocationSnapshot snapshot;
        private BigDecimal quantity;
        private BigDecimal unitPrice;
        private RuleVersionRefs ruleRefs;
        private BigDecimal amount;
        private LocalDate workDate;
        private String reason;
        private String sourceRef;

        private DetailDraft(String payeeId, String organizationId, String payItemId, DetailSourceType sourceType) {
            this.payeeId = payeeId;
            this.organizationId = organizationId;
            this.payItemId = payItemId;
            this.sourceType = sourceType;
        }

        private DetailDraft sources(List<String> keys) {
            this.sourceKeys = keys;
            return this;
        }

        private DetailDraft snapshot(AllocationSnapshot value) {
            this.snapshot = value;
            return this;
        }

        private DetailDraft quantity(BigDecimal value) {
            this.quantity = value;
            return this;
        }

        private DetailDraft unitPrice(BigDecimal value) {
            this.unitPrice = value;
            return this;
        }

        private DetailDraft refs(RuleVersionRefs value) {
            this.ruleRefs = value;
            return this;
        }

        private DetailDraft amount(BigDecimal value) {
            this.amount = value;
            return this;
        }

        private DetailDraft workDate(LocalDate value) {
            this.workDate = value;
            return this;
        }

        private DetailDraft origin(String reason, String sourceRef) {
            this.reason = reason;
            this.sourceRef = sourceRef;
            return this;
        }

        private PayDetail build(PayrollRun run) {
            return new PayDetail(UUID.randomUUID().toString(), run.id(), run.version(), payeeId, organizationId, payItemId, sourceType,
                    List.copyOf(sourceKeys), snapshot, quantity, unitPrice, null, ruleRefs,
                    amount.setScale(2, RoundingMode.HALF_UP), workDate, reason, sourceRef);
        }
    }
}
