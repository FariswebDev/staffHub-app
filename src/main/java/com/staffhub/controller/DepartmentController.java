package com.staffhub.controller;

import com.staffhub.entity.Department;
import com.staffhub.service.DepartmentService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("departments", departmentService.findAll());
        return "departments/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("department", new Department());
        return "departments/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<Department> department = departmentService.findById(id);
        if (department.isEmpty()) {
            redirect.addFlashAttribute("error", "Department not found.");
            return "redirect:/departments";
        }
        model.addAttribute("department", department.get());
        return "departments/form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("department") Department department,
                       BindingResult result,
                       RedirectAttributes redirect) {
        if (!result.hasFieldErrors("name")
                && departmentService.isNameTaken(department.getName(), department.getId())) {
            result.rejectValue("name", "duplicate", "A department with this name already exists");
        }
        if (result.hasErrors()) {
            return "departments/form";
        }
        boolean isNew = department.getId() == null;
        try {
            departmentService.save(department);
        } catch (IllegalArgumentException | DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "The department could not be saved. Please try again.");
            return "redirect:/departments";
        }
        redirect.addFlashAttribute("success",
                isNew ? "Department added successfully." : "Department updated successfully.");
        return "redirect:/departments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            departmentService.delete(id);
            redirect.addFlashAttribute("success", "Department deleted.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/departments";
    }
}
