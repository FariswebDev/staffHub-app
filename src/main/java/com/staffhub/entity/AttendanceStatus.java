package com.staffhub.entity;

public enum AttendanceStatus {
    PRESENT("Present"),
    ABSENT("Absent");

    private final String label;

    AttendanceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
