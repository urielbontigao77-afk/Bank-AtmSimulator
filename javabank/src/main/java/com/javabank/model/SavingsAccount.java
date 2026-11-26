package com.javabank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Savings rules: must keep a minimum balance and has a lower per-withdrawal limit. */
public class SavingsAccount extends BankAccount {
    public static final BigDecimal MIN_BALANCE = new BigDecimal("500.00");
    public static final BigDecimal WITHDRAWAL_LIMIT = new BigDecimal("25000.00");

    public SavingsAccount(Long id, String number, Customer customer, BigDecimal balance,
                          AccountStatus status, LocalDateTime createdAt) {
        super(id, number, customer, balance, status, createdAt);
    }

    @Override public AccountType getAccountType() { return AccountType.SAVINGS; }
    @Override public BigDecimal getMinimumBalance() { return MIN_BALANCE; }
    @Override public BigDecimal getWithdrawalLimit() { return WITHDRAWAL_LIMIT; }
    @Override public String getRulesDescription() {
        return "Minimum balance " + MIN_BALANCE + "; max withdrawal " + WITHDRAWAL_LIMIT + " per transaction.";
    }
}
