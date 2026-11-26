package com.javabank.repository;

import com.javabank.model.Transaction;
import com.javabank.model.TransactionType;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Contract for transaction persistence. */
public interface TransactionRepositoryInterface {
    Transaction save(Connection tx, Transaction transaction);    // inside caller's DB transaction
    Optional<Transaction> findById(Long id);
    List<Transaction> findByReference(String referenceNumber);   // a transfer has two rows per reference
    List<Transaction> search(String reference, String accountNumber, TransactionType type,
                             LocalDate date, boolean newestFirst);
    List<Transaction> findRecent(int limit);
}
