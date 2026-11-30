package com.healthcare.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    /**
     * Renders the login page.
     *
     * @param mode optional query parameter. When "signin", hides the patient-registration tab
     *             so that doctor and admin portal links open a sign-in-only view.
     *             The registration API (/api/users) always hard-codes ROLE_PATIENT server-side,
     *             so hiding the tab is a UX convenience, not a security boundary.
     */
    @GetMapping("/login")
    public String login(@RequestParam(required = false) String mode, Model model) {
        // signInOnly=true when explicitly requested — used by Doctor and Admin portal buttons.
        // Never trust a "role" parameter; role assignment is server-side only.
        boolean signInOnly = "signin".equalsIgnoreCase(mode);
        model.addAttribute("signInOnly", signInOnly);
        return "login";
    }
}