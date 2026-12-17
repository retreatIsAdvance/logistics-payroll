package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.exception.ExceptionCommandService;
import com.company.payroll.application.exception.ExceptionQueryService;
import com.company.payroll.application.exception.ExceptionResponse;
import com.company.payroll.application.exception.ResolveExceptionRequest;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/exceptions")
public class ExceptionPageController {

    private final ExceptionQueryService exceptions;
    private final ExceptionCommandService exceptionCommands;
    private final SchemeAdminQueryService admin;

    public ExceptionPageController(ExceptionQueryService exceptions, ExceptionCommandService exceptionCommands,
                                   SchemeAdminQueryService admin) {
        this.exceptions = exceptions;
        this.exceptionCommands = exceptionCommands;
        this.admin = admin;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "OPEN") String status, Model model) {
        List<ExceptionResponse> records = "ALL".equalsIgnoreCase(status) ? exceptions.all() : exceptions.open();
        model.addAttribute("exceptions", records);
        model.addAttribute("status", status.toUpperCase());
        model.addAttribute("payeeNames", PayeeNames.of(admin));
        return "exceptions";
    }

    @PostMapping("/{id}/resolve")
    public String resolve(@PathVariable String id,
                          @RequestParam String note,
                          @RequestParam(defaultValue = "OPEN") String status,
                          RedirectAttributes ra) {
        ExceptionResponse resolved = exceptionCommands.resolve(ResolveExceptionRequest.of(id, note));
        ra.addFlashAttribute("success", "异常已处理：" + resolved.type() + "（" + resolved.payeeId() + "）");
        return "redirect:/exceptions?status=" + status;
    }
}
