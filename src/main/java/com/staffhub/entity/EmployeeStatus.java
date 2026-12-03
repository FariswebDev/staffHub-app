package com.staffhub.entity;

public enum EmployeeStatus {
    ACTIVE("Active"),
    INACTIVE("Inactive");

    private final String label;

    EmployeeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
