package com.staffhub.dto;

import com.staffhub.entity.Employee;
import com.staffhub.entity.ScanResult;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** The answer to one fingerprint scan. The employee is null for an unknown fingerprint. */
public record ScanOutcome(ScanResult result, Employee employee, LocalDateTime time) {

    public String message() {
        String name = employee == null ? "" : employee.getFullName();
        String clock = time.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        return switch (result) {
            case CHECK_IN -> name + " checked in at " + clock + ".";
            case CHECK_OUT -> name + " checked out at " + clock + ".";
            case TOO_SOON -> name + " was scanned a moment ago. Wait a minute before scanning again.";
            case ALREADY_COMPLETE -> name + " has already checked in and out today.";
            case INACTIVE -> name + " is inactive, so the scan was ignored.";
            case UNKNOWN -> "Fingerprint not recognised. Check the ID, or assign it to an employee first.";
        };
    }
}
