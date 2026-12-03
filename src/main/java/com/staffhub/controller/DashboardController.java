package com.staffhub.controller;

import com.staffhub.dto.AttendanceFigures;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.entity.LeaveStatus;
import com.staffhub.repository.DepartmentRepository;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.repository.LeaveRequestRepository;
import com.staffhub.service.AttendanceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class DashboardController {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveRequestRepository leaveRepository;
    private final AttendanceService attendanceService;

    public DashboardController(EmployeeRepository employeeRepository,
                               DepartmentRepository departmentRepository,
                               LeaveRequestRepository leaveRepository,
                               AttendanceService attendanceService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.leaveRepository = leaveRepository;
        this.attendanceService = attendanceService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        int present = (int) attendanceService.countByStatus(AttendanceStatus.PRESENT);
        int absent = (int) attendanceService.countByStatus(AttendanceStatus.ABSENT);

        model.addAttribute("activeCount", employeeRepository.countByStatus(EmployeeStatus.ACTIVE));
        model.addAttribute("totalCount", employeeRepository.count());
        model.addAttribute("departmentCount", departmentRepository.count());
        model.addAttribute("onLeaveToday", leaveRepository
                .countByStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        LeaveStatus.APPROVED, today, today));
        model.addAttribute("pendingLeave", leaveRepository.countByStatus(LeaveStatus.PENDING));
        model.addAttribute("overall", new AttendanceFigures(present, absent));
        model.addAttribute("recent", attendanceService.recent());
        return "dashboard";
    }
}
