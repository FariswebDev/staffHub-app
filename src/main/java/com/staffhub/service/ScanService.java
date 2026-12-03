package com.staffhub.service;

import com.staffhub.dto.ScanOutcome;
import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.entity.ScanLog;
import com.staffhub.entity.ScanResult;
import com.staffhub.repository.AttendanceRecordRepository;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.repository.ScanLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Turns a fingerprint scan into attendance. The scanner device decides WHICH finger it saw and sends us
 * the fingerprint ID; this service finds the employee with that ID and records the clock time.
 */
@Service
public class ScanService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final ScanLogRepository scanLogRepository;

    public ScanService(EmployeeRepository employeeRepository,
                       AttendanceRecordRepository attendanceRepository,
                       ScanLogRepository scanLogRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.scanLogRepository = scanLogRepository;
    }

    public List<ScanLog> recent() {
        return scanLogRepository.findTop10ByOrderByScannedAtDescIdDesc();
    }

    @Transactional
    public ScanOutcome processScan(String rawFingerprintId, String source) {
        String fingerprintId = rawFingerprintId == null ? "" : rawFingerprintId.trim();
        if (fingerprintId.isEmpty()) {
            throw new IllegalArgumentException("Fingerprint ID is required.");
        }
        LocalDateTime now = LocalDateTime.now().withNano(0);

        Employee employee = employeeRepository.findByFingerprintIdIgnoreCase(fingerprintId).orElse(null);
        if (employee == null) {
            return log(null, fingerprintId, now, ScanResult.UNKNOWN, source);
        }
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            return log(employee, fingerprintId, now, ScanResult.INACTIVE, source);
        }

        LocalDate today = now.toLocalDate();
        AttendanceRecord record = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(employee.getId(), today).orElse(null);
        LocalTime checkIn = record == null ? null : record.getCheckInTime();
        LocalTime checkOut = record == null ? null : record.getCheckOutTime();

        ScanRules.Action action = ScanRules.next(checkIn, checkOut, now.toLocalTime());
        ScanResult result;
        if (action == ScanRules.Action.CHECK_IN) {
            if (record == null) {
                record = new AttendanceRecord();
                record.setEmployee(employee);
                record.setAttendanceDate(today);
            }
            // A check-in always means Present, even if the day had been marked Absent by hand.
            record.setStatus(AttendanceStatus.PRESENT);
            record.setCheckInTime(now.toLocalTime());
            record.setCheckOutTime(null);
            attendanceRepository.save(record);
            result = ScanResult.CHECK_IN;
        } else if (action == ScanRules.Action.CHECK_OUT) {
            record.setCheckOutTime(now.toLocalTime());
            attendanceRepository.save(record);
            result = ScanResult.CHECK_OUT;
        } else if (action == ScanRules.Action.TOO_SOON) {
            result = ScanResult.TOO_SOON;
        } else {
            result = ScanResult.ALREADY_COMPLETE;
        }
        return log(employee, fingerprintId, now, result, source);
    }

    private ScanOutcome log(Employee employee, String fingerprintId, LocalDateTime time,
                            ScanResult result, String source) {
        ScanLog entry = new ScanLog();
        entry.setEmployee(employee);
        entry.setFingerprintId(fingerprintId.length() > 40 ? fingerprintId.substring(0, 40) : fingerprintId);
        entry.setScannedAt(time);
        entry.setResult(result);
        entry.setSource(source);
        scanLogRepository.save(entry);
        return new ScanOutcome(result, employee, time);
    }
}
