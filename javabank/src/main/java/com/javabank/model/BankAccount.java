package com.javabank.model;

import com.javabank.exception.InactiveAccountException;
import com.javabank.exception.InsufficientFundsException;
import com.javabank.exception.InvalidAmountException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * ABSTRACTION: shared state and balance operations for every account.
 * Subclasses supply account-specific rules (POLYMORPHISM).
 * Balance can only change through deposit()/withdraw(), never via a setter.
 */
public abstract class BankAccount {
    private Long accountId;
    private final String accountNumber;
    private final Customer customer;
    private BigDecimal balance;
    private AccountStatus status;
    private final LocalDateTime createdAt;

    protected BankAccount(Long accountId, String accountNumber, Customer customer,
                          BigDecimal balance, AccountStatus status, LocalDateTime createdAt) {
        if (accountNumber == null || accountNumber.isBlank())
            throw new IllegalArgumentException("Account number is required.");
        if (customer == null)
            throw new IllegalArgumentException("A customer is required.");
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.customer = customer;
        this.balance = (balance == null ? BigDecimal.ZERO : balance).setScale(2, RoundingMode.HALF_UP);
        this.status = status == null ? AccountStatus.ACTIVE : status;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    // ---- abstract, account-specific behaviour ----
    public abstract AccountType getAccountType();
    /** Lowest balance allowed after a withdrawal. */
    public abstract BigDecimal getMinimumBalance();
    /** Largest single withdrawal permitted. */
    public abstract BigDecimal getWithdrawalLimit();
    /** Human-readable summary of the account rules (shown in the UI). */
    public abstract String getRulesDescription();

    // ---- shared behaviour ----
    public void deposit(BigDecimal amount) {
        requireActive();
        requirePositive(amount);
        balance = balance.add(normalize(amount));
    }

    /** Shared checks first, then the subclass-specific rules via the abstract getters. */
    public void withdraw(BigDecimal amount) {
        requireActive();
        requirePositive(amount);
        BigDecimal value = normalize(amount);
        if (value.compareTo(getWithdrawalLimit()) > 0)
            throw new InvalidAmountException("The maximum withdrawal for a " + getAccountType().getLabel()
                    + " is " + getWithdrawalLimit() + " per transaction.");
        if (balance.subtract(value).compareTo(getMinimumBalance()) < 0)
            throw new InsufficientFundsException("Insufficient funds. A " + getAccountType().getLabel()
                    + " must keep a minimum balance of " + getMinimumBalance() + ".");
        balance = balance.subtract(value);
    }

    public boolean isActive() { return status == AccountStatus.ACTIVE; }
    public void activate() { status = AccountStatus.ACTIVE; }
    public void deactivate() { status = AccountStatus.INACTIVE; }

    private void requireActive() {
        if (!isActive()) throw new InactiveAccountException("Account " + accountNumber + " is inactive.");
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0)
            throw new InvalidAmountException("Amount must be greater than zero.");
        if (amount.stripTrailingZeros().scale() > 2)
            throw new InvalidAmountException("Amount can have at most 2 decimal places.");
    }

    private static BigDecimal normalize(BigDecimal amount) { return amount.setScale(2, RoundingMode.HALF_UP); }

    // ---- getters (no setter for balance on purpose) ----
    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public String getAccountNumber() { return accountNumber; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getBalance() { return balance; }
    public AccountStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return getAccountType() + "[" + accountNumber + ", " + customer.getFullName() + ", " + balance + "]";
    }
}
