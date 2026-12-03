package com.staffhub.controller;

import com.staffhub.dto.AttendanceFigures;
import com.staffhub.dto.EmployeeReportRow;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;
    private final EmployeeRepository employeeRepository;

    public ReportController(ReportService reportService, EmployeeRepository employeeRepository) {
        this.reportService = reportService;
        this.employeeRepository = employeeRepository;
    }

    @GetMapping
    public String reports(@RequestParam(defaultValue = "75") int threshold, Model model) {
        int limit = Math.max(1, Math.min(100, threshold));
        List<EmployeeReportRow> rows = reportService.employeeReports(limit);

        int present = rows.stream().mapToInt(EmployeeReportRow::getAttended).sum();
        int absent = rows.stream().mapToInt(EmployeeReportRow::getMissed).sum();

        model.addAttribute("threshold", limit);
        model.addAttribute("rows", rows);
        model.addAttribute("lowCount", rows.stream().filter(EmployeeReportRow::isLow).count());
        model.addAttribute("overall", new AttendanceFigures(present, absent));
        model.addAttribute("activeCount", employeeRepository.countByStatus(EmployeeStatus.ACTIVE));
        model.addAttribute("payroll", reportService.totalPayroll());
        model.addAttribute("departmentRows", reportService.departmentReports());
        return "reports/index";
    }
}
