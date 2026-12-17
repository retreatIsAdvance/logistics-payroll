package com.company.payroll.adapter.driving.restful;

import com.company.payroll.application.exception.ExceptionCommandService;
import com.company.payroll.application.exception.ExceptionQueryService;
import com.company.payroll.application.exception.ExceptionResponse;
import com.company.payroll.application.exception.ResolveExceptionRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exceptions")
public class ExceptionController {

    public record ResolveRequest(String note) {
    }

    private final ExceptionQueryService exceptions;
    private final ExceptionCommandService exceptionCommands;

    public ExceptionController(ExceptionQueryService exceptions, ExceptionCommandService exceptionCommands) {
        this.exceptions = exceptions;
        this.exceptionCommands = exceptionCommands;
    }

    @GetMapping
    public List<ExceptionResponse> list(@RequestParam(required = false) String status) {
        return exceptions.byStatus(status);
    }

    @PostMapping("/{id}/resolve")
    public ExceptionResponse resolve(@PathVariable String id, @RequestBody ResolveRequest request) {
        return exceptionCommands.resolve(ResolveExceptionRequest.of(id, request.note()));
    }
}
