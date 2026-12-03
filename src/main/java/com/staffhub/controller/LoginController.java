package com.staffhub.controller;

import com.staffhub.config.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Controller
public class LoginController {

    private final String adminUsername;
    private final String adminPassword;

    public LoginController(@Value("${staffhub.admin.username}") String adminUsername,
                           @Value("${staffhub.admin.password}") String adminPassword) {
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (Boolean.TRUE.equals(session.getAttribute(AuthInterceptor.SESSION_KEY))) {
            return "redirect:/";
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam(defaultValue = "") String username,
                        @RequestParam(defaultValue = "") String password,
                        HttpServletRequest request,
                        Model model) {
        if (same(username.trim(), adminUsername) && same(password, adminPassword)) {
            HttpSession old = request.getSession(false);
            if (old != null) {
                old.invalidate(); // fresh session after login
            }
            request.getSession(true).setAttribute(AuthInterceptor.SESSION_KEY, Boolean.TRUE);
            return "redirect:/";
        }
        model.addAttribute("error", "Incorrect username or password.");
        model.addAttribute("username", username);
        return "login";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
