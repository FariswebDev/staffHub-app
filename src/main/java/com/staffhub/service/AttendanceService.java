package com.staffhub.service;

import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.repository.AttendanceRecordRepository;
import com.staffhub.repository.EmployeeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AttendanceService {

    private final AttendanceRecordRepository recordRepository;
    private final EmployeeRepository employeeRepository;

    public AttendanceService(AttendanceRecordRepository recordRepository,
                             EmployeeRepository employeeRepository) {
        this.recordRepository = recordRepository;
        this.employeeRepository = employeeRepository;
    }

    /** Active employees shown on the marking sheet, optionally inside one department. */
    public List<Employee> employeesFor(Long departmentId) {
        return employeeRepository.findAll(Sort.by("employeeCode").ascending()).stream()
                .filter(e -> e.getStatus() == EmployeeStatus.ACTIVE)
                .filter(e -> departmentId == null || e.getDepartment().getId().equals(departmentId))
                .toList();
    }

    /** Already-saved statuses (employeeId -> PRESENT/ABSENT) for one date. */
    public Map<Long, AttendanceStatus> existingStatuses(LocalDate date) {
        Map<Long, AttendanceStatus> result = new HashMap<>();
        for (AttendanceRecord record : recordRepository.findByAttendanceDate(date)) {
            result.put(record.getEmployee().getId(), record.getStatus());
        }
        return result;
    }

    /**
     * Saves the sheet. An employee who already has a record for this date is UPDATED
     * (never duplicated); everyone else gets a new record.
     *
     * @return int[]{createdCount, updatedCount}
     */
    @Transactional
    public int[] saveAttendance(LocalDate date, Map<Long, AttendanceStatus> statuses) {
        int created = 0;
        int updated = 0;
        for (Map.Entry<Long, AttendanceStatus> entry : statuses.entrySet()) {
            Employee employee = employeeRepository.findById(entry.getKey()).orElse(null);
            if (employee == null) {
                continue;
            }
            Optional<AttendanceRecord> existing =
                    recordRepository.findByEmployeeIdAndAttendanceDate(employee.getId(), date);
            if (existing.isPresent()) {
                AttendanceRecord record = existing.get();
                if (record.getStatus() != entry.getValue()) {
                    record.setStatus(entry.getValue());
                    if (entry.getValue() == AttendanceStatus.ABSENT) {
                        record.setCheckInTime(null);
                        record.setCheckOutTime(null);
                    }
                    recordRepository.save(record);
                    updated++;
                }
            } else {
                AttendanceRecord record = new AttendanceRecord();
                record.setEmployee(employee);
                record.setAttendanceDate(date);
                record.setStatus(entry.getValue());
                recordRepository.save(record);
                created++;
            }
        }
        return new int[]{created, updated};
    }

    /** Attendance history, newest first, with optional filters (null = no filter). */
    public List<AttendanceRecord> history(LocalDate date, Long departmentId, AttendanceStatus status) {
        return recordRepository.findAllByOrderByAttendanceDateDescIdDesc().stream()
                .filter(r -> date == null || r.getAttendanceDate().equals(date))
                .filter(r -> departmentId == null || r.getEmployee().getDepartment().getId().equals(departmentId))
                .filter(r -> status == null || r.getStatus() == status)
                .toList();
    }

    public List<AttendanceRecord> recent() {
        return recordRepository.findTop8ByOrderByAttendanceDateDescIdDesc();
    }

    public long countByStatus(AttendanceStatus status) {
        return recordRepository.countByStatus(status);
    }
}
