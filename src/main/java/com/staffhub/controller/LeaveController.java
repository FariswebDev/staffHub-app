package com.staffhub.controller;

import com.staffhub.entity.LeaveStatus;
import com.staffhub.service.EmployeeService;
import com.staffhub.service.LeaveService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/leave")
public class LeaveController {

    private final LeaveService leaveService;
    private final EmployeeService employeeService;

    public LeaveController(LeaveService leaveService, EmployeeService employeeService) {
        this.leaveService = leaveService;
        this.employeeService = employeeService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String status, Model model) {
        LeaveStatus filter = null;
        if (status != null && !status.isBlank()) {
            try {
                filter = LeaveStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                filter = null;
            }
        }
        model.addAttribute("requests", leaveService.findAll(filter));
        model.addAttribute("status", filter == null ? "" : filter.name());
        model.addAttribute("pendingCount", leaveService.countPending());
        return "leave/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        fillForm(model, null, "", "", "", new HashMap<>());
        return "leave/form";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Long employeeId,
                       @RequestParam(defaultValue = "") String startDate,
                       @RequestParam(defaultValue = "") String endDate,
                       @RequestParam(defaultValue = "") String reason,
                       Model model,
                       RedirectAttributes redirect) {
        Map<String, String> errors = new HashMap<>();

        if (employeeId == null || employeeService.findById(employeeId).isEmpty()) {
            errors.put("employee", "Please select an employee");
        }
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        if (start == null) {
            errors.put("startDate", "Enter a valid start date");
        }
        if (end == null) {
            errors.put("endDate", "Enter a valid end date");
        }
        if (start != null && end != null && end.isBefore(start)) {
            errors.put("endDate", "The end date cannot be before the start date");
        }
        if (reason.isBlank()) {
            errors.put("reason", "Please give a reason");
        } else if (reason.trim().length() > 255) {
            errors.put("reason", "The reason must be at most 255 characters");
        }

        if (!errors.isEmpty()) {
            fillForm(model, employeeId, startDate, endDate, reason, errors);
            return "leave/form";
        }
        try {
            leaveService.create(employeeId, start, end, reason);
        } catch (IllegalArgumentException | DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "The leave request could not be saved. Please try again.");
            return "redirect:/leave";
        }
        redirect.addFlashAttribute("success", "Leave request submitted. It is waiting for approval.");
        return "redirect:/leave";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes redirect) {
        return decide(id, LeaveStatus.APPROVED, "Leave request approved.", redirect);
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes redirect) {
        return decide(id, LeaveStatus.REJECTED, "Leave request rejected.", redirect);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        leaveService.delete(id);
        redirect.addFlashAttribute("success", "Leave request removed.");
        return "redirect:/leave";
    }

    private String decide(Long id, LeaveStatus status, String message, RedirectAttributes redirect) {
        try {
            leaveService.decide(id, status);
            redirect.addFlashAttribute("success", message);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/leave";
    }

    private void fillForm(Model model, Long employeeId, String startDate, String endDate,
                          String reason, Map<String, String> errors) {
        model.addAttribute("employees", employeeService.search(null, null).stream()
                .filter(e -> e.getStatus() == com.staffhub.entity.EmployeeStatus.ACTIVE)
                .toList());
        model.addAttribute("employeeId", employeeId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("reason", reason);
        model.addAttribute("errors", errors);
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
