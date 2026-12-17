package com.company.payroll.application.scheme;

import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.item.ProcessFilter;
import com.company.payroll.domain.scheme.item.QuantitySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import com.company.payroll.application.scheme.command.SchemeItemRequest;

/**
 * 薪酬配置表单装配器：把请求字段与表单文本解析为领域值对象、薪资项与规则版本。
 */
public final class SchemeAdminAssembler {

    private SchemeAdminAssembler() {
    }

    static PayItem buildItem(SchemeItemRequest req) {
        requireItemFields(req);
        CalcMethod method = CalcMethod.valueOf(req.calcMethod().trim());
        return new PayItem(req.id().trim(), req.name().trim(),
                ItemCategory.valueOf(defaultIfBlank(req.category(), "EARNING")),
                method,
                QuantitySource.valueOf(defaultIfBlank(req.quantitySource(), "NONE")),
                buildFilter(req),
                blankToNull(req.priceRuleRef()),
                blankToNull(req.allocationRuleRef()),
                decimalOrNull(req.fixedAmount()),
                null,
                blankToNull(req.externalKey()),
                attributionMode(req, method),
                blankToNull(req.attributionOrganizationId()),
                Integer.parseInt(req.order().trim()));
    }

    private static AttributionMode attributionMode(SchemeItemRequest req, CalcMethod method) {
        if (blank(req.attributionMode())) {
            return method == CalcMethod.FIXED || method == CalcMethod.EXTERNAL
                    ? AttributionMode.PRIMARY_ORGANIZATION : null;
        }
        return AttributionMode.valueOf(req.attributionMode().trim());
    }

    private static void requireItemFields(SchemeItemRequest req) {
        if (blank(req.id()) || blank(req.name())) {
            throw new IllegalArgumentException("薪资项ID与名称必填");
        }
        if (blank(req.order())) {
            throw new IllegalArgumentException("薪资项顺序必填: " + req.id());
        }
        if (blank(req.calcMethod())) {
            throw new IllegalArgumentException("薪资项计价方式必填: " + req.id());
        }
    }

    private static ProcessFilter buildFilter(SchemeItemRequest req) {
        if (blank(req.process()) || blank(req.unit())) {
            return null;
        }
        return new ProcessFilter(req.process().trim(), req.unit().trim(),
                Shift.valueOf(defaultIfBlank(req.shift(), "ANY")));
    }

    static Map<String, BigDecimal> parseRatios(String text) {
        Map<String, BigDecimal> ratios = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return ratios;
        }
        for (String part : text.split(";")) {
            if (part.isBlank()) {
                continue;
            }
            String[] pair = part.trim().split(":");
            if (pair.length != 2 || pair[0].isBlank() || pair[1].isBlank()) {
                throw new IllegalArgumentException("角色比例格式应为 角色:比例，分号分隔: " + part);
            }
            ratios.put(pair[0].trim(), new BigDecimal(pair[1].trim()));
        }
        return ratios;
    }

    static WeightSource parseWeightSource(String sourceType, String process, String unit) {
        if (process == null || process.isBlank()) {
            return null;
        }
        QuantitySource type = sourceType == null || sourceType.isBlank()
                ? QuantitySource.ATTENDANCE : QuantitySource.valueOf(sourceType.trim());
        return new WeightSource(type, process.trim(), unit == null ? null : unit.trim());
    }

    static LocalDate parseDateDefault(String text, Instant now) {
        return blank(text) ? now.atZone(ZoneId.systemDefault()).toLocalDate() : LocalDate.parse(text.trim());
    }

    static LocalDate parseDate(String text) {
        return LocalDate.parse(text.trim());
    }

    static String blankToNull(String text) {
        return blank(text) ? null : text.trim();
    }

    static String defaultIfBlank(String text, String fallback) {
        return blank(text) ? fallback : text.trim();
    }

    static boolean blank(String text) {
        return text == null || text.isBlank();
    }

    private static BigDecimal decimalOrNull(String text) {
        return blank(text) ? null : new BigDecimal(text.trim());
    }
}
