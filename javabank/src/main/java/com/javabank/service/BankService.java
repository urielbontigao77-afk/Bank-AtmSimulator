package com.javabank.service;

import com.javabank.exception.AccountNotFoundException;
import com.javabank.model.*;
import com.javabank.repository.AccountRepositoryInterface;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Account creation and management. Contains no SQL (repository) and no HTML (controller).
 * Validation of customer data happens inside Customer; the balance is never editable here.
 */
@Service
public class BankService {
    private final AccountRepositoryInterface accounts;
    private final AccountNumberGenerator numberGenerator;

    public BankService(AccountRepositoryInterface accounts, AccountNumberGenerator numberGenerator) {
        this.accounts = accounts;
        this.numberGenerator = numberGenerator;
    }

    /** Creates a new ACTIVE account with a zero balance. Throws IllegalArgumentException on bad input. */
    public BankAccount createAccount(String fullName, String email, String phone, String address, AccountType type) {
        Customer customer = new Customer(fullName, email, phone, address);   // validates
        BankAccount account = AccountFactory.create(type, null, numberGenerator.next(), customer,
                BigDecimal.ZERO, AccountStatus.ACTIVE, LocalDateTime.now());
        return accounts.save(account);
    }

    public BankAccount getAccount(Long accountId) {
        return accounts.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found."));
    }

    public BankAccount getAccountByNumber(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber == null ? "" : accountNumber.trim())
                .orElseThrow(() -> new AccountNotFoundException("Account " + accountNumber + " was not found."));
    }

    public List<BankAccount> listAccounts() {
        return accounts.findAll();
    }

    /** Blank keyword returns every account; otherwise matches account number or holder name. */
    public List<BankAccount> searchAccounts(String keyword) {
        if (keyword == null || keyword.isBlank()) return accounts.findAll();
        return accounts.search(keyword);
    }

    /** Only contact information is editable; account number, type and balance are not. */
    public BankAccount updateContactInfo(Long accountId, String fullName, String email, String phone, String address) {
        BankAccount account = getAccount(accountId);
        Customer c = account.getCustomer();
        c.setFullName(fullName);
        c.setEmail(email);
        c.setPhone(phone);
        c.setAddress(address);
        accounts.updateCustomer(account);
        return account;
    }

    public void deactivateAccount(Long accountId) {
        BankAccount account = getAccount(accountId);
        account.deactivate();
        accounts.updateStatus(accountId, account.getStatus().name());
    }

    public void reactivateAccount(Long accountId) {
        BankAccount account = getAccount(accountId);
        account.activate();
        accounts.updateStatus(accountId, account.getStatus().name());
    }
}
