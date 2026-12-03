package com.staffhub.dto;

import java.util.Locale;

/**
 * Holds "classes attended" and "classes missed" and does the percentage maths.
 * Attendance % = attended / total * 100 (shows "No data" when nothing is recorded).
 */
public class AttendanceFigures {

    private final int attended;
    private final int missed;

    public AttendanceFigures(int attended, int missed) {
        this.attended = attended;
        this.missed = missed;
    }

    public int getAttended() {
        return attended;
    }

    public int getMissed() {
        return missed;
    }

    public int getTotal() {
        return attended + missed;
    }

    public boolean isHasData() {
        return getTotal() > 0;
    }

    public double getPercentage() {
        return getTotal() == 0 ? 0.0 : (attended * 100.0) / getTotal();
    }

    public String getPercentageText() {
        return isHasData() ? String.format(Locale.US, "%.1f%%", getPercentage()) : "No data";
    }

    // Whole number 0-100, used for progress bar widths.
    public int getPercentageWidth() {
        return (int) Math.round(getPercentage());
    }

    public int getAttendedWidth() {
        return getPercentageWidth();
    }

    public int getMissedWidth() {
        return isHasData() ? 100 - getPercentageWidth() : 0;
    }
}
