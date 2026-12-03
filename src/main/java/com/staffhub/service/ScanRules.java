package com.staffhub.service;

import java.time.Duration;
import java.time.LocalTime;

/**
 * Decides what a fingerprint scan means, based on today's clock times.
 * First scan of the day = check-in. Next scan = check-out. After that nothing more to do.
 * A second scan within one minute is treated as an accidental double scan and ignored.
 */
public final class ScanRules {

    public static final int MIN_SECONDS_BETWEEN_SCANS = 60;

    public enum Action {
        CHECK_IN, CHECK_OUT, TOO_SOON, ALREADY_COMPLETE
    }

    private ScanRules() {
    }

    public static Action next(LocalTime checkIn, LocalTime checkOut, LocalTime now) {
        if (checkIn == null) {
            return Action.CHECK_IN;
        }
        if (checkOut != null) {
            return Action.ALREADY_COMPLETE;
        }
        long seconds = Duration.between(checkIn, now).getSeconds();
        return seconds < MIN_SECONDS_BETWEEN_SCANS ? Action.TOO_SOON : Action.CHECK_OUT;
    }
}
