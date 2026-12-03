package com.staffhub.repository;

import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    List<AttendanceRecord> findByEmployeeIdAndAttendanceDateBetween(Long employeeId, LocalDate from, LocalDate to);

    List<AttendanceRecord> findByAttendanceDate(LocalDate attendanceDate);

    List<AttendanceRecord> findByEmployeeId(Long employeeId);

    List<AttendanceRecord> findAllByOrderByAttendanceDateDescIdDesc();

    List<AttendanceRecord> findTop8ByOrderByAttendanceDateDescIdDesc();

    long countByStatus(AttendanceStatus status);

    void deleteByEmployeeId(Long employeeId);
}
