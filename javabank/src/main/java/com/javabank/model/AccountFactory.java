package com.javabank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Factory that returns the right BankAccount subclass for an AccountType.
 * Callers only ever hold a BankAccount reference (POLYMORPHISM).
 */
public final class AccountFactory {
    private AccountFactory() { }

    public static BankAccount create(AccountType type, Long id, String accountNumber, Customer customer,
                                     BigDecimal balance, AccountStatus status, LocalDateTime createdAt) {
        if (type == null) throw new IllegalArgumentException("Please choose an account type.");
        return switch (type) {
            case SAVINGS  -> new SavingsAccount(id, accountNumber, customer, balance, status, createdAt);
            case CHECKING -> new CheckingAccount(id, accountNumber, customer, balance, status, createdAt);
        };
    }
}
