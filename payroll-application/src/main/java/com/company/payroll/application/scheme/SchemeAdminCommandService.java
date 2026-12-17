package com.company.payroll.application.scheme;

import com.company.payroll.domain.allocation.AllocationMethod;
import com.company.payroll.domain.allocation.event.AllocationRuleSaved;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.allocation.AllocationRuleRepository;
import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.RuleVersion;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.price.event.PriceRuleCreated;
import com.company.payroll.domain.price.event.PriceVersionPublished;
import com.company.payroll.domain.scheme.event.SchemeApplicabilityUpdated;
import com.company.payroll.domain.scheme.event.SchemeCreated;
import com.company.payroll.domain.scheme.event.SchemeItemsSaved;
import com.company.payroll.domain.scheme.event.SchemeVersionCopied;
import com.company.payroll.domain.scheme.event.SchemeVersionPublished;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceRuleRepository;
import com.company.payroll.domain.price.PriceVersion;
import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.scheme.PaySchemeRepository;
import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.scheme.VersionStatus;
import com.company.payroll.application.event.DomainEvents;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.company.payroll.application.scheme.command.AddSchemeItemRequest;
import com.company.payroll.application.scheme.command.CopySchemeVersionRequest;
import com.company.payroll.application.scheme.command.CreateSchemeRequest;
import com.company.payroll.application.scheme.command.DeleteSchemeItemRequest;
import com.company.payroll.application.scheme.command.PublishSchemeVersionRequest;
import com.company.payroll.application.scheme.command.SavePaySchemeRequest;
import com.company.payroll.application.scheme.command.SaveSchemeItemsRequest;
import com.company.payroll.application.scheme.command.SchemeItemRequest;
import com.company.payroll.application.scheme.command.UpdateSchemeRequest;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleFormRequest;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleRequest;
import com.company.payroll.application.scheme.command.price.AddPriceVersionRequest;
import com.company.payroll.application.scheme.command.price.CreatePriceRuleRequest;
import com.company.payroll.application.scheme.command.price.SavePriceRuleRequest;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;

/**
 * 薪酬方案与规则管理命令服务：维护方案版本、薪资项、单价规则与分摊规则；领域事件「方案版本已发布」「单价新版本已发布」等触发点。
 */
@Service
public class SchemeAdminCommandService {

    private final PaySchemeRepository schemeRepo;
    private final PriceRuleRepository priceRuleRepo;
    private final AllocationRuleRepository allocationRuleRepo;
    private final DomainEvents events;

    public SchemeAdminCommandService(PaySchemeRepository schemeRepo, PriceRuleRepository priceRuleRepo,
                                     AllocationRuleRepository allocationRuleRepo, DomainEvents events) {
        this.schemeRepo = schemeRepo;
        this.priceRuleRepo = priceRuleRepo;
        this.allocationRuleRepo = allocationRuleRepo;
        this.events = events;
    }

    @Transactional
    /** 整表保存方案（含版本与薪资项），校验引用后发布薪资项已保存事件。 */
    public PaySchemeResponse saveScheme(SavePaySchemeRequest request) {
        return PaySchemeResponse.from(saveSchemeDomain(request.toDomain()));
    }

    @Transactional
    /** 发布方案指定版本并收口旧已发布版本，触发方案版本已发布事件。 */
    public PaySchemeResponse publishVersion(PublishSchemeVersionRequest request) {
        PayScheme scheme = requireScheme(request.schemeId());
        SchemeVersion target = scheme.requireVersion(request.versionNo());
        validateItems(target.items());
        PayScheme published = scheme.publish(request.versionNo());
        // 领域事件：方案版本已发布（同时使旧已发布版本失效）
        events.publish(new SchemeVersionPublished(events.now(), published.id(), request.versionNo(),
                target.effectiveFrom(), target.items().size()));
        return PaySchemeResponse.from(schemeRepo.save(published));
    }

    @Transactional
    /** 整表保存单价规则，校验计价键唯一后落库。 */
    public PriceRuleResponse savePriceRule(SavePriceRuleRequest request) {
        return PriceRuleResponse.from(savePriceRuleDomain(request.toDomain()));
    }

    @Transactional
    /** 追加单价新版本并触发单价新版本已发布事件。 */
    public PriceRuleResponse addPriceVersion(AddPriceVersionRequest request) {
        PriceRule rule = requirePriceRule(request.ruleId());
        String versionNo = "v" + (rule.versions().size() + 1);
        PriceVersion version = new PriceVersion(versionNo, new BigDecimal(request.unitPrice().trim()),
                SchemeAdminAssembler.parseDate(request.effectiveFrom()), null);
        List<PriceVersion> versions = new ArrayList<>(rule.versions());
        versions.add(version);
        PriceRule saved = priceRuleRepo.save(rule.withVersions(versions));
        // 领域事件：单价新版本已发布
        events.publish(new PriceVersionPublished(events.now(), saved.id(), versionNo,
                version.unitPrice(), version.effectiveFrom()));
        return PriceRuleResponse.from(saved);
    }

    @Transactional
    /** 保存分摊规则并触发分摊规则已保存事件。 */
    public AllocationRuleResponse saveAllocationRule(SaveAllocationRuleRequest request) {
        AllocationRule saved = allocationRuleRepo.save(request.toDomain());
        publishAllocationSaved(saved);
        return AllocationRuleResponse.from(saved);
    }

    @Transactional
    /** 新建方案与草稿版本 v1，触发薪酬方案已创建事件。 */
    public PaySchemeResponse createScheme(CreateSchemeRequest request) {
        String schemeId = request.id().trim();
        if (schemeRepo.findById(schemeId).isPresent()) {
            throw new IllegalArgumentException("薪酬方案ID已存在: " + schemeId);
        }
        PayScheme scheme = new PayScheme(schemeId, request.name().trim(),
                applicability(request.positions(), request.employmentTypes(), request.organizationIds()),
                List.of(new SchemeVersion("v1",
                        SchemeAdminAssembler.parseDateDefault(request.effectiveFrom(), events.now()),
                        null, VersionStatus.DRAFT, List.of())));
        PayScheme saved = saveSchemeDomain(scheme);
        // 领域事件：薪酬方案已创建
        events.publish(new SchemeCreated(events.now(), saved.id(), saved.name(), "v1"));
        return PaySchemeResponse.from(saved);
    }

    @Transactional
    /** 更新方案名称与适用范围，触发适用范围已更新事件。 */
    public PaySchemeResponse updateScheme(UpdateSchemeRequest request) {
        PayScheme scheme = requireScheme(request.schemeId());
        PayScheme updated = new PayScheme(scheme.id(), request.name().trim(),
                applicability(request.positions(), request.employmentTypes(), request.organizationIds()),
                scheme.versions());
        PayScheme saved = saveSchemeDomain(updated);
        // 领域事件：薪酬方案适用范围已更新
        events.publish(new SchemeApplicabilityUpdated(events.now(), saved.id(), saved.name()));
        return PaySchemeResponse.from(saved);
    }

    @Transactional
    /** 整表保存草稿版本薪资项，校验定义与引用后触发薪资项已保存事件。 */
    public PaySchemeResponse saveItems(SaveSchemeItemsRequest request) {
        PayScheme scheme = requireScheme(request.schemeId());
        SchemeVersion version = requireDraft(scheme, request.versionNo(), "编辑薪资项");
        if (request.items() == null) {
            throw new IllegalArgumentException("缺少薪资项表单数据");
        }
        List<PayItem> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (SchemeItemRequest row : request.items()) {
            PayItem item = SchemeAdminAssembler.buildItem(row);
            if (!seen.add(item.id())) {
                throw new IllegalArgumentException("薪资项ID重复: " + item.id());
            }
            items.add(item);
        }
        return PaySchemeResponse.from(saveItemsDomain(scheme, version, items));
    }

    @Transactional
    /** 向草稿版本新增单个薪资项并触发薪资项已保存事件。 */
    public PaySchemeResponse addItem(AddSchemeItemRequest request) {
        PayScheme scheme = requireScheme(request.schemeId());
        SchemeVersion version = requireDraft(scheme, request.versionNo(), "新增薪资项");
        PayItem item = SchemeAdminAssembler.buildItem(request.item());
        if (version.items().stream().anyMatch(i -> i.id().equals(item.id()))) {
            throw new IllegalArgumentException("薪资项ID重复: " + item.id());
        }
        List<PayItem> items = new ArrayList<>(version.items());
        items.add(item);
        return PaySchemeResponse.from(saveItemsDomain(scheme, version, items));
    }

    @Transactional
    /** 从草稿版本删除指定薪资项并触发薪资项已保存事件。 */
    public PaySchemeResponse deleteItem(DeleteSchemeItemRequest request) {
        PayScheme scheme = requireScheme(request.schemeId());
        SchemeVersion version = requireDraft(scheme, request.versionNo(), "删除薪资项");
        List<PayItem> items = version.items().stream().filter(i -> !i.id().equals(request.itemId())).toList();
        if (items.size() == version.items().size()) {
            throw new IllegalArgumentException("薪资项不存在: " + request.itemId());
        }
        return PaySchemeResponse.from(saveItemsDomain(scheme, version, items));
    }

    @Transactional
    /** 复制源版本为新草稿版本并触发方案版本已复制事件。 */
    public PaySchemeResponse copyVersion(CopySchemeVersionRequest request) {
        PayScheme scheme = requireScheme(request.schemeId());
        SchemeVersion source = requireVersion(scheme, request.versionNo());
        String nextVersion = "v" + (scheme.versions().size() + 1);
        List<SchemeVersion> versions = new ArrayList<>(scheme.versions());
        versions.add(new SchemeVersion(nextVersion,
                SchemeAdminAssembler.parseDateDefault(request.effectiveFrom(), events.now()),
                null, VersionStatus.DRAFT, source.items()));
        PayScheme saved = saveSchemeDomain(scheme.withVersions(versions));
        // 领域事件：方案版本已复制
        events.publish(new SchemeVersionCopied(events.now(), saved.id(), source.versionNo(), nextVersion));
        return PaySchemeResponse.from(saved);
    }

    @Transactional
    /** 新建单价规则及版本 v1，触发单价规则已创建事件。 */
    public PriceRuleResponse createPriceRule(CreatePriceRuleRequest request) {
        String ruleId = request.id().trim();
        if (priceRuleRepo.findById(ruleId).isPresent()) {
            throw new IllegalArgumentException("单价规则ID已存在: " + ruleId);
        }
        PriceVersion version = new PriceVersion("v1", new BigDecimal(request.unitPrice().trim()),
                SchemeAdminAssembler.parseDateDefault(request.effectiveFrom(), events.now()), null);
        PriceRule rule = new PriceRule(ruleId, request.process().trim(), request.unit().trim(),
                Shift.valueOf(request.shift().trim()), null, List.of(version));
        PriceRule saved = savePriceRuleDomain(rule);
        // 领域事件：单价规则已创建
        events.publish(new PriceRuleCreated(events.now(), saved.id(), saved.process(), saved.unit(),
                saved.shift(), version.unitPrice()));
        return PriceRuleResponse.from(saved);
    }

    @Transactional
    /** 按表单保存分摊规则（修改保留既有版本区间），触发分摊规则已保存事件。 */
    public AllocationRuleResponse saveAllocationRuleFromForm(SaveAllocationRuleFormRequest request) {
        String ruleId = request.id().trim();
        AllocationMethod method = AllocationMethod.valueOf(request.method().trim());
        Map<String, BigDecimal> ratios = SchemeAdminAssembler.parseRatios(request.roleRatios());
        WeightSource weightSource = SchemeAdminAssembler.parseWeightSource(request.weightSourceType(),
                request.weightProcess(), request.weightUnit());
        AllocationRule existing = allocationRuleRepo.findById(ruleId).orElse(null);
        // 修改时保留既有版本区间，避免覆盖历史；新建才生成 v1
        List<RuleVersion> versions = existing != null ? existing.versions()
                : List.of(new RuleVersion("v1",
                SchemeAdminAssembler.parseDateDefault(request.effectiveFrom(), events.now()), null));
        AllocationRule rule = new AllocationRule(ruleId, method, ratios, weightSource, versions);
        AllocationRule saved = allocationRuleRepo.save(rule);
        // 领域事件：分摊规则已保存
        publishAllocationSaved(saved);
        return AllocationRuleResponse.from(saved);
    }

    private PayScheme saveSchemeDomain(PayScheme scheme) {
        scheme.versions().forEach(v -> validateItems(v.items()));
        return schemeRepo.save(scheme);
    }

    private PriceRule savePriceRuleDomain(PriceRule rule) {
        boolean duplicateKey = priceRuleRepo.findAll().stream()
                .anyMatch(r -> !r.id().equals(rule.id()) && r.sameKeyAs(rule));
        if (duplicateKey) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "单价规则键重复（工序×单位×班次）: " + rule.process() + "/" + rule.unit() + "/" + rule.shift());
        }
        return priceRuleRepo.save(rule);
    }

    private PayScheme requireScheme(String id) {
        return schemeRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("薪酬方案不存在: " + id));
    }

    private PriceRule requirePriceRule(String id) {
        return priceRuleRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("单价规则不存在: " + id));
    }

    private SchemeVersion requireVersion(PayScheme scheme, String versionNo) {
        return scheme.versions().stream().filter(v -> v.versionNo().equals(versionNo)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("方案版本不存在: " + scheme.id() + "/" + versionNo));
    }

    private SchemeVersion requireDraft(PayScheme scheme, String versionNo, String action) {
        SchemeVersion version = requireVersion(scheme, versionNo);
        if (version.status() != VersionStatus.DRAFT) {
            throw new IllegalArgumentException("仅草稿版本可" + action + "，已发布版本请先「复制为新版本」");
        }
        return version;
    }

    private PayScheme saveItemsDomain(PayScheme scheme, SchemeVersion version, List<PayItem> items) {
        List<SchemeVersion> versions = scheme.versions().stream()
                .map(v -> v.versionNo().equals(version.versionNo())
                        ? new SchemeVersion(v.versionNo(), v.effectiveFrom(), v.effectiveTo(), v.status(),
                        List.copyOf(items))
                        : v)
                .toList();
        PayScheme saved = saveSchemeDomain(scheme.withVersions(versions));
        // 领域事件：薪资项已保存（整表保存与增删共用）
        events.publish(new SchemeItemsSaved(events.now(), saved.id(), version.versionNo(), items.size()));
        return saved;
    }

    private void publishAllocationSaved(AllocationRule saved) {
        events.publish(new AllocationRuleSaved(events.now(), saved.id(), saved.method()));
    }

    private Applicability applicability(List<String> positions, List<String> employmentTypes, List<String> organizationIds) {
        return new Applicability(positions == null ? List.of() : positions,
                employmentTypes == null ? List.of() : employmentTypes,
                organizationIds == null ? List.of() : organizationIds);
    }

    private void validateItems(List<PayItem> items) {
        for (PayItem item : items) {
            item.validateDefinition();
            if (item.calcMethod() == CalcMethod.QUANTITY) {
                validateQuantityReferences(item);
            }
        }
    }

    private void validateQuantityReferences(PayItem item) {
        PriceRule refRule = item.priceRuleRef() == null
                ? null : priceRuleRepo.findById(item.priceRuleRef()).orElse(null);
        if (refRule == null) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "数量计价薪资项缺少有效单价规则引用: " + item.id());
        }
        if (!item.processFilter().consistentWith(refRule)) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "单价规则引用与计价键不一致: " + item.id() + " 引用 " + refRule.id());
        }
        if (item.allocationRuleRef() != null && allocationRuleRepo.findById(item.allocationRuleRef()).isEmpty()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "分摊规则引用不存在: " + item.allocationRuleRef());
        }
    }
}
