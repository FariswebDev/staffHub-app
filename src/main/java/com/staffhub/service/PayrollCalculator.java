package com.staffhub.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * The payroll maths in one place, with no database access, so it is easy to read and test.
 *
 * Absence deduction = basic salary / working days in the month x unexcused absent days.
 * Net pay = basic - absence deduction + bonus - other deductions (never below zero).
 */
public final class PayrollCalculator {

    private PayrollCalculator() {
    }

    /** Number of Monday-Friday days in the month. */
    public static int workingDays(YearMonth month) {
        int count = 0;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            DayOfWeek dow = LocalDate.of(month.getYear(), month.getMonth(), day).getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                count++;
            }
        }
        return count;
    }

    /** Money taken off for unexcused absences, rounded to 2 decimals and never more than the salary. */
    public static BigDecimal absentDeduction(BigDecimal basicSalary, int workingDays, int deductibleDays) {
        BigDecimal salary = basicSalary.setScale(2, RoundingMode.HALF_UP);
        if (deductibleDays <= 0 || workingDays <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal deduction = basicSalary
                .multiply(BigDecimal.valueOf(deductibleDays))
                .divide(BigDecimal.valueOf(workingDays), 2, RoundingMode.HALF_UP);
        return deduction.min(salary);
    }

    public static BigDecimal netPay(BigDecimal basicSalary, BigDecimal absentDeduction,
                                    BigDecimal bonus, BigDecimal otherDeduction) {
        BigDecimal net = basicSalary.subtract(absentDeduction).add(bonus).subtract(otherDeduction);
        return net.signum() < 0 ? BigDecimal.ZERO.setScale(2) : net.setScale(2, RoundingMode.HALF_UP);
    }
}
