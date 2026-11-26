package com.javabank.controller;

import com.javabank.exception.BankException;
import com.javabank.model.AccountType;
import com.javabank.model.BankAccount;
import com.javabank.service.BankService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** "Account Management": create, edit contact details, deactivate / reactivate. */
@Controller
@RequestMapping("/manage")
public class ManageController {
    private final BankService bank;

    public ManageController(BankService bank) { this.bank = bank; }

    @GetMapping
    public String list(@RequestParam(required = false, defaultValue = "") String q, Model model) {
        model.addAttribute("accounts", bank.searchAccounts(q));
        model.addAttribute("q", q);
        return "manage/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new AccountForm());
        model.addAttribute("edit", false);
        model.addAttribute("types", AccountType.values());
        return "manage/form";
    }

    @PostMapping("/new")
    public String create(@ModelAttribute("form") AccountForm form, Model model, RedirectAttributes ra) {
        try {
            BankAccount account = bank.createAccount(form.getFullName(), form.getEmail(), form.getPhone(),
                    form.getAddress(), parseType(form.getAccountType()));
            ra.addFlashAttribute("success", "Account " + account.getAccountNumber() + " was created for "
                    + account.getCustomer().getFullName() + ".");
            return "redirect:/accounts/" + account.getAccountId();
        } catch (IllegalArgumentException | BankException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("edit", false);
            model.addAttribute("types", AccountType.values());
            return "manage/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        BankAccount account = bank.getAccount(id);
        AccountForm form = new AccountForm();
        form.setFullName(account.getCustomer().getFullName());
        form.setEmail(account.getCustomer().getEmail());
        form.setPhone(account.getCustomer().getPhone());
        form.setAddress(account.getCustomer().getAddress() == null ? "" : account.getCustomer().getAddress());
        form.setAccountType(account.getAccountType().name());
        model.addAttribute("form", form);
        model.addAttribute("account", account);
        model.addAttribute("edit", true);
        model.addAttribute("types", AccountType.values());
        return "manage/form";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Long id, @ModelAttribute("form") AccountForm form,
                       Model model, RedirectAttributes ra) {
        try {
            bank.updateContactInfo(id, form.getFullName(), form.getEmail(), form.getPhone(), form.getAddress());
            ra.addFlashAttribute("success", "Account details were updated.");
            return "redirect:/accounts/" + id;
        } catch (IllegalArgumentException | BankException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("account", bank.getAccount(id));
            model.addAttribute("edit", true);
            model.addAttribute("types", AccountType.values());
            return "manage/form";
        }
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes ra) {
        bank.deactivateAccount(id);
        ra.addFlashAttribute("warning", "The account was deactivated. It can no longer be used for transactions.");
        return "redirect:/manage";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes ra) {
        bank.reactivateAccount(id);
        ra.addFlashAttribute("success", "The account was reactivated.");
        return "redirect:/manage";
    }

    private static AccountType parseType(String value) {
        try {
            return AccountType.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Please choose an account type.");
        }
    }
}
