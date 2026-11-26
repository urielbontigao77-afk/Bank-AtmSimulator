package com.javabank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Checking rules: no minimum balance (cannot go negative) and a higher withdrawal limit. */
public class CheckingAccount extends BankAccount {
    public static final BigDecimal MIN_BALANCE = new BigDecimal("0.00");
    public static final BigDecimal WITHDRAWAL_LIMIT = new BigDecimal("50000.00");

    public CheckingAccount(Long id, String number, Customer customer, BigDecimal balance,
                           AccountStatus status, LocalDateTime createdAt) {
        super(id, number, customer, balance, status, createdAt);
    }

    @Override public AccountType getAccountType() { return AccountType.CHECKING; }
    @Override public BigDecimal getMinimumBalance() { return MIN_BALANCE; }
    @Override public BigDecimal getWithdrawalLimit() { return WITHDRAWAL_LIMIT; }
    @Override public String getRulesDescription() {
        return "No minimum balance; max withdrawal " + WITHDRAWAL_LIMIT + " per transaction.";
    }
}
