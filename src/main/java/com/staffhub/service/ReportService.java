package com.staffhub.service;

import com.staffhub.dto.DepartmentReportRow;
import com.staffhub.dto.EmployeeReportRow;
import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.Department;
import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.repository.AttendanceRecordRepository;
import com.staffhub.repository.DepartmentRepository;
import com.staffhub.repository.EmployeeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final AttendanceRecordRepository recordRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public ReportService(AttendanceRecordRepository recordRepository,
                         EmployeeRepository employeeRepository,
                         DepartmentRepository departmentRepository) {
        this.recordRepository = recordRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    /** One row per employee: days present, days absent, percentage, low-attendance flag. */
    public List<EmployeeReportRow> employeeReports(int threshold) {
        // counts.get(employeeId) = {present, absent}
        Map<Long, int[]> counts = new HashMap<>();
        for (AttendanceRecord record : recordRepository.findAll()) {
            int[] c = counts.computeIfAbsent(record.getEmployee().getId(), k -> new int[2]);
            if (record.getStatus() == AttendanceStatus.PRESENT) {
                c[0]++;
            } else {
                c[1]++;
            }
        }
        List<EmployeeReportRow> rows = new ArrayList<>();
        for (Employee employee : employeeRepository.findAll(Sort.by("employeeCode").ascending())) {
            int[] c = counts.getOrDefault(employee.getId(), new int[2]);
            rows.add(new EmployeeReportRow(employee, c[0], c[1], threshold));
        }
        return rows;
    }

    /** One row per department: headcount, payroll figures (active employees) and attendance. */
    public List<DepartmentReportRow> departmentReports() {
        // counts.get(departmentId) = {present, absent}
        Map<Long, int[]> counts = new HashMap<>();
        for (AttendanceRecord record : recordRepository.findAll()) {
            Long departmentId = record.getEmployee().getDepartment().getId();
            int[] c = counts.computeIfAbsent(departmentId, k -> new int[2]);
            if (record.getStatus() == AttendanceStatus.PRESENT) {
                c[0]++;
            } else {
                c[1]++;
            }
        }
        List<Employee> employees = employeeRepository.findAll();
        List<DepartmentReportRow> rows = new ArrayList<>();
        for (Department department : departmentRepository.findAll(Sort.by("name").ascending())) {
            List<Employee> active = employees.stream()
                    .filter(e -> e.getStatus() == EmployeeStatus.ACTIVE)
                    .filter(e -> e.getDepartment().getId().equals(department.getId()))
                    .toList();
            BigDecimal total = active.stream()
                    .map(Employee::getSalary)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal average = active.isEmpty()
                    ? BigDecimal.ZERO
                    : total.divide(BigDecimal.valueOf(active.size()), 2, RoundingMode.HALF_UP);
            int[] c = counts.getOrDefault(department.getId(), new int[2]);
            rows.add(new DepartmentReportRow(department, active.size(), total, average, c[0], c[1]));
        }
        return rows;
    }

    /** Total monthly salary of all active employees. */
    public BigDecimal totalPayroll() {
        return employeeRepository.findAll().stream()
                .filter(e -> e.getStatus() == EmployeeStatus.ACTIVE)
                .map(Employee::getSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
