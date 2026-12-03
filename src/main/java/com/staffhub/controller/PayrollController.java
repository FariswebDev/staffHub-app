package com.staffhub.controller;

import com.staffhub.entity.PayrollRecord;
import com.staffhub.entity.PayrollStatus;
import com.staffhub.service.PayrollService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

@Controller
@RequestMapping("/payroll")
public class PayrollController {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @GetMapping
    public String index(@RequestParam(required = false) String month, Model model) {
        YearMonth ym = parseMonth(month);
        List<PayrollRecord> records = payrollService.forMonth(ym);

        model.addAttribute("month", ym.toString());
        model.addAttribute("monthLabel", ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));
        model.addAttribute("records", records);
        model.addAttribute("totalNet", sum(records, PayrollRecord::getNetPay));
        model.addAttribute("totalDeductions", sum(records, PayrollRecord::getTotalDeductions));
        model.addAttribute("totalBonus", sum(records, PayrollRecord::getBonus));
        long paid = records.stream().filter(r -> r.getStatus() == PayrollStatus.PAID).count();
        model.addAttribute("paidCount", paid);
        model.addAttribute("pendingCount", records.size() - paid);
        return "payroll/index";
    }

    @PostMapping("/generate")
    public String generate(@RequestParam(required = false) String month, RedirectAttributes redirect) {
        YearMonth ym = parseMonth(month);
        if (ym.isAfter(YearMonth.now())) {
            redirect.addFlashAttribute("error", "Payroll cannot be generated for a future month.");
        } else {
            try {
                int created = payrollService.generate(ym);
                redirect.addFlashAttribute("success", created == 0
                        ? "Payroll for this month already exists for every active employee."
                        : "Payroll generated for " + created + " employee(s).");
            } catch (DataIntegrityViolationException ex) {
                redirect.addFlashAttribute("error", "Payroll could not be generated. Please try again.");
            }
        }
        redirect.addAttribute("month", ym.toString());
        return "redirect:/payroll";
    }

    @PostMapping("/recalculate")
    public String recalculate(@RequestParam(required = false) String month, RedirectAttributes redirect) {
        YearMonth ym = parseMonth(month);
        int count = payrollService.recalculatePending(ym);
        redirect.addFlashAttribute("success", count == 0
                ? "There are no pending records to recalculate."
                : "Recalculated " + count + " pending record(s) from the latest salary and attendance.");
        redirect.addAttribute("month", ym.toString());
        return "redirect:/payroll";
    }

    @GetMapping("/{id}")
    public String payslip(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<PayrollRecord> record = payrollService.find(id);
        if (record.isEmpty()) {
            redirect.addFlashAttribute("error", "Payroll record not found.");
            return "redirect:/payroll";
        }
        model.addAttribute("record", record.get());
        return "payroll/payslip";
    }

    @GetMapping("/{id}/adjust")
    public String adjustForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<PayrollRecord> record = payrollService.find(id);
        if (record.isEmpty()) {
            redirect.addFlashAttribute("error", "Payroll record not found.");
            return "redirect:/payroll";
        }
        if (record.get().getStatus() == PayrollStatus.PAID) {
            redirect.addFlashAttribute("error", "This payroll is already paid and cannot be changed.");
            redirect.addAttribute("month", record.get().getMonthKey());
            return "redirect:/payroll";
        }
        fillAdjustForm(model, record.get(), record.get().getBonus().toPlainString(),
                record.get().getOtherDeduction().toPlainString(), new HashMap<>());
        return "payroll/adjust";
    }

    @PostMapping("/{id}/adjust")
    public String adjust(@PathVariable Long id,
                         @RequestParam(defaultValue = "") String bonus,
                         @RequestParam(defaultValue = "") String otherDeduction,
                         Model model,
                         RedirectAttributes redirect) {
        Optional<PayrollRecord> record = payrollService.find(id);
        if (record.isEmpty()) {
            redirect.addFlashAttribute("error", "Payroll record not found.");
            return "redirect:/payroll";
        }

        Map<String, String> errors = new HashMap<>();
        BigDecimal bonusValue = parseMoney(bonus, "bonus", errors);
        BigDecimal otherValue = parseMoney(otherDeduction, "otherDeduction", errors);
        if (!errors.isEmpty()) {
            fillAdjustForm(model, record.get(), bonus, otherDeduction, errors);
            return "payroll/adjust";
        }
        try {
            payrollService.adjust(id, bonusValue, otherValue);
            redirect.addFlashAttribute("success", "Payroll updated.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        redirect.addAttribute("month", record.get().getMonthKey());
        return "redirect:/payroll";
    }

    @PostMapping("/{id}/pay")
    public String pay(@PathVariable Long id, RedirectAttributes redirect) {
        Optional<PayrollRecord> record = payrollService.find(id);
        try {
            payrollService.markPaid(id);
            redirect.addFlashAttribute("success", "Marked as paid.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        record.ifPresent(r -> redirect.addAttribute("month", r.getMonthKey()));
        return "redirect:/payroll";
    }

    private void fillAdjustForm(Model model, PayrollRecord record, String bonus, String otherDeduction,
                                Map<String, String> errors) {
        model.addAttribute("record", record);
        model.addAttribute("bonus", bonus);
        model.addAttribute("otherDeduction", otherDeduction);
        model.addAttribute("errors", errors);
    }

    // Empty means 0. Anything else must be a number from 0 to 9,999,999,999.99 with at most 2 decimals.
    private static BigDecimal parseMoney(String text, String field, Map<String, String> errors) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal amount = new BigDecimal(value);
            if (amount.signum() < 0) {
                errors.put(field, "Cannot be negative");
            } else if (amount.compareTo(MAX_AMOUNT) > 0) {
                errors.put(field, "That amount is too large");
            } else if (amount.stripTrailingZeros().scale() > 2) {
                errors.put(field, "Use at most 2 decimal places");
            } else {
                return amount;
            }
        } catch (NumberFormatException ex) {
            errors.put(field, "Enter a valid number");
        }
        return BigDecimal.ZERO;
    }

    private static YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException ex) {
            return YearMonth.now();
        }
    }

    private static BigDecimal sum(List<PayrollRecord> records, Function<PayrollRecord, BigDecimal> value) {
        return records.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
