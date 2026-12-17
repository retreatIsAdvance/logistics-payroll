package com.company.payroll.adapter.driving.restful;


import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.adapter.driving.importer.XlsxSupport;
import com.company.payroll.domain.TestData;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.common.Shift;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:restsmoke;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=false"
})
@AutoConfigureMockMvc
class RestApiSmokeTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    private JsonNode postJson(String url, Object body) throws Exception {
        MvcResult result = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void import_run_payslip_confirm_chain_yields_s1_net_3104() throws Exception {
        postJson("/api/payees", new Payee("P1", "张三", EmploymentType.REGULAR, "装卸工", "S1", null,
                LocalDate.of(2020, 1, 1), null));
        postJson("/api/price-rules", TestData.priceRule("PR_SORT", "分拣", "件", Shift.DAY,
                TestData.priceVersion("v1", "0.05", LocalDate.of(2026, 1, 1), null)));
        postJson("/api/price-rules", TestData.priceRule("PR_LOAD_N", "装卸", "吨", Shift.NIGHT,
                TestData.priceVersion("v1", "18", LocalDate.of(2026, 1, 1), null)));
        postJson("/api/price-rules", TestData.priceRule("PR_LOAD_D", "装卸", "吨", Shift.DAY,
                TestData.priceVersion("v1", "15", LocalDate.of(2026, 1, 1), null)));
        postJson("/api/schemes", TestData.scheme("SCH", TestData.anyApplicability(),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "3000", 1),
                        TestData.workItem("SORT", "分拣计件", "分拣", "件", Shift.DAY, "PR_SORT", null, 2),
                        TestData.workItem("LOAD", "装卸计重", "装卸", "吨", Shift.ANY, "PR_LOAD_D", null, 3))));

        byte[] workXlsx = XlsxSupport.workXlsx(List.of(
                List.of("WMS", "DOC1", "1", "S1", "PERSONAL", "P1", "", "", "分拣", "1000", "件", "2026-11-05", "DAY", "", ""),
                List.of("WMS", "DOC1", "2", "S1", "PERSONAL", "P1", "", "", "装卸", "3", "吨", "2026-11-06", "NIGHT", "", "")));
        mvc.perform(multipart("/api/import/work").file(new MockMultipartFile("file", "work.xlsx",
                        MediaType.APPLICATION_OCTET_STREAM_VALUE, workXlsx)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.rejected").isEmpty());
        byte[] attendanceXlsx = XlsxSupport.attendanceXlsx(List.of(
                List.of("HR", "ATT-P1-05", "1", "S1", "P1", "2026-11-05", "ANY", "PRESENT", "8", "1", "1"),
                List.of("HR", "ATT-P1-06", "1", "S1", "P1", "2026-11-06", "ANY", "PRESENT", "8", "1", "1")));
        mvc.perform(multipart("/api/import/attendance").file(new MockMultipartFile("file", "attendance.xlsx",
                        MediaType.APPLICATION_OCTET_STREAM_VALUE, attendanceXlsx)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(2));

        JsonNode run = postJson("/api/runs", new RunController.RunRequest("MONTH", "2026-11", null, null));
        assertThat(run.get("status").asText()).isEqualTo("COMPLETED");
        String runId = run.get("id").asText();
        int version = run.get("version").asInt();

        MvcResult slipsResult = mvc.perform(get("/api/payslips").param("runId", runId)
                        .param("version", String.valueOf(version)))
                .andExpect(status().isOk()).andReturn();
        JsonNode slips = json.readTree(slipsResult.getResponse().getContentAsString());
        assertThat(slips).hasSize(1);
        JsonNode slip = slips.get(0);
        assertThat(slip.get("payeeId").asText()).isEqualTo("P1");
        assertThat(slip.get("net").decimalValue()).isEqualByComparingTo("3104.00");
        assertThat(slip.get("status").asText()).isEqualTo("DRAFT");
        String slipId = slip.get("id").asText();

        MvcResult detailsResult = mvc.perform(get("/api/payslips/" + slipId + "/details"))
                .andExpect(status().isOk()).andReturn();
        JsonNode details = json.readTree(detailsResult.getResponse().getContentAsString());
        assertThat(details).hasSize(3);
        JsonNode nightLoad = null;
        for (JsonNode d : details) {
            if (d.get("payItemId").asText().equals("LOAD")) {
                nightLoad = d;
            }
        }
        assertThat(nightLoad).isNotNull();
        assertThat(nightLoad.get("amount").decimalValue()).isEqualByComparingTo("54.00");
        mvc.perform(get("/api/payslips/" + slipId + "/work-source")
                        .param("key", nightLoad.get("sourceRecordKeys").get(0).asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.process").value("装卸"));

        mvc.perform(post("/api/payslips/" + slipId + "/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        postJson("/api/tax", new TaxController.TaxRequest("P1", "MONTH", "2026-11",
                new java.math.BigDecimal("100"), new java.math.BigDecimal("200")));

        JsonNode recalc = postJson("/api/runs/" + runId + "/recalculate", null);
        assertThat(recalc.get("version").asInt()).isEqualTo(2);
        MvcResult lockedResult = mvc.perform(get("/api/payslips").param("runId", recalc.get("id").asText())
                        .param("version", "2"))
                .andExpect(status().isOk()).andReturn();
        JsonNode locked = json.readTree(lockedResult.getResponse().getContentAsString()).get(0);
        assertThat(locked.get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(locked.get("net").decimalValue()).isEqualByComparingTo("3104.00");

        mvc.perform(get("/api/runs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/runs/" + runId + "/details").param("version", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/exceptions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/payees")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("P1"));
        mvc.perform(get("/api/payslips/cumulative/P1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gross").value(3104.00))
                .andExpect(jsonPath("$.net").value(3104.00));
    }

    @Test
    void domain_exception_maps_to_400_and_missing_resource_to_404() throws Exception {
        postJson("/api/schemes", TestData.scheme("SCH_ERR",
                new com.company.payroll.domain.scheme.Applicability(List.of("扫描工"), List.of(), List.of()),
                TestData.publishedVersion("v1", LocalDate.of(2026, 1, 1), null,
                        TestData.fixedItem("BASE", "底薪", "1000", 1))));

        mvc.perform(post("/api/schemes/SCH_ERR/publish").param("versionNo", "v9"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("IMPORT_VALIDATION"))
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(get("/api/payslips/NOPE")).andExpect(status().isNotFound());
        mvc.perform(post("/api/payslips/NOPE/confirm")).andExpect(status().isBadRequest());
    }
}
