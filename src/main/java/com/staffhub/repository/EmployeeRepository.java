package com.staffhub.repository;

import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmailIgnoreCase(String email);

    Optional<Employee> findByEmployeeCodeIgnoreCase(String employeeCode);

    Optional<Employee> findByFingerprintIdIgnoreCase(String fingerprintId);

    long countByStatus(EmployeeStatus status);
}
