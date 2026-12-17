package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.scheme.command.price.AddPriceVersionRequest;
import com.company.payroll.application.scheme.command.AddSchemeItemRequest;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.scheme.command.CopySchemeVersionRequest;
import com.company.payroll.application.scheme.command.price.CreatePriceRuleRequest;
import com.company.payroll.application.scheme.command.CreateSchemeRequest;
import com.company.payroll.application.scheme.command.DeleteSchemeItemRequest;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.query.price.PriceVersionResponse;
import com.company.payroll.application.scheme.command.PublishSchemeVersionRequest;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleFormRequest;
import com.company.payroll.application.scheme.command.SaveSchemeItemsRequest;
import com.company.payroll.application.scheme.SchemeAdminCommandService;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import com.company.payroll.application.scheme.command.SchemeItemRequest;
import com.company.payroll.application.scheme.command.UpdateSchemeRequest;
import com.company.payroll.domain.payee.EmploymentType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.company.payroll.adapter.driving.web.form.AllocationRuleForm;
import com.company.payroll.adapter.driving.web.form.PriceRuleForm;
import com.company.payroll.adapter.driving.web.form.SchemeCreateForm;
import com.company.payroll.adapter.driving.web.form.SchemeUpdateForm;
import com.company.payroll.adapter.driving.web.support.WebLabels;

@Controller
@RequestMapping("/rules")
public class RulesController {

    private final SchemeAdminQueryService queries;
    private final SchemeAdminCommandService commands;
    private final WebLabels labels;

    public RulesController(SchemeAdminQueryService queries, SchemeAdminCommandService commands, WebLabels labels) {
        this.queries = queries;
        this.commands = commands;
        this.labels = labels;
    }

    @GetMapping
    public String rules(Model model) {
        List<PaySchemeResponse> schemes = queries.schemes();
        List<AllocationRuleResponse> allocationRules = queries.allocationRules();
        model.addAttribute("schemes", schemes);
        model.addAttribute("applicabilityTexts", applicabilityTexts(schemes));
        model.addAttribute("priceRules", queries.priceRules());
        model.addAttribute("allocationRules", allocationRules);
        model.addAttribute("ratioTexts", ratioTexts(allocationRules));
        return "rules";
    }

    private Map<String, String> applicabilityTexts(List<PaySchemeResponse> schemes) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (PaySchemeResponse scheme : schemes) {
            texts.put(scheme.id(), applicabilityText(scheme));
        }
        return texts;
    }

    private Map<String, String> ratioTexts(List<AllocationRuleResponse> rules) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (AllocationRuleResponse rule : rules) {
            StringBuilder text = new StringBuilder();
            rule.roleRatios().forEach((role, ratio) -> {
                if (text.length() > 0) {
                    text.append(";");
                }
                text.append(role).append(":").append(ratio.toPlainString());
            });
            texts.put(rule.id(), text.toString());
        }
        return texts;
    }

    @GetMapping("/schemes/{id}")
    public String scheme(@PathVariable String id, Model model) {
        PaySchemeResponse scheme = requireScheme(id);
        model.addAttribute("scheme", scheme);
        model.addAttribute("employmentTypesText", String.join(",", scheme.applicability().employmentTypes().stream()
                .map(v -> labels.employmentType(EmploymentType.valueOf(v))).toList()));
        model.addAttribute("priceRules", queries.priceRules());
        model.addAttribute("allocationRules", queries.allocationRules());
        return "scheme-detail";
    }

    @PostMapping("/schemes")
    public String createScheme(@ModelAttribute SchemeCreateForm form, RedirectAttributes ra) {
        CreateSchemeRequest request = CreateSchemeRequest.of(form.id(), form.name(), split(form.positions()),
                split(form.employmentTypes()).stream().map(this::employmentTypeCode).toList(),
                split(form.organizationIds()), form.effectiveFrom());
        commands.createScheme(request);
        ra.addFlashAttribute("success", "已新建薪酬方案 " + form.id().trim() + "（v1 草稿），请配置薪资项后发布");
        return "redirect:/rules/schemes/" + form.id().trim();
    }

    @PostMapping("/schemes/{id}")
    public String updateScheme(@PathVariable String id, @ModelAttribute SchemeUpdateForm form,
                               RedirectAttributes ra) {
        commands.updateScheme(UpdateSchemeRequest.of(id, form.name(), split(form.positions()),
                split(form.employmentTypes()).stream().map(this::employmentTypeCode).toList(),
                split(form.organizationIds())));
        ra.addFlashAttribute("success", "已更新方案基础信息 " + id);
        return "redirect:/rules/schemes/" + id;
    }

    @PostMapping("/schemes/{id}/versions/{versionNo}/items")
    public String saveItems(@PathVariable String id, @PathVariable String versionNo,
                            @RequestParam MultiValueMap<String, String> form,
                            RedirectAttributes ra) {
        List<String> itemIds = form.get("itemId");
        if (itemIds == null) {
            throw new IllegalArgumentException("缺少薪资项表单数据");
        }
        List<SchemeItemRequest> items = new java.util.ArrayList<>();
        for (int row = 0; row < itemIds.size(); row++) {
            items.add(itemRequest(form, row));
        }
        commands.saveItems(SaveSchemeItemsRequest.of(id, versionNo, items));
        ra.addFlashAttribute("success", "已保存薪资项（" + items.size() + " 项）");
        return "redirect:/rules/schemes/" + id;
    }

    @PostMapping("/schemes/{id}/versions/{versionNo}/items/add")
    public String addItem(@PathVariable String id, @PathVariable String versionNo,
                          @RequestParam MultiValueMap<String, String> form,
                          RedirectAttributes ra) {
        SchemeItemRequest item = itemRequest(form, 0);
        commands.addItem(AddSchemeItemRequest.of(id, versionNo, item));
        ra.addFlashAttribute("success", "已新增薪资项 " + (item.id() == null ? "" : item.id().trim()));
        return "redirect:/rules/schemes/" + id;
    }

    @PostMapping("/schemes/{id}/versions/{versionNo}/items/{itemId}/delete")
    public String deleteItem(@PathVariable String id, @PathVariable String versionNo,
                             @PathVariable String itemId, RedirectAttributes ra) {
        commands.deleteItem(DeleteSchemeItemRequest.of(id, versionNo, itemId));
        ra.addFlashAttribute("success", "已删除薪资项 " + itemId);
        return "redirect:/rules/schemes/" + id;
    }

    @PostMapping("/schemes/{id}/versions/{versionNo}/copy")
    public String copyVersion(@PathVariable String id, @PathVariable String versionNo,
                              @RequestParam(required = false) String effectiveFrom,
                              RedirectAttributes ra) {
        PaySchemeResponse copied = commands.copyVersion(CopySchemeVersionRequest.of(id, versionNo, effectiveFrom));
        String nextVersion = copied.versions().get(copied.versions().size() - 1).versionNo();
        ra.addFlashAttribute("success", "已复制 " + versionNo + " 为草稿 " + nextVersion + "，可调整后发布");
        return "redirect:/rules/schemes/" + id;
    }

    @PostMapping("/schemes/{id}/versions/{versionNo}/publish")
    public String publishVersion(@PathVariable String id, @PathVariable String versionNo, RedirectAttributes ra) {
        commands.publishVersion(PublishSchemeVersionRequest.of(id, versionNo));
        ra.addFlashAttribute("success", "已发布方案版本 " + id + " " + versionNo);
        return "redirect:/rules/schemes/" + id;
    }

    @PostMapping("/price-rules")
    public String createPriceRule(@ModelAttribute PriceRuleForm form, RedirectAttributes ra) {
        PriceRuleResponse created = commands.createPriceRule(CreatePriceRuleRequest.of(form.id(), form.process(),
                form.unit(), form.shift(), form.unitPrice(), form.effectiveFrom()));
        ra.addFlashAttribute("success", "已新建单价规则 " + created.id() + "（v1 单价 "
                + created.versions().get(0).unitPrice() + "）");
        return "redirect:/rules";
    }

    @PostMapping("/price-versions")
    public String addPriceVersion(@RequestParam String ruleId,
                                  @RequestParam String unitPrice,
                                  @RequestParam String effectiveFrom,
                                  RedirectAttributes ra) {
        PriceRuleResponse updated = commands.addPriceVersion(AddPriceVersionRequest.of(ruleId, unitPrice,
                effectiveFrom));
        PriceVersionResponse version = updated.versions().get(updated.versions().size() - 1);
        ra.addFlashAttribute("success", "已发布单价新版本 " + updated.id() + " " + version.versionNo()
                + "：单价 " + version.unitPrice() + "，生效 " + version.effectiveFrom());
        return "redirect:/rules";
    }

    @PostMapping("/allocation-rules")
    public String saveAllocationRule(@ModelAttribute AllocationRuleForm form, RedirectAttributes ra) {
        String ruleId = form.id().trim();
        boolean existed = queries.allocationRules().stream().anyMatch(r -> r.id().equals(ruleId));
        commands.saveAllocationRuleFromForm(SaveAllocationRuleFormRequest.of(form.id(), form.method(),
                form.roleRatios(), form.weightSourceType(), form.weightProcess(), form.weightUnit(),
                form.effectiveFrom()));
        ra.addFlashAttribute("success", (existed ? "已修改分摊规则 " : "已新建分摊规则 ") + ruleId);
        return "redirect:/rules";
    }

    private String applicabilityText(PaySchemeResponse scheme) {
        var a = scheme.applicability();
        String types = a.employmentTypes().isEmpty() ? "全部"
                : String.join(",", a.employmentTypes().stream().map(labels::employmentType).toList());
        return dim(a.positions()) + " / " + types + " / " + dim(a.organizationIds());
    }

    private String dim(List<String> values) {
        return values.isEmpty() ? "全部" : String.join(",", values);
    }

    private PaySchemeResponse requireScheme(String id) {
        return queries.scheme(id)
                .orElseThrow(() -> new IllegalArgumentException("薪酬方案不存在: " + id));
    }

    private SchemeItemRequest itemRequest(MultiValueMap<String, String> form, int row) {
        return SchemeItemRequest.of(
                value(form, "itemId", row),
                value(form, "name", row),
                value(form, "order", row),
                value(form, "calcMethod", row),
                value(form, "category", row),
                value(form, "quantitySource", row),
                value(form, "process", row),
                value(form, "unit", row),
                value(form, "shift", row),
                value(form, "priceRuleRef", row),
                value(form, "allocationRuleRef", row),
                value(form, "fixedAmount", row),
                value(form, "externalKey", row),
                value(form, "attributionMode", row),
                value(form, "attributionOrganizationId", row));
    }

    private String value(MultiValueMap<String, String> form, String key, int row) {
        List<String> values = form.get(key);
        return values == null || row >= values.size() ? null : values.get(row);
    }

    private List<String> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(text.split("[,，;；]"))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private String employmentTypeCode(String value) {
        for (EmploymentType type : EmploymentType.values()) {
            if (type.name().equals(value) || labels.employmentType(type).equals(value)) {
                return type.name();
            }
        }
        throw new IllegalArgumentException("不支持的用工形式: " + value + "（可选：正式工/临时工/日结临时工）");
    }
}
