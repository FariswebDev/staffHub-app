package com.staffhub.entity;

public enum PayrollStatus {
    PENDING("Pending"),
    PAID("Paid");

    private final String label;

    PayrollStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
