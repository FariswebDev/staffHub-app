package com.staffhub.dto;

import com.staffhub.entity.Department;

import java.math.BigDecimal;

public class DepartmentReportRow extends AttendanceFigures {

    private final Department department;
    private final int headcount;
    private final BigDecimal totalSalary;
    private final BigDecimal averageSalary;

    public DepartmentReportRow(Department department, int headcount, BigDecimal totalSalary,
                               BigDecimal averageSalary, int attended, int missed) {
        super(attended, missed);
        this.department = department;
        this.headcount = headcount;
        this.totalSalary = totalSalary;
        this.averageSalary = averageSalary;
    }

    public Department getDepartment() {
        return department;
    }

    public int getHeadcount() {
        return headcount;
    }

    public BigDecimal getTotalSalary() {
        return totalSalary;
    }

    public BigDecimal getAverageSalary() {
        return averageSalary;
    }
}
