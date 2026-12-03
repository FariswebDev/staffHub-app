package com.staffhub.controller;

import com.staffhub.dto.ScanOutcome;
import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.service.EmployeeService;
import com.staffhub.service.ScanService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** The check-in page: a scanner (or the simulator) sends a fingerprint ID, the employee is clocked in or out. */
@Controller
@RequestMapping("/scan")
public class ScanController {

    private final ScanService scanService;
    private final EmployeeService employeeService;
    private final boolean simulatorEnabled;
    private final boolean deviceApiEnabled;

    public ScanController(ScanService scanService,
                          EmployeeService employeeService,
                          @Value("${staffhub.scanner.simulator:true}") boolean simulatorEnabled,
                          @Value("${staffhub.device.api-key:}") String deviceApiKey) {
        this.scanService = scanService;
        this.employeeService = employeeService;
        this.simulatorEnabled = simulatorEnabled;
        this.deviceApiEnabled = deviceApiKey != null && !deviceApiKey.isBlank();
    }

    @GetMapping
    public String kiosk(Model model) {
        List<Employee> enrolled = employeeService.search(null, null).stream()
                .filter(e -> e.getStatus() == EmployeeStatus.ACTIVE)
                .filter(e -> e.getFingerprintId() != null && !e.getFingerprintId().isBlank())
                .toList();
        model.addAttribute("recent", scanService.recent());
        model.addAttribute("simulator", simulatorEnabled);
        model.addAttribute("deviceApiEnabled", deviceApiEnabled);
        model.addAttribute("enrolled", enrolled);
        return "scan/kiosk";
    }

    @PostMapping
    public String scan(@RequestParam(defaultValue = "") String fingerprintId,
                       @RequestParam(defaultValue = "false") boolean simulated,
                       RedirectAttributes redirect) {
        if (fingerprintId.isBlank()) {
            redirect.addFlashAttribute("error", "Scan a finger, or enter a fingerprint ID first.");
            return "redirect:/scan";
        }
        try {
            ScanOutcome outcome = scanService.processScan(fingerprintId, simulated ? "Simulated" : "Kiosk");
            redirect.addFlashAttribute(outcome.result().isSuccess() ? "success" : "error", outcome.message());
        } catch (IllegalArgumentException | DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "The scan could not be processed. Please try again.");
        }
        return "redirect:/scan";
    }
}
