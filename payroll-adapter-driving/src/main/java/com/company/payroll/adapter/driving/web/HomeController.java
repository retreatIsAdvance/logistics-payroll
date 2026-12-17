package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.event.DomainEventQueryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final DomainEventQueryService events;

    public HomeController(DomainEventQueryService events) {
        this.events = events;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("recentEvents", events.recent(5));
        return "home";
    }
}
