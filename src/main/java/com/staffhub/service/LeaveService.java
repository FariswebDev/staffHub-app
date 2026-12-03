package com.staffhub.service;

import com.staffhub.entity.Employee;
import com.staffhub.entity.LeaveRequest;
import com.staffhub.entity.LeaveStatus;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class LeaveService {

    private final LeaveRequestRepository leaveRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveService(LeaveRequestRepository leaveRepository, EmployeeRepository employeeRepository) {
        this.leaveRepository = leaveRepository;
        this.employeeRepository = employeeRepository;
    }

    /** All requests, newest first, optionally only one status (null = all). */
    public List<LeaveRequest> findAll(LeaveStatus status) {
        return leaveRepository.findAllByOrderByStartDateDescIdDesc().stream()
                .filter(r -> status == null || r.getStatus() == status)
                .toList();
    }

    public long countPending() {
        return leaveRepository.countByStatus(LeaveStatus.PENDING);
    }

    @Transactional
    public LeaveRequest create(Long employeeId, LocalDate start, LocalDate end, String reason) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found."));
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("The end date cannot be before the start date.");
        }
        LeaveRequest request = new LeaveRequest();
        request.setEmployee(employee);
        request.setStartDate(start);
        request.setEndDate(end);
        request.setReason(reason.trim());
        request.setStatus(LeaveStatus.PENDING);
        return leaveRepository.save(request);
    }

    /** Approve or reject. Only a PENDING request can be decided. */
    @Transactional
    public void decide(Long id, LeaveStatus newStatus) {
        LeaveRequest request = leaveRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leave request not found."));
        if (request.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalStateException("This request was already " + request.getStatus().getLabel().toLowerCase() + ".");
        }
        request.setStatus(newStatus);
        leaveRepository.save(request);
    }

    @Transactional
    public void delete(Long id) {
        leaveRepository.deleteById(id);
    }
}
