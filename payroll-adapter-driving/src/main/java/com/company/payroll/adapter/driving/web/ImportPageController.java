package com.company.payroll.adapter.driving.web;

import com.alibaba.excel.EasyExcel;
import com.company.payroll.adapter.driving.importer.AttendanceRow;
import com.company.payroll.adapter.driving.importer.ExcelFactsParser;
import com.company.payroll.adapter.driving.importer.WorkRow;
import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.ImportResultResponse;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Controller
@RequestMapping("/import")
public class ImportPageController {

    private static final String XLSX_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final FactImportCommandService facts;

    public ImportPageController(FactImportCommandService facts) {
        this.facts = facts;
    }

    @GetMapping
    public String importPage() {
        return "import";
    }

    @PostMapping("/work")
    public String importWork(@RequestParam("file") MultipartFile file, RedirectAttributes ra) {
        ImportResultResponse result = read(file, true);
        ra.addFlashAttribute("result", result);
        ra.addFlashAttribute("resultKind", "作业记录");
        ra.addFlashAttribute("success", "作业记录导入完成：接收 " + result.accepted()
                + " 条，拒收 " + result.rejected().size() + " 条");
        return "redirect:/import";
    }

    @PostMapping("/attendance")
    public String importAttendance(@RequestParam("file") MultipartFile file, RedirectAttributes ra) {
        ImportResultResponse result = read(file, false);
        ra.addFlashAttribute("result", result);
        ra.addFlashAttribute("resultKind", "考勤记录");
        ra.addFlashAttribute("success", "考勤记录导入完成：接收 " + result.accepted()
                + " 条，拒收 " + result.rejected().size() + " 条");
        return "redirect:/import";
    }

    @GetMapping("/template/work")
    public ResponseEntity<byte[]> workTemplate() {
        return template(WorkRow.class, "work-template.xlsx");
    }

    @GetMapping("/template/attendance")
    public ResponseEntity<byte[]> attendanceTemplate() {
        return template(AttendanceRow.class, "attendance-template.xlsx");
    }

    private ImportResultResponse read(MultipartFile file, boolean work) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的 Excel 文件");
        }
        try (InputStream in = file.getInputStream()) {
            return work ? ExcelFactsParser.importWork(in, facts) : ExcelFactsParser.importAttendance(in, facts);
        } catch (IOException e) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "读取上传文件失败: " + e.getMessage());
        }
    }

    private ResponseEntity<byte[]> template(Class<?> head, String filename) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out, head).sheet("数据").doWrite(List.of());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(XLSX_TYPE))
                .body(out.toByteArray());
    }
}
