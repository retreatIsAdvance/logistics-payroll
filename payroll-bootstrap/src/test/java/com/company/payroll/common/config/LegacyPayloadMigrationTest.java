package com.company.payroll.common.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:legacymigration;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false"
})
class LegacyPayloadMigrationTest {

    @Autowired
    LegacyPayloadMigration migration;
    @Autowired
    JdbcTemplate jdbc;

    private final ObjectMapper mapper = new ObjectMapper()
            .setNodeFactory(JsonNodeFactory.withExactBigDecimals(true))
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @BeforeEach
    void clear() {
        for (String table : new String[]{"payee", "team", "pay_scheme", "payroll_run", "work_record",
                "attendance_record", "pay_detail", "payslip"}) {
            jdbc.update("delete from " + table);
        }
    }

    @Test
    void migrates_legacy_site_payloads_to_multi_organization_model() throws Exception {
        seedLegacyRows();

        migration.run();

        JsonNode payee = payload("payee", "id", "P1");
        assertThat(payee.path("organizationId").asText()).isEqualTo("S1");
        assertThat(payee.has("siteId")).isFalse();
        assertThat(payload("team", "id", "T1").path("organizationId").asText()).isEqualTo("S2");
        assertThat(payload("payroll_run", "id", "R1").path("scope").path("organizationIds").get(0).asText())
                .isEqualTo("S1");
        JsonNode scheme = payload("pay_scheme", "id", "SCH1");
        assertThat(scheme.path("applicability").path("organizationIds").get(0).asText()).isEqualTo("S1");
        assertThat(scheme.has("applicability") && scheme.path("applicability").has("siteIds")).isFalse();
        JsonNode items = scheme.path("versions").get(0).path("items");
        assertThat(items.get(0).path("attributionMode").asText()).isEqualTo("PRIMARY_ORGANIZATION");
        assertThat(items.get(1).path("attributionMode").asText()).isEqualTo("PRIMARY_ORGANIZATION");
        assertThat(items.get(2).has("attributionMode")).isFalse();
        assertThat(payload("work_record", "idempotency_key", "W1").path("organizationId").asText()).isEqualTo("S1");
        assertThat(payload("work_record", "idempotency_key", "W2").path("organizationId").asText()).isEqualTo("S2");
        assertThat(payload("work_record", "idempotency_key", "W3").path("organizationId").asText()).isEqualTo("S1");
        assertThat(payload("attendance_record", "idempotency_key", "A1").path("organizationId").asText())
                .isEqualTo("S1");
        assertThat(payload("pay_detail", "id", "D1").path("organizationId").asText()).isEqualTo("S1");
        JsonNode subtotal = payload("payslip", "id", "PS1").path("organizationSubtotals").get(0);
        assertThat(subtotal.path("organizationId").asText()).isEqualTo("S1");
        assertThat(subtotal.path("net").asText()).isEqualTo("3104.00");
        assertThat(subtotal.path("items").size()).isEqualTo(1);
    }

    @Test
    void migration_is_idempotent_and_leaves_upgraded_payloads_untouched() {
        seedLegacyRows();
        migration.run();
        String payee = raw("payee", "id", "P1");
        String payslip = raw("payslip", "id", "PS1");

        migration.run();

        assertThat(raw("payee", "id", "P1")).isEqualTo(payee);
        assertThat(raw("payslip", "id", "PS1")).isEqualTo(payslip);
    }

    private void seedLegacyRows() {
        insert("payee", "id", "P1", "{\"id\":\"P1\",\"name\":\"甲\",\"siteId\":\"S1\"}");
        insert("team", "id", "T1", "{\"id\":\"T1\",\"siteId\":\"S2\",\"name\":\"班\"}");
        insert("payroll_run", "id", "R1", "{\"id\":\"R1\",\"scope\":{\"siteIds\":[\"S1\"],\"schemeIds\":[]}}");
        insert("pay_scheme", "id", "SCH1", "{\"id\":\"SCH1\",\"applicability\":{\"positions\":[],"
                + "\"employmentTypes\":[],\"siteIds\":[\"S1\"]},\"versions\":[{\"items\":["
                + "{\"id\":\"BASE\",\"calcMethod\":\"FIXED\"},{\"id\":\"TAX\",\"calcMethod\":\"EXTERNAL\"},"
                + "{\"id\":\"SORT\",\"calcMethod\":\"QUANTITY\"}]}]}");
        insert("work_record", "idempotency_key", "W1", "{\"organizationId\":null,"
                + "\"ownership\":{\"type\":\"PERSONAL\",\"payeeId\":\"P1\",\"members\":[]}}");
        insert("work_record", "idempotency_key", "W2", "{\"organizationId\":null,"
                + "\"ownership\":{\"type\":\"TEAM\",\"teamId\":\"T1\",\"members\":[]}}");
        insert("work_record", "idempotency_key", "W3", "{\"organizationId\":null,"
                + "\"ownership\":{\"type\":\"TEMP_GROUP\",\"members\":[{\"payeeId\":\"P1\"}]}}");
        insert("attendance_record", "idempotency_key", "A1", "{\"organizationId\":null,\"payeeId\":\"P1\"}");
        insert("pay_detail", "id", "D1", "{\"id\":\"D1\",\"organizationId\":null,\"payeeId\":\"P1\"}");
        insert("payslip", "id", "PS1", "{\"id\":\"PS1\",\"payeeId\":\"P1\",\"items\":[{\"payItemId\":\"BASE\"}],"
                + "\"gross\":3104.00,\"deductions\":0.00,\"net\":3104.00}");
    }

    private void insert(String table, String keyColumn, String key, String payload) {
        jdbc.update("insert into " + table + " (" + keyColumn + ", payload) values (?, ?)", key, payload);
    }

    private JsonNode payload(String table, String keyColumn, String key) throws Exception {
        return mapper.readTree(raw(table, keyColumn, key));
    }

    private String raw(String table, String keyColumn, String key) {
        return jdbc.queryForObject("select payload from " + table + " where " + keyColumn + " = ?",
                String.class, key);
    }
}
