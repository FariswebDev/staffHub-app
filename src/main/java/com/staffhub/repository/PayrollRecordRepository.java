package com.staffhub.repository;

import com.staffhub.entity.PayrollRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollRecordRepository extends JpaRepository<PayrollRecord, Long> {

    List<PayrollRecord> findByPayYearAndPayMonthOrderByEmployeeEmployeeCodeAsc(int payYear, int payMonth);

    Optional<PayrollRecord> findByEmployeeIdAndPayYearAndPayMonth(Long employeeId, int payYear, int payMonth);

    void deleteByEmployeeId(Long employeeId);
}
