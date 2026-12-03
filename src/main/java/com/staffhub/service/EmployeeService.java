package com.staffhub.service;

import com.staffhub.entity.Department;
import com.staffhub.entity.Employee;
import com.staffhub.repository.AttendanceRecordRepository;
import com.staffhub.repository.DepartmentRepository;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.repository.LeaveRequestRepository;
import com.staffhub.repository.PayrollRecordRepository;
import com.staffhub.repository.ScanLogRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;
    private final PayrollRecordRepository payrollRepository;
    private final ScanLogRepository scanLogRepository;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentRepository departmentRepository,
                           AttendanceRecordRepository attendanceRepository,
                           LeaveRequestRepository leaveRepository,
                           PayrollRecordRepository payrollRepository,
                           ScanLogRepository scanLogRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
        this.payrollRepository = payrollRepository;
        this.scanLogRepository = scanLogRepository;
    }

    /** Search by name, employee ID or email, optionally inside one department. */
    public List<Employee> search(String query, Long departmentId) {
        String term = query == null ? "" : query.trim().toLowerCase();
        return employeeRepository.findAll(Sort.by("employeeCode").ascending()).stream()
                .filter(e -> departmentId == null || e.getDepartment().getId().equals(departmentId))
                .filter(e -> term.isEmpty()
                        || e.getFullName().toLowerCase().contains(term)
                        || e.getEmployeeCode().toLowerCase().contains(term)
                        || e.getEmail().toLowerCase().contains(term))
                .toList();
    }

    public Optional<Employee> findById(Long id) {
        return employeeRepository.findById(id);
    }

    public boolean isCodeTaken(String code, Long currentId) {
        if (code == null) {
            return false;
        }
        return employeeRepository.findByEmployeeCodeIgnoreCase(code.trim())
                .filter(existing -> !existing.getId().equals(currentId))
                .isPresent();
    }

    public boolean isEmailTaken(String email, Long currentId) {
        if (email == null) {
            return false;
        }
        return employeeRepository.findByEmailIgnoreCase(email.trim())
                .filter(existing -> !existing.getId().equals(currentId))
                .isPresent();
    }

    public boolean isFingerprintTaken(String fingerprintId, Long currentId) {
        if (fingerprintId == null || fingerprintId.isBlank()) {
            return false;
        }
        return employeeRepository.findByFingerprintIdIgnoreCase(fingerprintId.trim())
                .filter(existing -> !existing.getId().equals(currentId))
                .isPresent();
    }

    @Transactional
    public Employee save(Employee form, Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new IllegalArgumentException("Selected department not found."));
        Employee target = form;
        if (form.getId() != null) {
            target = employeeRepository.findById(form.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Employee not found."));
        }
        target.setEmployeeCode(form.getEmployeeCode().trim());
        target.setFullName(form.getFullName().trim());
        target.setEmail(form.getEmail().trim());
        String phone = form.getPhone() == null ? "" : form.getPhone().trim();
        target.setPhone(phone.isEmpty() ? null : phone);
        String fingerprint = form.getFingerprintId() == null ? "" : form.getFingerprintId().trim();
        target.setFingerprintId(fingerprint.isEmpty() ? null : fingerprint);
        target.setJobTitle(form.getJobTitle().trim());
        target.setSalary(form.getSalary());
        target.setHireDate(form.getHireDate());
        target.setStatus(form.getStatus());
        target.setDepartment(department);
        return employeeRepository.save(target);
    }

    // An employee's attendance and leave records are removed together with the employee.
    @Transactional
    public void delete(Long id) {
        attendanceRepository.deleteByEmployeeId(id);
        leaveRepository.deleteByEmployeeId(id);
        payrollRepository.deleteByEmployeeId(id);
        scanLogRepository.deleteByEmployeeId(id);
        employeeRepository.deleteById(id);
    }
}
