package com.staffhub.repository;

import com.staffhub.entity.ScanLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScanLogRepository extends JpaRepository<ScanLog, Long> {

    List<ScanLog> findTop10ByOrderByScannedAtDescIdDesc();

    void deleteByEmployeeId(Long employeeId);
}
