package com.staffhub.repository;

import com.staffhub.entity.LeaveRequest;
import com.staffhub.entity.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findAllByOrderByStartDateDescIdDesc();

    List<LeaveRequest> findByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);

    long countByStatus(LeaveStatus status);

    // Approved leave that covers a given day (used for "on leave today").
    long countByStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            LeaveStatus status, LocalDate startOnOrBefore, LocalDate endOnOrAfter);

    void deleteByEmployeeId(Long employeeId);
}
