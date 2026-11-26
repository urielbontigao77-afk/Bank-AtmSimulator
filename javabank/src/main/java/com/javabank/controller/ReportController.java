package com.javabank.controller;

import com.javabank.service.ReportData;
import com.javabank.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Controller
public class ReportController {
    private final ReportService reports;

    public ReportController(ReportService reports) { this.reports = reports; }

    @GetMapping("/reports")
    public String reports(@RequestParam(required = false, defaultValue = "") String from,
                          @RequestParam(required = false, defaultValue = "") String to,
                          @RequestParam(required = false, defaultValue = "created") String sort,
                          @RequestParam(required = false, defaultValue = "asc") String dir,
                          Model model) {
        ReportData report;
        try {
            report = reports.generateReport(parse(from), parse(to), sort, "desc".equals(dir));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            report = reports.generateReport(null, null, sort, "desc".equals(dir));
        }
        model.addAttribute("report", report);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("sort", report.sortBy());
        model.addAttribute("dir", dir);
        return "reports";
    }

    private static LocalDate parse(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Please enter valid dates.");
        }
    }
}
