package com.javabank.repository;

import com.javabank.model.BankAccount;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/** Contract for account persistence (ABSTRACTION: services depend on this, not on JDBC). */
public interface AccountRepositoryInterface {
    BankAccount save(BankAccount account);                       // insert customer + account
    void updateCustomer(BankAccount account);                    // edit permitted contact info
    void updateStatus(Long accountId, String status);
    void updateBalance(Connection tx, BankAccount account);      // runs inside caller's DB transaction
    Optional<BankAccount> findById(Long accountId);
    Optional<BankAccount> findById(Connection tx, Long accountId);
    Optional<BankAccount> findByAccountNumber(String accountNumber);
    List<BankAccount> findAll();
    List<BankAccount> search(String keyword);                    // account number or holder name
    boolean existsByAccountNumber(String accountNumber);
}
