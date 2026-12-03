package com.staffhub.controller;

import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.service.DepartmentService;
import com.staffhub.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DepartmentService departmentService;

    public EmployeeController(EmployeeService employeeService, DepartmentService departmentService) {
        this.employeeService = employeeService;
        this.departmentService = departmentService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long departmentId,
                       Model model) {
        model.addAttribute("employees", employeeService.search(q, departmentId));
        model.addAttribute("departments", departmentService.findAll());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("filtered", (q != null && !q.isBlank()) || departmentId != null);
        return "employees/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("employee", new Employee());
        populateForm(model, null);
        return "employees/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<Employee> employee = employeeService.findById(id);
        if (employee.isEmpty()) {
            redirect.addFlashAttribute("error", "Employee not found.");
            return "redirect:/employees";
        }
        model.addAttribute("employee", employee.get());
        populateForm(model, employee.get().getDepartment().getId());
        return "employees/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("employee") Employee employee,
                       BindingResult result,
                       @RequestParam(required = false) Long departmentId,
                       Model model,
                       RedirectAttributes redirect) {
        if (!result.hasFieldErrors("employeeCode")
                && employeeService.isCodeTaken(employee.getEmployeeCode(), employee.getId())) {
            result.rejectValue("employeeCode", "duplicate", "This employee ID is already used");
        }
        if (!result.hasFieldErrors("email")
                && employeeService.isEmailTaken(employee.getEmail(), employee.getId())) {
            result.rejectValue("email", "duplicate", "This email is already used by another employee");
        }
        if (!result.hasFieldErrors("fingerprintId")
                && employeeService.isFingerprintTaken(employee.getFingerprintId(), employee.getId())) {
            result.rejectValue("fingerprintId", "duplicate", "This fingerprint ID is already assigned to another employee");
        }
        boolean departmentMissing = departmentId == null || departmentService.findById(departmentId).isEmpty();
        if (result.hasErrors() || departmentMissing) {
            populateForm(model, departmentId);
            if (departmentMissing) {
                model.addAttribute("departmentError", "Please select a department");
            }
            return "employees/form";
        }
        boolean isNew = employee.getId() == null;
        try {
            employeeService.save(employee, departmentId);
        } catch (IllegalArgumentException | DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "The employee could not be saved. Please try again.");
            return "redirect:/employees";
        }
        redirect.addFlashAttribute("success",
                isNew ? "Employee added successfully." : "Employee updated successfully.");
        return "redirect:/employees";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        if (employeeService.findById(id).isEmpty()) {
            redirect.addFlashAttribute("error", "Employee not found.");
        } else {
            employeeService.delete(id);
            redirect.addFlashAttribute("success", "Employee and their attendance and leave records were deleted.");
        }
        return "redirect:/employees";
    }

    private void populateForm(Model model, Long selectedDepartmentId) {
        model.addAttribute("departments", departmentService.findAll());
        model.addAttribute("statuses", EmployeeStatus.values());
        model.addAttribute("selectedDepartmentId", selectedDepartmentId);
    }
}
