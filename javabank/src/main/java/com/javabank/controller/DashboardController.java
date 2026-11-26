package com.javabank.controller;

import com.javabank.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final ReportService reports;

    public DashboardController(ReportService reports) { this.reports = reports; }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("stats", reports.getDashboard());
        return "dashboard";
    }
}
