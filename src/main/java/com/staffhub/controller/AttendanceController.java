package com.staffhub.controller;

import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.Employee;
import com.staffhub.service.AttendanceService;
import com.staffhub.service.DepartmentService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    private static final String STATUS_PREFIX = "status_";

    private final AttendanceService attendanceService;
    private final DepartmentService departmentService;

    public AttendanceController(AttendanceService attendanceService, DepartmentService departmentService) {
        this.attendanceService = attendanceService;
        this.departmentService = departmentService;
    }

    /**
     * Marking page. Step 1: choose a date (and optionally a department) -> "Load employees".
     * Step 2: the sheet appears, pre-filled with any attendance already saved for that date.
     */
    @GetMapping
    public String markPage(@RequestParam(required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           @RequestParam(required = false) Long departmentId,
                           Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("departments", departmentService.findAll());
        model.addAttribute("today", today);
        model.addAttribute("date", date != null ? date : today);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("loaded", false);

        if (date != null) {
            if (date.isAfter(today)) {
                model.addAttribute("error", "Attendance cannot be marked for a future date.");
            } else {
                List<Employee> employees = attendanceService.employeesFor(departmentId);
                Map<Long, String> statusMap = new HashMap<>();
                attendanceService.existingStatuses(date)
                        .forEach((employeeId, status) -> statusMap.put(employeeId, status.name()));
                model.addAttribute("loaded", true);
                model.addAttribute("employees", employees);
                model.addAttribute("statusMap", statusMap);
                model.addAttribute("editing",
                        employees.stream().anyMatch(e -> statusMap.containsKey(e.getId())));
            }
        }
        return "attendance/mark";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(required = false) Long departmentId,
                       @RequestParam Map<String, String> params,
                       RedirectAttributes redirect) {
        // Parameters of the sheet are named status_<employeeId> = PRESENT / ABSENT
        Map<Long, AttendanceStatus> statuses = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (!entry.getKey().startsWith(STATUS_PREFIX)) {
                continue;
            }
            try {
                Long employeeId = Long.valueOf(entry.getKey().substring(STATUS_PREFIX.length()));
                statuses.put(employeeId, AttendanceStatus.valueOf(entry.getValue().trim().toUpperCase()));
            } catch (IllegalArgumentException ex) {
                // ignore malformed entries
            }
        }

        String error = null;
        if (date == null) {
            error = "Please select a date.";
        } else if (date.isAfter(LocalDate.now())) {
            error = "Attendance cannot be marked for a future date.";
        } else if (statuses.isEmpty()) {
            error = "There are no employees to save. Load the employee list first.";
        }

        if (error == null) {
            try {
                int[] counts = attendanceService.saveAttendance(date, statuses);
                if (counts[0] == 0 && counts[1] == 0) {
                    redirect.addFlashAttribute("success", "No changes - attendance was already up to date.");
                } else {
                    redirect.addFlashAttribute("success", "Attendance saved: " + counts[0]
                            + " new record(s), " + counts[1] + " updated.");
                }
            } catch (IllegalArgumentException | DataIntegrityViolationException ex) {
                error = "Attendance could not be saved. Please try again.";
            }
        }
        if (error != null) {
            redirect.addFlashAttribute("error", error);
        }

        if (date != null) {
            redirect.addAttribute("date", date.toString()); // ISO yyyy-MM-dd, so the page can read it back
        }
        if (departmentId != null) {
            redirect.addAttribute("departmentId", departmentId);
        }
        return "redirect:/attendance";
    }
}
