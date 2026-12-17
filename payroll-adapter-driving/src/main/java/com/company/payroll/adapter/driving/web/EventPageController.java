package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.event.DomainEventQueryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 领域事件页面控制器：展示事件读模型记录的最近领域事件及其业务载荷。
 */
@Controller
@RequestMapping("/events")
public class EventPageController {

    private final DomainEventQueryService events;

    public EventPageController(DomainEventQueryService events) {
        this.events = events;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("events", events.recent(100));
        return "events";
    }
}
