package com.staffhub.config;

import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.Department;
import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.entity.LeaveRequest;
import com.staffhub.entity.LeaveStatus;
import com.staffhub.repository.AttendanceRecordRepository;
import com.staffhub.repository.DepartmentRepository;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.repository.LeaveRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fills an EMPTY database with sample data so the app can be demonstrated immediately.
 * It does nothing if any department or employee already exists.
 * Turn it off with the setting staffhub.demo-data=false (or environment variable DEMO_DATA=false).
 */
@Component
@ConditionalOnProperty(name = "staffhub.demo-data", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;

    public DemoDataLoader(DepartmentRepository departmentRepository,
                          EmployeeRepository employeeRepository,
                          AttendanceRecordRepository attendanceRepository,
                          LeaveRequestRepository leaveRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
    }

    @Override
    public void run(String... args) {
        if (departmentRepository.count() > 0 || employeeRepository.count() > 0) {
            return;
        }

        Department engineering = saveDepartment("Engineering", "Builds and maintains the products");
        Department hr = saveDepartment("Human Resources", "Hiring, policies and employee support");
        Department finance = saveDepartment("Finance", "Accounts, payroll and budgeting");
        Department sales = saveDepartment("Sales & Marketing", "Customers, sales and campaigns");

        List<Employee> employees = new ArrayList<>();
        List<Double> chances = new ArrayList<>();
        LocalDate today = LocalDate.now();

        add(employees, chances, "EMP-001", "Ayesha Khan", "Software Engineer", engineering, "180000", today.minusYears(3), 0.97);
        add(employees, chances, "EMP-002", "Ahmed Raza", "Senior Developer", engineering, "260000", today.minusYears(5), 0.90);
        add(employees, chances, "EMP-003", "Bilal Ahmad", "QA Engineer", engineering, "150000", today.minusYears(2), 0.60);
        add(employees, chances, "EMP-004", "Mariam Siddiqui", "DevOps Engineer", engineering, "210000", today.minusYears(4), 0.95);
        add(employees, chances, "EMP-005", "Fatima Noor", "HR Manager", hr, "230000", today.minusYears(6), 0.96);
        add(employees, chances, "EMP-006", "Hassan Ali", "Recruiter", hr, "120000", today.minusMonths(14), 0.85);
        add(employees, chances, "EMP-007", "Zainab Tariq", "Accountant", finance, "140000", today.minusYears(3), 0.92);
        add(employees, chances, "EMP-008", "Usman Farooq", "Financial Analyst", finance, "170000", today.minusYears(2), 0.80);
        add(employees, chances, "EMP-009", "Hira Javed", "Sales Manager", sales, "240000", today.minusYears(5), 0.94);
        add(employees, chances, "EMP-010", "Daniyal Shah", "Sales Executive", sales, "110000", today.minusMonths(10), 0.70);
        add(employees, chances, "EMP-011", "Sara Malik", "Marketing Lead", sales, "190000", today.minusYears(3), 0.88);
        add(employees, chances, "EMP-012", "Omar Hussain", "Account Executive", sales, "125000", today.minusMonths(7), 0.55);

        // The last 6 weekdays (today included)
        List<LocalDate> days = new ArrayList<>();
        LocalDate day = today;
        while (days.size() < 6) {
            if (day.getDayOfWeek() != DayOfWeek.SATURDAY && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days.add(day);
            }
            day = day.minusDays(1);
        }

        Random random = new Random(42);
        List<AttendanceRecord> records = new ArrayList<>();
        for (LocalDate date : days) {
            for (int i = 0; i < employees.size(); i++) {
                AttendanceRecord record = new AttendanceRecord();
                record.setEmployee(employees.get(i));
                record.setAttendanceDate(date);
                record.setStatus(random.nextDouble() < chances.get(i)
                        ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT);
                records.add(record);
            }
        }

        // Check-in / check-out times for past present days (today is left empty so the scan page can be demonstrated).
        Random times = new Random(7);
        for (AttendanceRecord record : records) {
            if (record.getStatus() == AttendanceStatus.PRESENT && record.getAttendanceDate().isBefore(today)) {
                record.setCheckInTime(LocalTime.of(8, 20).plusMinutes(times.nextInt(50)));
                record.setCheckOutTime(LocalTime.of(16, 45).plusMinutes(times.nextInt(75)));
            }
        }
        attendanceRepository.saveAll(records);

        addLeave(employees.get(5), today.minusDays(1), today.plusDays(1), "Family event", LeaveStatus.APPROVED);
        addLeave(employees.get(1), today.plusDays(7), today.plusDays(9), "Medical appointment", LeaveStatus.PENDING);
        addLeave(employees.get(9), today.plusDays(14), today.plusDays(18), "Annual vacation", LeaveStatus.PENDING);
        addLeave(employees.get(2), today.minusDays(20), today.minusDays(18), "Personal work", LeaveStatus.REJECTED);

        log.info("Demo data created: 4 departments, {} employees, {} attendance records, 4 leave requests.",
                employees.size(), records.size());
    }

    private void add(List<Employee> employees, List<Double> chances, String code, String name, String title,
                     Department department, String salary, LocalDate hired, double attendanceChance) {
        Employee employee = new Employee();
        employee.setEmployeeCode(code);
        employee.setFullName(name);
        employee.setEmail(name.toLowerCase().replace(' ', '.') + "@company.com");
        employee.setJobTitle(title);
        employee.setSalary(new BigDecimal(salary));
        employee.setHireDate(hired);
        employee.setFingerprintId("FP-" + (1000 + employees.size() + 1));
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setDepartment(department);
        employees.add(employeeRepository.save(employee));
        chances.add(attendanceChance);
    }

    private Department saveDepartment(String name, String description) {
        Department department = new Department();
        department.setName(name);
        department.setDescription(description);
        return departmentRepository.save(department);
    }

    private void addLeave(Employee employee, LocalDate start, LocalDate end, String reason, LeaveStatus status) {
        LeaveRequest request = new LeaveRequest();
        request.setEmployee(employee);
        request.setStartDate(start);
        request.setEndDate(end);
        request.setReason(reason);
        request.setStatus(status);
        leaveRepository.save(request);
    }
}
