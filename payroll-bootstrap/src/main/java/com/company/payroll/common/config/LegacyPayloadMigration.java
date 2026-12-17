package com.company.payroll.common.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 旧版演示数据库载荷升级：将 siteId/siteIds 字段迁移为 organizationId/organizationIds，
 * 为缺失组织的事实/明细补齐组织，为旧工资单补齐组织小计，并给固定额/外部项补归属方式。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LegacyPayloadMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacyPayloadMigration.class);
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper = new ObjectMapper()
            .setNodeFactory(JsonNodeFactory.withExactBigDecimals(true))
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    public LegacyPayloadMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        Map<String, String> payeeOrgs = new HashMap<>();
        Map<String, String> teamOrgs = new HashMap<>();
        int changed = migrateOrganization("payee", payeeOrgs) + migrateOrganization("team", teamOrgs)
                + migrateRunScopes() + migrateSchemes() + migrateWorkRecords(payeeOrgs, teamOrgs)
                + addOrgFromPayee("attendance_record", "idempotency_key", payeeOrgs)
                + addOrgFromPayee("pay_detail", "id", payeeOrgs) + migratePayslips(payeeOrgs);
        if (changed > 0) {
            log.info("旧版载荷已升级到多组织模型：{} 条记录", changed);
        }
    }

    private int migrateOrganization(String table, Map<String, String> organizations) {
        int changed = 0;
        for (Object[] row : rows(table, "id")) {
            ObjectNode node = parse((String) row[1]);
            String org = text(node, "organizationId");
            if (org == null) {
                org = text(node, "siteId");
                if (org != null) {
                    node.remove("siteId");
                    node.put("organizationId", org);
                    update(table, "id", (String) row[0], node);
                    changed++;
                }
            }
            if (org != null) {
                organizations.put((String) row[0], org);
            }
        }
        return changed;
    }

    private int migrateRunScopes() {
        int changed = 0;
        for (Object[] row : rows("payroll_run", "id")) {
            ObjectNode node = parse((String) row[1]);
            if (node.get("scope") instanceof ObjectNode scope && renameArray(scope, "siteIds", "organizationIds")) {
                update("payroll_run", "id", (String) row[0], node);
                changed++;
            }
        }
        return changed;
    }

    private int migrateSchemes() {
        int changed = 0;
        for (Object[] row : rows("pay_scheme", "id")) {
            ObjectNode node = parse((String) row[1]);
            boolean dirty = migrateSchemeNode(node);
            if (dirty) {
                update("pay_scheme", "id", (String) row[0], node);
                changed++;
            }
        }
        return changed;
    }

    private boolean migrateSchemeNode(ObjectNode scheme) {
        boolean dirty = false;
        if (scheme.get("applicability") instanceof ObjectNode applicability) {
            dirty |= renameArray(applicability, "siteIds", "organizationIds");
        }
        for (JsonNode version : scheme.path("versions")) {
            for (JsonNode item : version.path("items")) {
                if (item instanceof ObjectNode itemNode && needsAttribution(itemNode)) {
                    itemNode.put("attributionMode", "PRIMARY_ORGANIZATION");
                    dirty = true;
                }
            }
        }
        return dirty;
    }

    private boolean needsAttribution(ObjectNode item) {
        if (item.hasNonNull("attributionMode")) {
            return false;
        }
        String method = text(item, "calcMethod");
        return "FIXED".equals(method) || "EXTERNAL".equals(method);
    }

    private int migrateWorkRecords(Map<String, String> payees, Map<String, String> teams) {
        int changed = 0;
        for (Object[] row : rows("work_record", "idempotency_key")) {
            ObjectNode node = parse((String) row[1]);
            if (text(node, "organizationId") != null) {
                continue;
            }
            String org = resolveWorkOrg(node.path("ownership"), payees, teams);
            if (org != null) {
                node.put("organizationId", org);
                update("work_record", "idempotency_key", (String) row[0], node);
                changed++;
            }
        }
        return changed;
    }

    private String resolveWorkOrg(JsonNode ownership, Map<String, String> payees, Map<String, String> teams) {
        String type = text(ownership, "type");
        if ("PERSONAL".equals(type)) {
            return payees.get(text(ownership, "payeeId"));
        }
        if ("TEAM".equals(type)) {
            return teams.get(text(ownership, "teamId"));
        }
        if (!"TEMP_GROUP".equals(type)) {
            return null;
        }
        for (JsonNode member : ownership.path("members")) {
            String org = payees.get(text(member, "payeeId"));
            if (org != null) {
                return org;
            }
        }
        return null;
    }

    private int addOrgFromPayee(String table, String keyColumn, Map<String, String> payees) {
        int changed = 0;
        for (Object[] row : rows(table, keyColumn)) {
            ObjectNode node = parse((String) row[1]);
            if (text(node, "organizationId") != null) {
                continue;
            }
            String org = payees.get(text(node, "payeeId"));
            if (org != null) {
                node.put("organizationId", org);
                update(table, keyColumn, (String) row[0], node);
                changed++;
            }
        }
        return changed;
    }

    private int migratePayslips(Map<String, String> payees) {
        int changed = 0;
        for (Object[] row : rows("payslip", "id")) {
            ObjectNode node = parse((String) row[1]);
            if (node.hasNonNull("organizationSubtotals")) {
                continue;
            }
            String org = payees.get(text(node, "payeeId"));
            if (org != null) {
                node.set("organizationSubtotals", subtotals(node, org));
                update("payslip", "id", (String) row[0], node);
                changed++;
            }
        }
        return changed;
    }

    private ArrayNode subtotals(ObjectNode payslip, String organizationId) {
        ObjectNode subtotal = mapper.createObjectNode();
        subtotal.put("organizationId", organizationId);
        subtotal.set("items", payslip.get("items"));
        subtotal.set("gross", payslip.get("gross"));
        subtotal.set("deductions", payslip.get("deductions"));
        subtotal.set("net", payslip.get("net"));
        ArrayNode result = mapper.createArrayNode();
        result.add(subtotal);
        return result;
    }

    private List<Object[]> rows(String table, String keyColumn) {
        return jdbc.query("select " + keyColumn + ", payload from " + table,
                (rs, rowNum) -> new Object[]{rs.getString(1), rs.getString(2)});
    }

    private void update(String table, String keyColumn, String key, JsonNode node) {
        jdbc.update("update " + table + " set payload = ? where " + keyColumn + " = ?", write(node), key);
    }

    private boolean renameArray(ObjectNode node, String oldName, String newName) {
        JsonNode old = node.get(oldName);
        if (old == null || old.isNull()) {
            return false;
        }
        if (!node.hasNonNull(newName)) {
            node.set(newName, old);
        }
        node.remove(oldName);
        return true;
    }

    private ObjectNode parse(String json) {
        try {
            return (ObjectNode) mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("无法解析旧版载荷", e);
        }
    }

    private String write(JsonNode node) {
        try {
            return mapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("无法写入升级载荷", e);
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}
