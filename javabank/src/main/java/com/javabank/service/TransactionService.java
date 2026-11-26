package com.javabank.service;

import com.javabank.exception.AccountNotFoundException;
import com.javabank.exception.DatabaseException;
import com.javabank.exception.InvalidTransferException;
import com.javabank.model.*;
import com.javabank.repository.AccountRepositoryInterface;
import com.javabank.repository.TransactionRepositoryInterface;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Deposits, withdrawals and transfers.
 * Every operation runs inside ONE database transaction: the balance update(s) and the
 * transaction record(s) are committed together, or rolled back together if anything fails.
 * The business rules themselves live in BankAccount and its subclasses (polymorphism).
 */
@Service
public class TransactionService {

    @FunctionalInterface
    private interface TxWork<T> { T run(Connection con); }

    private final DataSource dataSource;
    private final AccountRepositoryInterface accounts;
    private final TransactionRepositoryInterface transactions;
    private final ReferenceNumberGenerator references;

    public TransactionService(DataSource dataSource, AccountRepositoryInterface accounts,
                              TransactionRepositoryInterface transactions, ReferenceNumberGenerator references) {
        this.dataSource = dataSource;
        this.accounts = accounts;
        this.transactions = transactions;
        this.references = references;
    }

    public Transaction deposit(Long accountId, BigDecimal amount) {
        return inTransaction(con -> {
            BankAccount account = load(con, accountId);
            account.deposit(amount);                                   // validates amount + status
            accounts.updateBalance(con, account);
            return transactions.save(con, ledgerRow(account, TransactionType.DEPOSIT, amount,
                    "Cash deposit", null, references.next("DEP")));
        });
    }

    public Transaction withdraw(Long accountId, BigDecimal amount) {
        return inTransaction(con -> {
            BankAccount account = load(con, accountId);
            account.withdraw(amount);                                  // account-specific rules apply
            accounts.updateBalance(con, account);
            return transactions.save(con, ledgerRow(account, TransactionType.WITHDRAWAL, amount,
                    "Cash withdrawal", null, references.next("WDR")));
        });
    }

    public TransferReceipt transfer(Long sourceId, Long destinationId, BigDecimal amount) {
        if (sourceId == null || destinationId == null)
            throw new AccountNotFoundException("Please select both a source and a destination account.");
        if (sourceId.equals(destinationId))
            throw new InvalidTransferException("You cannot transfer money to the same account.");

        return inTransaction(con -> {
            BankAccount source = load(con, sourceId);
            BankAccount destination = load(con, destinationId);

            source.withdraw(amount);        // active, amount, limit, minimum balance
            destination.deposit(amount);    // active, amount

            String ref = references.next("TRF");
            accounts.updateBalance(con, source);
            accounts.updateBalance(con, destination);
            Transaction sent = transactions.save(con, ledgerRow(source, TransactionType.TRANSFER_SENT, amount,
                    "Transfer to " + destination.getAccountNumber(), destination.getAccountId(), ref));
            Transaction received = transactions.save(con, ledgerRow(destination, TransactionType.TRANSFER_RECEIVED,
                    amount, "Transfer from " + source.getAccountNumber(), source.getAccountId(), ref));
            return new TransferReceipt(ref, sent, received);
        });
    }

    // ---------- read side (used by history, receipts and the dashboard) ----------
    public List<Transaction> searchTransactions(String reference, String accountNumber, TransactionType type,
                                                LocalDate date, boolean newestFirst) {
        return transactions.search(reference, accountNumber, type, date, newestFirst);
    }

    public List<Transaction> getByReference(String reference) {
        return transactions.findByReference(reference);
    }

    public Transaction getTransaction(Long id) {
        return transactions.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Transaction not found."));
    }

    public List<Transaction> getRecent(int limit) {
        return transactions.findRecent(limit);
    }

    // ---------- helpers ----------
    private BankAccount load(Connection con, Long accountId) {
        if (accountId == null) throw new AccountNotFoundException("Please select an account.");
        return accounts.findById(con, accountId)
                .orElseThrow(() -> new AccountNotFoundException("The selected account does not exist."));
    }

    /** Called AFTER the account object was mutated, so getBalance() is the new balance. */
    private Transaction ledgerRow(BankAccount account, TransactionType type, BigDecimal amount,
                                  String description, Long relatedAccountId, String reference) {
        return new Transaction(null, reference, account.getAccountId(), account.getAccountNumber(), type,
                amount.setScale(2, RoundingMode.HALF_UP), account.getBalance(), TransactionStatus.COMPLETED,
                description, relatedAccountId, LocalDateTime.now());
    }

    /** Commit on success; roll back and rethrow on ANY failure (business rule or database). */
    private <T> T inTransaction(TxWork<T> work) {
        try (Connection con = dataSource.getConnection()) {
            con.setAutoCommit(false);
            try {
                T result = work.run(con);
                con.commit();
                return result;
            } catch (RuntimeException e) {
                rollbackQuietly(con);
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("The transaction could not be completed. Nothing was changed.", e);
        }
    }

    private static void rollbackQuietly(Connection con) {
        try { con.rollback(); } catch (SQLException ignored) { /* original exception is more useful */ }
    }
}
