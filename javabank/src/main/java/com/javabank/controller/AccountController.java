package com.javabank.controller;

import com.javabank.model.BankAccount;
import com.javabank.service.BankService;
import com.javabank.service.TransactionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** "My Accounts": browse, search and view accounts (read-only). */
@Controller
public class AccountController {
    private final BankService bank;
    private final TransactionService transactions;

    public AccountController(BankService bank, TransactionService transactions) {
        this.bank = bank;
        this.transactions = transactions;
    }

    @GetMapping("/accounts")
    public String list(@RequestParam(required = false, defaultValue = "") String q, Model model) {
        model.addAttribute("accounts", bank.searchAccounts(q));
        model.addAttribute("q", q);
        return "accounts/list";
    }

    @GetMapping("/accounts/{id}")
    public String view(@PathVariable Long id, Model model) {
        BankAccount account = bank.getAccount(id);
        model.addAttribute("account", account);
        model.addAttribute("recent", transactions
                .searchTransactions(null, account.getAccountNumber(), null, null, true)
                .stream().limit(10).toList());
        return "accounts/view";
    }
}
