package com.javabank.service;

import com.javabank.exception.DatabaseException;
import com.javabank.repository.AccountRepositoryInterface;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/** Generates unique 10-digit fictional account numbers (re-rolls on the rare collision). */
@Component
public class AccountNumberGenerator {
    private static final int MAX_ATTEMPTS = 20;
    private final SecureRandom random = new SecureRandom();
    private final AccountRepositoryInterface repository;

    public AccountNumberGenerator(AccountRepositoryInterface repository) {
        this.repository = repository;
    }

    public String next() {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            long n = 1_000_000_000L + (long) (random.nextDouble() * 9_000_000_000L);
            String candidate = Long.toString(n);
            if (!repository.existsByAccountNumber(candidate)) return candidate;
        }
        throw new DatabaseException("Could not generate a unique account number. Please try again.");
    }
}
