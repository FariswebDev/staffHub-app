package com.staffhub.service;

import com.staffhub.entity.AttendanceRecord;
import com.staffhub.entity.AttendanceStatus;
import com.staffhub.entity.Employee;
import com.staffhub.entity.EmployeeStatus;
import com.staffhub.entity.LeaveRequest;
import com.staffhub.entity.LeaveStatus;
import com.staffhub.entity.PayrollRecord;
import com.staffhub.entity.PayrollStatus;
import com.staffhub.repository.AttendanceRecordRepository;
import com.staffhub.repository.EmployeeRepository;
import com.staffhub.repository.LeaveRequestRepository;
import com.staffhub.repository.PayrollRecordRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
public class PayrollService {

    private final PayrollRecordRepository payrollRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;

    public PayrollService(PayrollRecordRepository payrollRepository,
                          EmployeeRepository employeeRepository,
                          AttendanceRecordRepository attendanceRepository,
                          LeaveRequestRepository leaveRepository) {
        this.payrollRepository = payrollRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
    }

    public List<PayrollRecord> forMonth(YearMonth month) {
        return payrollRepository.findByPayYearAndPayMonthOrderByEmployeeEmployeeCodeAsc(
                month.getYear(), month.getMonthValue());
    }

    public Optional<PayrollRecord> find(Long id) {
        return payrollRepository.findById(id);
    }

    /**
     * Creates a PENDING payroll record for every ACTIVE employee who does not have one for this month yet.
     *
     * @return how many records were created
     */
    @Transactional
    public int generate(YearMonth month) {
        int created = 0;
        for (Employee employee : employeeRepository.findAll(Sort.by("employeeCode").ascending())) {
            if (employee.getStatus() != EmployeeStatus.ACTIVE) {
                continue;
            }
            boolean exists = payrollRepository.findByEmployeeIdAndPayYearAndPayMonth(
                    employee.getId(), month.getYear(), month.getMonthValue()).isPresent();
            if (exists) {
                continue;
            }
            PayrollRecord record = new PayrollRecord();
            record.setEmployee(employee);
            record.setPayYear(month.getYear());
            record.setPayMonth(month.getMonthValue());
            record.setBonus(BigDecimal.ZERO.setScale(2));
            record.setOtherDeduction(BigDecimal.ZERO.setScale(2));
            fill(record, employee, month);
            payrollRepository.save(record);
            created++;
        }
        return created;
    }

    /**
     * Re-reads salary and attendance for every PENDING record of the month (bonus and other deductions are kept).
     * Paid records are never touched.
     *
     * @return how many records were recalculated
     */
    @Transactional
    public int recalculatePending(YearMonth month) {
        int count = 0;
        for (PayrollRecord record : forMonth(month)) {
            if (record.getStatus() != PayrollStatus.PENDING) {
                continue;
            }
            fill(record, record.getEmployee(), month);
            payrollRepository.save(record);
            count++;
        }
        return count;
    }

    @Transactional
    public void adjust(Long id, BigDecimal bonus, BigDecimal otherDeduction) {
        PayrollRecord record = payrollRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Payroll record not found."));
        if (record.getStatus() != PayrollStatus.PENDING) {
            throw new IllegalStateException("This payroll is already paid and cannot be changed.");
        }
        record.setBonus(bonus.setScale(2, RoundingMode.HALF_UP));
        record.setOtherDeduction(otherDeduction.setScale(2, RoundingMode.HALF_UP));
        record.recalculateNet();
        payrollRepository.save(record);
    }

    @Transactional
    public void markPaid(Long id) {
        PayrollRecord record = payrollRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Payroll record not found."));
        if (record.getStatus() == PayrollStatus.PAID) {
            throw new IllegalStateException("This payroll is already marked as paid.");
        }
        record.setStatus(PayrollStatus.PAID);
        record.setPaidDate(LocalDate.now());
        payrollRepository.save(record);
    }

    // Counts present / absent days of the month, works out which absences are covered by approved leave,
    // and recomputes the deduction and net pay.
    private void fill(PayrollRecord record, Employee employee, YearMonth month) {
        List<AttendanceRecord> attendance = attendanceRepository.findByEmployeeIdAndAttendanceDateBetween(
                employee.getId(), month.atDay(1), month.atEndOfMonth());
        List<LeaveRequest> approvedLeave =
                leaveRepository.findByEmployeeIdAndStatus(employee.getId(), LeaveStatus.APPROVED);

        int present = 0;
        int absent = 0;
        int excused = 0;
        for (AttendanceRecord day : attendance) {
            if (day.getStatus() == AttendanceStatus.PRESENT) {
                present++;
            } else {
                absent++;
                LocalDate date = day.getAttendanceDate();
                boolean covered = approvedLeave.stream()
                        .anyMatch(l -> !date.isBefore(l.getStartDate()) && !date.isAfter(l.getEndDate()));
                if (covered) {
                    excused++;
                }
            }
        }

        int workingDays = PayrollCalculator.workingDays(month);
        record.setWorkingDays(workingDays);
        record.setPresentDays(present);
        record.setAbsentDays(absent);
        record.setExcusedDays(excused);
        record.setBasicSalary(employee.getSalary().setScale(2, RoundingMode.HALF_UP));
        record.setAbsentDeduction(PayrollCalculator.absentDeduction(employee.getSalary(), workingDays, absent - excused));
        record.recalculateNet();
    }
}
