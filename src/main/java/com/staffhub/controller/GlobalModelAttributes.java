package com.staffhub.controller;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Adds values that every page needs (today's date shown in the top bar).
@ControllerAdvice
public class GlobalModelAttributes {

    @ModelAttribute("todayText")
    public String todayText() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", Locale.ENGLISH));
    }
}
