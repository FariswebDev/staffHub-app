package com.staffhub.dto;

import com.staffhub.entity.Employee;

public class EmployeeReportRow extends AttendanceFigures {

    private final Employee employee;
    private final boolean low;

    public EmployeeReportRow(Employee employee, int attended, int missed, int threshold) {
        super(attended, missed);
        this.employee = employee;
        // Low attendance = has records AND percentage is below the threshold.
        this.low = getTotal() > 0 && getPercentage() < threshold;
    }

    public Employee getEmployee() {
        return employee;
    }

    public boolean isLow() {
        return low;
    }

    public String getStatusLabel() {
        if (!isHasData()) {
            return "No data";
        }
        return low ? "Low" : "Good";
    }
}
