package com.javabank.controller;

import com.javabank.exception.AccountNotFoundException;
import com.javabank.exception.BankException;
import com.javabank.exception.InvalidAmountException;
import com.javabank.model.*;
import com.javabank.service.BankService;
import com.javabank.service.TransactionService;
import com.javabank.service.TransferReceipt;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Deposit, withdraw, transfer, history and receipts. Business rules live in the services/models. */
@Controller
public class TransactionController {
    private final BankService bank;
    private final TransactionService transactions;

    public TransactionController(BankService bank, TransactionService transactions) {
        this.bank = bank;
        this.transactions = transactions;
    }

    // ---------------- deposit ----------------
    @GetMapping("/deposit")
    public String depositForm(@RequestParam(required = false) Long accountId, Model model) {
        return cashForm("deposit", accountId, model);
    }

    @PostMapping("/deposit")
    public String deposit(@RequestParam(required = false) Long accountId,
                          @RequestParam(defaultValue = "") String amount, RedirectAttributes ra) {
        try {
            Transaction t = transactions.deposit(accountId, parseAmount(amount));
            ra.addFlashAttribute("success", "Deposit successful.");
            return "redirect:/receipt/" + t.getReferenceNumber();
        } catch (BankException | IllegalArgumentException e) {
            return retry("/deposit", accountId, amount, e, ra);
        }
    }

    // ---------------- withdraw ----------------
    @GetMapping("/withdraw")
    public String withdrawForm(@RequestParam(required = false) Long accountId, Model model) {
        return cashForm("withdraw", accountId, model);
    }

    @PostMapping("/withdraw")
    public String withdraw(@RequestParam(required = false) Long accountId,
                           @RequestParam(defaultValue = "") String amount, RedirectAttributes ra) {
        try {
            Transaction t = transactions.withdraw(accountId, parseAmount(amount));
            ra.addFlashAttribute("success", "Withdrawal successful. Please take your receipt.");
            return "redirect:/receipt/" + t.getReferenceNumber();
        } catch (BankException | IllegalArgumentException e) {
            return retry("/withdraw", accountId, amount, e, ra);
        }
    }

    // ---------------- transfer ----------------
    @GetMapping("/transfer")
    public String transferForm(@RequestParam(required = false) Long accountId, Model model) {
        model.addAttribute("accounts", activeAccounts());
        model.addAttribute("sourceId", accountId);
        return "transfer";
    }

    @PostMapping("/transfer")
    public String transfer(@RequestParam(required = false) Long sourceId,
                           @RequestParam(required = false) Long destinationId,
                           @RequestParam(defaultValue = "") String amount, RedirectAttributes ra) {
        try {
            TransferReceipt receipt = transactions.transfer(sourceId, destinationId, parseAmount(amount));
            ra.addFlashAttribute("success", "Transfer successful.");
            return "redirect:/receipt/" + receipt.referenceNumber();
        } catch (BankException | IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            ra.addFlashAttribute("keepAmount", amount);
            ra.addFlashAttribute("keepSource", sourceId);
            ra.addFlashAttribute("keepDestination", destinationId);
            return "redirect:/transfer";
        }
    }

    // ---------------- history & receipts ----------------
    @GetMapping("/history")
    public String history(@RequestParam(required = false, defaultValue = "") String ref,
                          @RequestParam(required = false, defaultValue = "") String account,
                          @RequestParam(required = false, defaultValue = "") String type,
                          @RequestParam(required = false, defaultValue = "") String date,
                          @RequestParam(required = false, defaultValue = "newest") String sort,
                          Model model) {
        TransactionType typeFilter = null;
        if (!type.isBlank()) {
            try { typeFilter = TransactionType.valueOf(type); } catch (IllegalArgumentException ignored) { }
        }
        LocalDate dateFilter = null;
        if (!date.isBlank()) {
            try { dateFilter = LocalDate.parse(date); }
            catch (DateTimeParseException e) { model.addAttribute("warning", "That date was not valid and was ignored."); }
        }
        model.addAttribute("rows", transactions.searchTransactions(ref, account, typeFilter, dateFilter,
                !"oldest".equals(sort)));
        model.addAttribute("types", TransactionType.values());
        model.addAttribute("ref", ref);
        model.addAttribute("account", account);
        model.addAttribute("type", type);
        model.addAttribute("date", date);
        model.addAttribute("sort", sort);
        return "history";
    }

    @GetMapping("/receipt/{reference:[A-Za-z0-9-]+}")
    public String receipt(@PathVariable String reference, Model model) {
        List<Transaction> rows = transactions.getByReference(reference);
        if (rows.isEmpty()) throw new AccountNotFoundException("That receipt could not be found.");
        model.addAttribute("rows", rows);
        model.addAttribute("first", rows.get(0));
        model.addAttribute("reference", reference);
        return "receipt";
    }

    // ---------------- helpers ----------------
    private String cashForm(String mode, Long accountId, Model model) {
        model.addAttribute("mode", mode);
        model.addAttribute("accounts", activeAccounts());
        model.addAttribute("selectedId", accountId);
        return "cash";
    }

    private List<BankAccount> activeAccounts() {
        return bank.listAccounts().stream().filter(BankAccount::isActive).toList();
    }

    private String retry(String path, Long accountId, String amount, Exception e, RedirectAttributes ra) {
        ra.addFlashAttribute("error", e.getMessage());
        ra.addFlashAttribute("keepAmount", amount);
        ra.addFlashAttribute("keepAccount", accountId);
        return "redirect:" + path;
    }

    private static BigDecimal parseAmount(String text) {
        try {
            return new BigDecimal(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new InvalidAmountException("Please enter a valid amount, for example 1500.00.");
        }
    }
}
