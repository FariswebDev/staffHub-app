package com.staffhub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// One row = one employee's pay for one month. The unique constraint means an employee
// can have only one payroll record per month.
@Entity
@Table(name = "payroll_records",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_payroll_employee_month",
                columnNames = {"employee_id", "pay_year", "pay_month"}))
public class PayrollRecord {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "pay_year", nullable = false)
    private int payYear;

    @Column(name = "pay_month", nullable = false)
    private int payMonth;

    // Monday-Friday days in the month.
    @Column(name = "working_days", nullable = false)
    private int workingDays;

    @Column(name = "present_days", nullable = false)
    private int presentDays;

    // All days marked Absent in the month.
    @Column(name = "absent_days", nullable = false)
    private int absentDays;

    // Absent days that are covered by approved leave (no deduction for these).
    @Column(name = "excused_days", nullable = false)
    private int excusedDays;

    // Salary at the time the payroll was generated or recalculated.
    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary = BigDecimal.ZERO;

    @Column(name = "absent_deduction", nullable = false, precision = 12, scale = 2)
    private BigDecimal absentDeduction = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal bonus = BigDecimal.ZERO;

    @Column(name = "other_deduction", nullable = false, precision = 12, scale = 2)
    private BigDecimal otherDeduction = BigDecimal.ZERO;

    @Column(name = "net_pay", nullable = false, precision = 12, scale = 2)
    private BigDecimal netPay = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PayrollStatus status = PayrollStatus.PENDING;

    @Column(name = "paid_date")
    private LocalDate paidDate;

    /** Net pay = basic - absence deduction + bonus - other deductions (never below zero). */
    public void recalculateNet() {
        BigDecimal net = basicSalary.subtract(absentDeduction).add(bonus).subtract(otherDeduction);
        this.netPay = net.signum() < 0
                ? BigDecimal.ZERO.setScale(2)
                : net.setScale(2, RoundingMode.HALF_UP);
    }

    public int getDeductibleAbsentDays() {
        return Math.max(0, absentDays - excusedDays);
    }

    public BigDecimal getTotalDeductions() {
        return absentDeduction.add(otherDeduction);
    }

    public String getMonthLabel() {
        return YearMonth.of(payYear, payMonth).format(MONTH_FORMAT);
    }

    public String getMonthKey() {
        return YearMonth.of(payYear, payMonth).toString();
    }

    public String getDisplayPaidDate() {
        return paidDate == null ? "" : paidDate.format(DATE_FORMAT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public int getPayYear() {
        return payYear;
    }

    public void setPayYear(int payYear) {
        this.payYear = payYear;
    }

    public int getPayMonth() {
        return payMonth;
    }

    public void setPayMonth(int payMonth) {
        this.payMonth = payMonth;
    }

    public int getWorkingDays() {
        return workingDays;
    }

    public void setWorkingDays(int workingDays) {
        this.workingDays = workingDays;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public void setPresentDays(int presentDays) {
        this.presentDays = presentDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    public void setAbsentDays(int absentDays) {
        this.absentDays = absentDays;
    }

    public int getExcusedDays() {
        return excusedDays;
    }

    public void setExcusedDays(int excusedDays) {
        this.excusedDays = excusedDays;
    }

    public BigDecimal getBasicSalary() {
        return basicSalary;
    }

    public void setBasicSalary(BigDecimal basicSalary) {
        this.basicSalary = basicSalary;
    }

    public BigDecimal getAbsentDeduction() {
        return absentDeduction;
    }

    public void setAbsentDeduction(BigDecimal absentDeduction) {
        this.absentDeduction = absentDeduction;
    }

    public BigDecimal getBonus() {
        return bonus;
    }

    public void setBonus(BigDecimal bonus) {
        this.bonus = bonus;
    }

    public BigDecimal getOtherDeduction() {
        return otherDeduction;
    }

    public void setOtherDeduction(BigDecimal otherDeduction) {
        this.otherDeduction = otherDeduction;
    }

    public BigDecimal getNetPay() {
        return netPay;
    }

    public void setNetPay(BigDecimal netPay) {
        this.netPay = netPay;
    }

    public PayrollStatus getStatus() {
        return status;
    }

    public void setStatus(PayrollStatus status) {
        this.status = status;
    }

    public LocalDate getPaidDate() {
        return paidDate;
    }

    public void setPaidDate(LocalDate paidDate) {
        this.paidDate = paidDate;
    }
}
