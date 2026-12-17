package com.company.payroll.adapter.driving.restful;

import com.company.payroll.adapter.driving.importer.ExcelFactsParser;
import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.ImportResultResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final FactImportCommandService facts;

    public ImportController(FactImportCommandService facts) {
        this.facts = facts;
    }

    @PostMapping("/work")
    public ImportResultResponse importWork(@RequestParam("file") MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            return ExcelFactsParser.importWork(in, facts);
        }
    }

    @PostMapping("/attendance")
    public ImportResultResponse importAttendance(@RequestParam("file") MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            return ExcelFactsParser.importAttendance(in, facts);
        }
    }
}
