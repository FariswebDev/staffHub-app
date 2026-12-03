package com.staffhub.service;

import com.staffhub.entity.Department;
import com.staffhub.repository.DepartmentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public List<Department> findAll() {
        return departmentRepository.findAll(Sort.by("name").ascending());
    }

    public Optional<Department> findById(Long id) {
        return departmentRepository.findById(id);
    }

    public boolean isNameTaken(String name, Long currentId) {
        if (name == null) {
            return false;
        }
        return departmentRepository.findByNameIgnoreCase(name.trim())
                .filter(existing -> !existing.getId().equals(currentId))
                .isPresent();
    }

    @Transactional
    public Department save(Department form) {
        Department target = form;
        if (form.getId() != null) {
            target = departmentRepository.findById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Department not found."));
        }
        target.setName(form.getName().trim());
        String description = form.getDescription() == null ? "" : form.getDescription().trim();
        target.setDescription(description.isEmpty() ? null : description);
        return departmentRepository.save(target);
    }

    // A department that still has employees cannot be deleted (every employee needs a department).
    @Transactional
    public void delete(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department not found."));
        int count = department.getEmployees().size();
        if (count > 0) {
            throw new IllegalStateException(department.getName() + " still has " + count
                    + " employee(s). Move or delete them first.");
        }
        departmentRepository.delete(department);
    }
}
