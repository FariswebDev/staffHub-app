package com.staffhub.controller;

import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.service.AttendanceService;
import com.staffhub.service.DepartmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/history")
public class HistoryController {

    private final AttendanceService attendanceService;
    private final DepartmentService departmentService;

    public HistoryController(AttendanceService attendanceService, DepartmentService departmentService) {
        this.attendanceService = attendanceService;
        this.departmentService = departmentService;
    }

    @GetMapping
    public String history(@RequestParam(required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @RequestParam(required = false) Long departmentId,
                          @RequestParam(required = false) String status,
                          Model model) {
        AttendanceStatus statusFilter = null;
        if (status != null && !status.isBlank()) {
            try {
                statusFilter = AttendanceStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                statusFilter = null;
            }
        }

        List<AttendanceRecord> records = attendanceService.history(date, departmentId, statusFilter);
        long presentCount = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();

        model.addAttribute("records", records);
        model.addAttribute("presentCount", presentCount);
        model.addAttribute("absentCount", records.size() - presentCount);
        model.addAttribute("departments", departmentService.findAll());
        model.addAttribute("date", date);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("status", statusFilter == null ? "" : statusFilter.name());
        model.addAttribute("filtered", date != null || departmentId != null || statusFilter != null);
        return "attendance/history";
    }
}
