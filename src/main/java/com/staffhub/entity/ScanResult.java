package com.staffhub.entity;

/** What happened when a fingerprint was scanned. */
public enum ScanResult {
    CHECK_IN("Checked in", true),
    CHECK_OUT("Checked out", true),
    TOO_SOON("Ignored (too soon)", false),
    ALREADY_COMPLETE("Already done today", false),
    INACTIVE("Inactive employee", false),
    UNKNOWN("Unknown fingerprint", false);

    private final String label;
    private final boolean success;

    ScanResult(String label, boolean success) {
        this.label = label;
        this.success = success;
    }

    public String getLabel() {
        return label;
    }

    public boolean isSuccess() {
        return success;
    }
}
