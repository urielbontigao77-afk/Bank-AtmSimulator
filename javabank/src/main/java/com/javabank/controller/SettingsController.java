package com.javabank.controller;

import com.javabank.model.CheckingAccount;
import com.javabank.model.SavingsAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Read-only system information and the account rules currently in force. */
@Controller
public class SettingsController {
    private final String dbUrl;

    public SettingsController(@Value("${javabank.db.url}") String dbUrl) { this.dbUrl = dbUrl; }

    @GetMapping("/settings")
    public String settings(Model model) {
        model.addAttribute("savingsMin", SavingsAccount.MIN_BALANCE);
        model.addAttribute("savingsLimit", SavingsAccount.WITHDRAWAL_LIMIT);
        model.addAttribute("checkingMin", CheckingAccount.MIN_BALANCE);
        model.addAttribute("checkingLimit", CheckingAccount.WITHDRAWAL_LIMIT);
        model.addAttribute("javaVersion", System.getProperty("java.version"));
        model.addAttribute("dbUrl", dbUrl);
        return "settings";
    }
}
