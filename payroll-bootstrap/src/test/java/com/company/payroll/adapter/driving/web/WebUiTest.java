package com.company.payroll.adapter.driving.web;

import com.alibaba.excel.EasyExcel;
import com.company.payroll.adapter.driving.importer.XlsxSupport;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.exception.ExceptionResponse;
import com.company.payroll.application.exception.ExceptionQueryService;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.application.scheme.query.scheme.PayItemResponse;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;
import com.company.payroll.application.payroll.query.PayrollRunQueryService;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import com.company.payroll.domain.scheme.VersionStatus;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ui;DB_CLOSE_DELAY=-1",
        "payroll.demo-data=true"
})
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WebUiTest {

    private static final String XLSX_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final Period NOVEMBER = new Period(PeriodType.MONTH, "2026-11");
    private static final Period OCTOBER = new Period(PeriodType.MONTH, "2026-10");
    private static final Period DAILY = new Period(PeriodType.DAY, "2026-11-10");

    @Autowired
    MockMvc mvc;
    @Autowired
    PayrollRunQueryService runs;
    @Autowired
    PayslipQueryService slips;
    @Autowired
    SchemeAdminQueryService admin;
    @Autowired
    ExceptionQueryService exceptions;

    private PayrollRunResponse runOf(Period period) {
        return runs.listRuns().stream().filter(r -> r.period().equals(period))
                .max(Comparator.comparingInt(PayrollRunResponse::version)).orElseThrow();
    }

    private PayslipResponse slipOf(PayrollRunResponse run, String payeeId) {
        return slips.listByRun(run.id(), run.version()).stream()
                .filter(s -> s.payeeId().equals(payeeId)).findFirst().orElseThrow();
    }

    @Test
    @Order(1)
    void pages_render_with_demo_markers_and_drill_down_to_source() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("规则配置")))
                .andExpect(content().string(containsString("最近领域事件")))
                .andExpect(content().string(containsString("2026-11")));
        mvc.perform(get("/rules")).andExpect(status().isOk())
                .andExpect(content().string(containsString("PR_LOAD_NIGHT")))
                .andExpect(content().string(containsString("18.00")))
                .andExpect(content().string(containsString("发布新版本")))
                .andExpect(content().string(containsString("id=\"price-PR_LOAD_NIGHT-v1\"")))
                .andExpect(content().string(containsString("id=\"alloc-AR_EQUAL-v1\"")));
        mvc.perform(get("/rules/schemes/SCH_S1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("底薪")))
                .andExpect(content().string(containsString("3000.00")))
                .andExpect(content().string(containsString("id=\"version-v1\"")));
        mvc.perform(get("/import")).andExpect(status().isOk())
                .andExpect(content().string(containsString("模板")));
        mvc.perform(get("/runs")).andExpect(status().isOk())
                .andExpect(content().string(containsString("重算")))
                .andExpect(content().string(containsString("2026-11")));
        mvc.perform(get("/exceptions")).andExpect(status().isOk())
                .andExpect(content().string(containsString("暂无待处理异常")));
        String eventsPage = mvc.perform(get("/events")).andExpect(status().isOk())
                .andExpect(content().string(containsString("领域事件")))
                .andExpect(content().string(containsString("工资单已确认（PayslipConfirmed）")))
                .andExpect(content().string(containsString("算薪批次已完成（PayrollRunCompleted）")))
                .andExpect(content().string(not(containsString(">PayslipConfirmed<"))))
                .andReturn().getResponse().getContentAsString();
        assertThat(eventsPage).containsPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");

        PayrollRunResponse november = runOf(NOVEMBER);
        mvc.perform(get("/payslips").param("runId", november.id()).param("version", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("3104.00")))
                .andExpect(content().string(containsString("张三")));

        PayslipResponse zs = slipOf(november, "P_ZS");
        mvc.perform(get("/payslips/" + zs.id())).andExpect(status().isOk())
                .andExpect(content().string(containsString("计价明细")))
                .andExpect(content().string(containsString("LS-S1")))
                .andExpect(content().string(containsString("SCH_S1 v1")))
                .andExpect(content().string(containsString("/rules/schemes/SCH_S1#version-v1")))
                .andExpect(content().string(containsString("PR_LOAD_NIGHT v1")))
                .andExpect(content().string(containsString("/rules#price-PR_LOAD_NIGHT-v1")));
        PayslipResponse teamMember = slipOf(november, "P_T1");
        mvc.perform(get("/payslips/" + teamMember.id())).andExpect(status().isOk())
                .andExpect(content().string(containsString("SCH_S2 v1")))
                .andExpect(content().string(containsString("AR_EQUAL v1")))
                .andExpect(content().string(containsString("/rules#alloc-AR_EQUAL-v1")));
        mvc.perform(get("/payslips/" + zs.id() + "/source")
                        .param("key", "DEMO|LS-S1|1").param("kind", "WORK"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("LS-S1")))
                .andExpect(content().string(containsString("分拣")));
    }

    @Test
    @Order(2)
    void templates_download_as_xlsx_with_importer_headers() throws Exception {
        byte[] work = mvc.perform(get("/import/template/work"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString(XLSX_TYPE)))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(work).isNotEmpty();
        List<Map<Integer, String>> workRows = EasyExcel.read(new ByteArrayInputStream(work))
                .sheet().headRowNumber(0).doReadSync();
        assertThat(workRows.get(0).values()).contains("来源系统", "源单号", "作业日期", "冲销目标键");

        byte[] attendance = mvc.perform(get("/import/template/attendance"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString(XLSX_TYPE)))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(attendance).isNotEmpty();
        List<Map<Integer, String>> attendanceRows = EasyExcel.read(new ByteArrayInputStream(attendance))
                .sheet().headRowNumber(0).doReadSync();
        assertThat(attendanceRows.get(0).values()).contains("计薪主体ID", "出勤工时", "应出勤天数");
    }

    @Test
    @Order(3)
    void import_october_facts_via_ui_and_reject_duplicate() throws Exception {
        byte[] workXlsx = XlsxSupport.workXlsx(List.of(
                List.of("WMS", "LS-UI-M1", "1", "S4", "PERSONAL", "P_M1", "", "", "装卸", "10", "吨", "2026-10-15", "ANY", "", "")));
        MockHttpSession session = new MockHttpSession();
        mvc.perform(multipart("/import/work").file(new MockMultipartFile("file", "work.xlsx",
                        MediaType.APPLICATION_OCTET_STREAM_VALUE, workXlsx)).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/import"));
        mvc.perform(get("/import").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("接收 1 条")));

        byte[] attendanceXlsx = XlsxSupport.attendanceXlsx(List.of(
                List.of("HR", "ATT-P_M1-2026-10-15", "1", "S4", "P_M1", "2026-10-15", "ANY", "PRESENT", "8", "1", "1")));
        MockHttpSession attSession = new MockHttpSession();
        mvc.perform(multipart("/import/attendance").file(new MockMultipartFile("file", "attendance.xlsx",
                        MediaType.APPLICATION_OCTET_STREAM_VALUE, attendanceXlsx)).session(attSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/import"));
        mvc.perform(get("/import").session(attSession)).andExpect(status().isOk())
                .andExpect(content().string(containsString("接收 1 条")));

        MockHttpSession dupSession = new MockHttpSession();
        mvc.perform(multipart("/import/work").file(new MockMultipartFile("file", "work.xlsx",
                        MediaType.APPLICATION_OCTET_STREAM_VALUE, workXlsx)).session(dupSession))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/import").session(dupSession)).andExpect(status().isOk())
                .andExpect(content().string(containsString("重复导入")));
    }

    @Test
    @Order(4)
    void october_run_leaves_price_not_found_exception() throws Exception {
        mvc.perform(post("/runs").param("periodType", "MONTH").param("period", "2026-10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/runs"));
        PayrollRunResponse october = runOf(OCTOBER);
        assertThat(october.version()).isEqualTo(1);
        assertThat(slipOf(october, "P_M1").status()).isEqualTo(PayslipStatus.EXCEPTION);
        assertThat(slipOf(october, "P_M1").net()).isEqualByComparingTo("0.00");
        mvc.perform(get("/runs")).andExpect(status().isOk())
                .andExpect(content().string(containsString("2026-10")));
        mvc.perform(get("/exceptions")).andExpect(status().isOk())
                .andExpect(content().string(containsString("单价缺失")))
                .andExpect(content().string(containsString("调价装卸工")));
    }

    @Test
    @Order(5)
    void resolve_exception_requires_note_then_resolves() throws Exception {
        ExceptionResponse open = exceptions.open().stream()
                .filter(e -> e.type() == ExceptionType.PRICE_NOT_FOUND).findFirst().orElseThrow();
        mvc.perform(post("/exceptions/" + open.id() + "/resolve").param("note", ""))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("处理说明必填")));
        mvc.perform(post("/exceptions/" + open.id() + "/resolve").param("note", "已补录单价版本"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/exceptions?status=OPEN"));
        assertThat(exceptions.all().stream().filter(e -> e.id().equals(open.id())).findFirst().orElseThrow().status())
                .isEqualTo(ExceptionStatus.RESOLVED);
        mvc.perform(get("/exceptions").param("status", "ALL")).andExpect(status().isOk())
                .andExpect(content().string(containsString("已补录单价版本")));
    }

    @Test
    @Order(6)
    void publish_price_version_then_recalculate_changes_net_and_compare() throws Exception {
        mvc.perform(post("/rules/price-versions")
                        .param("ruleId", "PR_LOAD_ANY").param("unitPrice", "20").param("effectiveFrom", "2026-10-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rules"));
        assertThat(admin.priceRules().stream().filter(r -> r.id().equals("PR_LOAD_ANY")).findFirst().orElseThrow()
                .versions()).hasSize(3);

        PayrollRunResponse before = runOf(OCTOBER);
        mvc.perform(post("/runs/" + before.id() + "/recalculate"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/runs"));
        PayrollRunResponse after = runOf(OCTOBER);
        assertThat(after.version()).isEqualTo(2);
        assertThat(slipOf(before, "P_M1").net()).isEqualByComparingTo("0.00");
        assertThat(slipOf(after, "P_M1").net()).isEqualByComparingTo("200.00");

        mvc.perform(get("/payslips").param("runId", after.id()).param("version", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("200.00")));
        mvc.perform(get("/runs/compare")
                        .param("a", before.id() + "|1").param("b", after.id() + "|2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("调价装卸工")))
                .andExpect(content().string(containsString("0.00")))
                .andExpect(content().string(containsString("200.00")));

        mvc.perform(get("/payslips").param("runId", runOf(NOVEMBER).id()).param("version", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("3104.00")));
    }

    @Test
    @Order(7)
    void confirm_daily_draft_slip_and_lock() throws Exception {
        PayrollRunResponse daily = runOf(DAILY);
        PayslipResponse liSi = slipOf(daily, "P_LS");
        assertThat(liSi.status()).isEqualTo(PayslipStatus.DRAFT);
        mvc.perform(post("/payslips/" + liSi.id() + "/confirm"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/payslips?runId=" + daily.id() + "&version=1"));
        assertThat(slips.get(liSi.id()).orElseThrow().status()).isEqualTo(PayslipStatus.CONFIRMED);
        mvc.perform(get("/payslips/" + liSi.id())).andExpect(status().isOk())
                .andExpect(content().string(containsString("已确认锁定")));
        mvc.perform(post("/payslips/" + liSi.id() + "/confirm"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("仅草稿工资单可确认")));
    }

    @Test
    @Order(8)
    void create_and_edit_allocation_rule_role_ratios() throws Exception {
        mvc.perform(post("/rules/allocation-rules")
                        .param("id", "AR_UI").param("method", "ROLE_RATIO")
                        .param("roleRatios", "主驾:0.7;副驾:0.3").param("effectiveFrom", "2026-01-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rules"));
        AllocationRuleResponse created = admin.allocationRules().stream()
                .filter(r -> r.id().equals("AR_UI")).findFirst().orElseThrow();
        assertThat(created.roleRatios().get("主驾")).isEqualByComparingTo("0.7");

        mvc.perform(post("/rules/allocation-rules")
                        .param("id", "AR_UI").param("method", "ROLE_RATIO")
                        .param("roleRatios", "主驾:0.5;副驾:0.5"))
                .andExpect(status().is3xxRedirection());
        AllocationRuleResponse edited = admin.allocationRules().stream()
                .filter(r -> r.id().equals("AR_UI")).findFirst().orElseThrow();
        assertThat(edited.roleRatios().get("主驾")).isEqualByComparingTo("0.5");
        assertThat(edited.versions()).hasSize(1);
        mvc.perform(get("/rules")).andExpect(status().isOk())
                .andExpect(content().string(containsString("AR_UI")));
    }

    @Test
    @Order(9)
    void ui_shows_chinese_labels_instead_of_enum_names() throws Exception {
        PayrollRunResponse november = runOf(NOVEMBER);
        PayslipResponse zs = slipOf(november, "P_ZS");
        mvc.perform(get("/payslips/" + zs.id())).andExpect(status().isOk())
                .andExpect(content().string(containsString("月结 2026-11")))
                .andExpect(content().string(containsString("收入")))
                .andExpect(content().string(containsString("扣减")))
                .andExpect(content().string(containsString("分拣计件")))
                .andExpect(content().string(containsString("装卸计重")))
                .andExpect(content().string(containsString("固定额")))
                .andExpect(content().string(containsString("外部传入")))
                .andExpect(content().string(not(containsString(">EARNING<"))))
                .andExpect(content().string(not(containsString(">DEDUCTION<"))))
                .andExpect(content().string(not(containsString(">FIXED<"))))
                .andExpect(content().string(not(containsString(">WORK<"))))
                .andExpect(content().string(not(containsString(">EXTERNAL<"))))
                .andExpect(content().string(not(containsString(">BASE<"))))
                .andExpect(content().string(not(containsString("MONTH 2026-11"))));

        mvc.perform(get("/payslips").param("runId", november.id()).param("version", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("月结 2026-11")))
                .andExpect(content().string(not(containsString("MONTH 2026-11"))))
                .andExpect(content().string(not(containsString(">CONFIRMED<"))));

        mvc.perform(get("/runs")).andExpect(status().isOk())
                .andExpect(content().string(containsString("已完成")))
                .andExpect(content().string(containsString("月结")))
                .andExpect(content().string(containsString("日结")))
                .andExpect(content().string(not(containsString(">COMPLETED<"))))
                .andExpect(content().string(not(containsString("MONTH 月结"))))
                .andExpect(content().string(not(containsString("DAY 日结"))));

        mvc.perform(get("/exceptions").param("status", "ALL")).andExpect(status().isOk())
                .andExpect(content().string(containsString("单价缺失")))
                .andExpect(content().string(containsString("已处理")))
                .andExpect(content().string(not(containsString(">PRICE_NOT_FOUND<"))))
                .andExpect(content().string(not(containsString(">RESOLVED<"))));

        mvc.perform(get("/rules")).andExpect(status().isOk())
                .andExpect(content().string(containsString("夜班")))
                .andExpect(content().string(containsString("白班")))
                .andExpect(content().string(containsString("不限班次")))
                .andExpect(content().string(containsString("均分")))
                .andExpect(content().string(containsString("按角色比例")))
                .andExpect(content().string(containsString("已发布")))
                .andExpect(content().string(containsString("正式工")))
                .andExpect(content().string(not(containsString(">PUBLISHED<"))))
                .andExpect(content().string(not(containsString(">NIGHT<"))))
                .andExpect(content().string(not(containsString(">ROLE_RATIO<"))))
                .andExpect(content().string(not(containsString("EQUAL 均分"))));

        mvc.perform(get("/rules/schemes/SCH_S1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("收入")))
                .andExpect(content().string(containsString("单价×数量")))
                .andExpect(content().string(containsString("不限班次")))
                .andExpect(content().string(not(containsString(">EARNING<"))))
                .andExpect(content().string(not(containsString(">QUANTITY<"))));

        mvc.perform(get("/payslips/" + zs.id() + "/source")
                        .param("key", "DEMO|LS-S1|1").param("kind", "WORK"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("个人")))
                .andExpect(content().string(containsString("白班")))
                .andExpect(content().string(containsString("已计价")))
                .andExpect(content().string(containsString("冲销目标键")))
                .andExpect(content().string(not(containsString("红冲"))))
                .andExpect(content().string(not(containsString(">PERSONAL<"))))
                .andExpect(content().string(not(containsString(">DAY<"))))
                .andExpect(content().string(not(containsString(">PRICED<"))));

        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("冲销 + 更正")))
                .andExpect(content().string(containsString("工资单已确认（PayslipConfirmed）")))
                .andExpect(content().string(not(containsString("红冲"))));

        mvc.perform(get("/payslips/NOPE")).andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("请求参数错误")))
                .andExpect(content().string(not(containsString(">BAD_REQUEST<"))));
    }

    @Test
    @Order(10)
    void create_scheme_edit_items_publish_and_create_price_rule() throws Exception {
        mvc.perform(post("/rules/price-rules")
                        .param("id", "PR_UI").param("process", "理货").param("unit", "件")
                        .param("shift", "ANY").param("unitPrice", "0.10").param("effectiveFrom", "2026-01-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rules"));
        assertThat(admin.priceRules()).extracting(r -> r.id()).contains("PR_UI");

        mvc.perform(post("/rules/schemes")
                        .param("id", "SCH_UI").param("name", "自定义方案")
                        .param("positions", "装卸工").param("employmentTypes", "正式工")
                        .param("organizationIds", "S9").param("effectiveFrom", "2026-01-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rules/schemes/SCH_UI"));
        mvc.perform(get("/rules/schemes/SCH_UI")).andExpect(status().isOk())
                .andExpect(content().string(containsString("自定义方案")))
                .andExpect(content().string(containsString("草稿")))
                .andExpect(content().string(containsString("新增薪资项")));

        mvc.perform(post("/rules/schemes/SCH_UI/versions/v1/items/add")
                        .param("itemId", "LOAD").param("name", "装卸计重").param("order", "1")
                        .param("category", "EARNING").param("calcMethod", "QUANTITY")
                        .param("quantitySource", "WORK").param("process", "理货").param("unit", "件")
                        .param("shift", "ANY").param("priceRuleRef", "PR_UI"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/rules/schemes/SCH_UI/versions/v1/items/add")
                        .param("itemId", "MEAL").param("name", "餐补").param("order", "2")
                        .param("category", "EARNING").param("calcMethod", "FIXED")
                        .param("quantitySource", "NONE").param("fixedAmount", "15"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/rules/schemes/SCH_UI/versions/v1/items/MEAL/delete"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/rules/schemes/SCH_UI/versions/v1/items")
                        .param("itemId", "LOAD").param("name", "装卸计重(改)").param("order", "1")
                        .param("category", "EARNING").param("calcMethod", "QUANTITY")
                        .param("quantitySource", "WORK").param("process", "理货").param("unit", "件")
                        .param("shift", "ANY").param("priceRuleRef", "PR_UI"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/rules/schemes/SCH_UI")).andExpect(status().isOk())
                .andExpect(content().string(containsString("装卸计重(改)")))
                .andExpect(content().string(not(containsString("MEAL"))));

        mvc.perform(post("/rules/schemes/SCH_UI/versions/v1/publish"))
                .andExpect(status().is3xxRedirection());
        PaySchemeResponse created = admin.schemes().stream().filter(s -> s.id().equals("SCH_UI")).findFirst().orElseThrow();
        assertThat(created.applicability().employmentTypes()).containsExactly("REGULAR");
        assertThat(created.versions().get(0).status()).isEqualTo(VersionStatus.PUBLISHED);
        assertThat(created.versions().get(0).items()).extracting(PayItemResponse::id).containsExactly("LOAD");

        mvc.perform(post("/rules/schemes/SCH_UI/versions/v1/copy").param("effectiveFrom", "2026-12-01"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/rules/schemes/SCH_UI/versions/v2/publish"))
                .andExpect(status().is3xxRedirection());
        PaySchemeResponse versioned = admin.schemes().stream().filter(s -> s.id().equals("SCH_UI")).findFirst().orElseThrow();
        assertThat(versioned.versions().get(0).effectiveTo()).isEqualTo(java.time.LocalDate.of(2026, 11, 30));
        assertThat(versioned.versions().get(1).status()).isEqualTo(VersionStatus.PUBLISHED);
        mvc.perform(get("/rules/schemes/SCH_UI")).andExpect(status().isOk())
                .andExpect(content().string(containsString("复制为新版本")));

        mvc.perform(post("/rules/schemes")
                        .param("id", "SCH_UI2").param("name", "空方案").param("positions", "")
                        .param("employmentTypes", "").param("organizationIds", "").param("effectiveFrom", "2026-01-01"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/rules/schemes/SCH_UI2/versions/v1/publish"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("薪资项")));
    }

    @Test
    @Order(10)
    void ui_shows_organization_scope_attribution_and_organization_subtotals() throws Exception {
        mvc.perform(get("/rules/schemes/SCH_S1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("归属方式")))
                .andExpect(content().string(containsString("按天拆分")))
                .andExpect(content().string(containsString("归主组织")))
                .andExpect(content().string(not(containsString(">BY_DAYS<"))))
                .andExpect(content().string(not(containsString(">PRIMARY_ORGANIZATION<"))));

        mvc.perform(post("/runs").param("periodType", "MONTH").param("period", "2026-11")
                        .param("organizationIds", "F1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/runs"));
        PayrollRunResponse scoped = runOf(NOVEMBER);
        List<PayslipResponse> scopedSlips = slips.listByRun(scoped.id(), scoped.version());
        assertThat(scopedSlips).extracting(PayslipResponse::payeeId).containsExactlyInAnyOrder("P_DA", "P_DB");
        PayslipResponse driver = scopedSlips.stream().filter(s -> s.payeeId().equals("P_DA")).findFirst().orElseThrow();
        assertThat(driver.net()).isEqualByComparingTo("480.00");
        assertThat(driver.organizationSubtotals()).extracting(o -> o.organizationId()).containsExactly("F1");
        mvc.perform(get("/payslips/" + driver.id())).andExpect(status().isOk())
                .andExpect(content().string(containsString("按组织小计（分拨/车队）")))
                .andExpect(content().string(containsString("车队")))
                .andExpect(content().string(containsString("驾驶里程")));
    }

}
