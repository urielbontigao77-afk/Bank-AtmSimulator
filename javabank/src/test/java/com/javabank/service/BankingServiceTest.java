package com.javabank.service;

import com.javabank.exception.*;
import com.javabank.model.*;
import com.javabank.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests: real services + real repositories + a real SQLite file in a temp folder.
 * No Spring context is started, so these run quickly. Every test starts with an empty database.
 */
class BankingServiceTest {

    @TempDir Path dir;

    DataSource ds;
    AccountRepository accounts;
    TransactionRepository txRepo;
    BankService bank;
    TransactionService tx;
    ReportService reports;

    @BeforeEach
    void setUp() {
        build();
    }

    /** Builds the whole object graph over the same DB file (calling it again simulates an app restart). */
    private void build() {
        SQLiteConfig cfg = new SQLiteConfig();
        cfg.enforceForeignKeys(true);
        cfg.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        SQLiteDataSource d = new SQLiteDataSource(cfg);
        d.setUrl("jdbc:sqlite:" + dir.resolve("test.db").toAbsolutePath());
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(d);
        ds = d;
        accounts = new AccountRepository(ds);
        txRepo = new TransactionRepository(ds);
        bank = new BankService(accounts, new AccountNumberGenerator(accounts));
        tx = new TransactionService(ds, accounts, txRepo, new ReferenceNumberGenerator());
        reports = new ReportService(new ReportRepository(ds), accounts, txRepo);
    }

    // ---------- helpers ----------
    private BankAccount newAccount(String name, AccountType type) {
        String email = name.toLowerCase().replace(" ", ".") + "@example.com";
        return bank.createAccount(name, email, "0917 000 0000", "Quezon City", type);
    }

    private BigDecimal balanceOf(BankAccount a) { return bank.getAccount(a.getAccountId()).getBalance(); }

    private static BigDecimal money(String v) { return new BigDecimal(v); }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected).setScale(2), actual.setScale(2));
    }

    private long count(String table) {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new AssertionError(e);
        }
    }

    // ---------- account creation ----------
    @Test
    void createAccountGeneratesUniqueNumberAndStartsActiveWithZeroBalance() {
        BankAccount a = newAccount("Ana Reyes", AccountType.SAVINGS);
        BankAccount b = newAccount("Ben Cruz", AccountType.CHECKING);

        assertNotNull(a.getAccountId());
        assertTrue(a.getAccountNumber().matches("\\d{10}"));
        assertNotEquals(a.getAccountNumber(), b.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, a.getStatus());
        assertMoney("0.00", a.getBalance());
        assertEquals(AccountType.CHECKING, bank.getAccount(b.getAccountId()).getAccountType());
    }

    @Test
    void createAccountRejectsInvalidInputAndSavesNothing() {
        assertThrows(IllegalArgumentException.class,
                () -> bank.createAccount("A", "a@b.co", "0917 000 0000", null, AccountType.SAVINGS));
        assertThrows(IllegalArgumentException.class,
                () -> bank.createAccount("Ana Reyes", "bad-email", "0917 000 0000", null, AccountType.SAVINGS));
        assertThrows(IllegalArgumentException.class,
                () -> bank.createAccount("Ana Reyes", "a@b.co", "0917 000 0000", null, null));
        assertEquals(0, count("accounts"));
    }

    @Test
    void duplicateAccountNumberIsRejectedAndRolledBack() {
        BankAccount a = newAccount("Ana Reyes", AccountType.SAVINGS);
        Customer other = new Customer("Ben Cruz", "ben@example.com", "0917 000 0001", null);
        BankAccount duplicate = AccountFactory.create(AccountType.CHECKING, null, a.getAccountNumber(), other,
                BigDecimal.ZERO, AccountStatus.ACTIVE, LocalDateTime.now());

        assertThrows(DuplicateAccountException.class, () -> accounts.save(duplicate));
        assertEquals(1, count("accounts"));
        assertEquals(1, count("customers"));       // the customer insert was rolled back too
    }

    @Test
    void searchFindsByNumberOrHolderAndEditCannotTouchBalance() {
        BankAccount a = newAccount("Ana Reyes", AccountType.SAVINGS);
        newAccount("Ben Cruz", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("700.00"));

        assertEquals(1, bank.searchAccounts("ana").size());
        assertEquals(1, bank.searchAccounts(a.getAccountNumber()).size());
        assertEquals(2, bank.searchAccounts("").size());

        bank.updateContactInfo(a.getAccountId(), "Ana R. Reyes", "ana2@example.com", "0917 111 1111", "Manila");
        BankAccount reloaded = bank.getAccount(a.getAccountId());
        assertEquals("Ana R. Reyes", reloaded.getCustomer().getFullName());
        assertMoney("700.00", reloaded.getBalance());
        assertEquals(a.getAccountNumber(), reloaded.getAccountNumber());
    }

    @Test
    void getUnknownAccountThrowsNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.getAccount(9999L));
        assertThrows(AccountNotFoundException.class, () -> bank.getAccountByNumber("0000000000"));
    }

    // ---------- deposit ----------
    @Test
    void depositUpdatesBalanceAndRecordsTransaction() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        Transaction t = tx.deposit(a.getAccountId(), money("1500.50"));

        assertMoney("1500.50", balanceOf(a));
        assertEquals(TransactionType.DEPOSIT, t.getType());
        assertEquals(TransactionStatus.COMPLETED, t.getStatus());
        assertTrue(t.getReferenceNumber().startsWith("DEP-"));
        assertMoney("1500.50", t.getBalanceAfter());

        List<Transaction> history = tx.searchTransactions(null, a.getAccountNumber(), null, null, true);
        assertEquals(1, history.size());
        assertEquals(t.getReferenceNumber(), history.get(0).getReferenceNumber());
        assertMoney("1500.50", history.get(0).getAmount());
    }

    @Test
    void invalidDepositChangesNothing() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        assertThrows(InvalidAmountException.class, () -> tx.deposit(a.getAccountId(), BigDecimal.ZERO));
        assertThrows(InvalidAmountException.class, () -> tx.deposit(a.getAccountId(), money("-5")));
        assertThrows(InvalidAmountException.class, () -> tx.deposit(a.getAccountId(), money("1.005")));
        assertMoney("0.00", balanceOf(a));
        assertEquals(0, count("transactions"));
    }

    @Test
    void depositToUnknownOrInactiveAccountFails() {
        assertThrows(AccountNotFoundException.class, () -> tx.deposit(9999L, money("10")));
        assertThrows(AccountNotFoundException.class, () -> tx.deposit(null, money("10")));
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        bank.deactivateAccount(a.getAccountId());
        assertThrows(InactiveAccountException.class, () -> tx.deposit(a.getAccountId(), money("10")));
        assertEquals(0, count("transactions"));
    }

    // ---------- withdrawal ----------
    @Test
    void withdrawalUpdatesBalanceAndRecordsTransaction() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("1000.00"));
        Transaction t = tx.withdraw(a.getAccountId(), money("250.75"));

        assertMoney("749.25", balanceOf(a));
        assertEquals(TransactionType.WITHDRAWAL, t.getType());
        assertTrue(t.getReferenceNumber().startsWith("WDR-"));
        assertMoney("749.25", t.getBalanceAfter());
        assertEquals(2, count("transactions"));
    }

    @Test
    void insufficientFundsLeavesBalanceAndHistoryUntouched() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("100.00"));
        assertThrows(InsufficientFundsException.class, () -> tx.withdraw(a.getAccountId(), money("100.01")));
        assertMoney("100.00", balanceOf(a));
        assertEquals(1, count("transactions"));
    }

    @Test
    void invalidWithdrawalAmountsAreRejected() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("100.00"));
        assertThrows(InvalidAmountException.class, () -> tx.withdraw(a.getAccountId(), BigDecimal.ZERO));
        assertThrows(InvalidAmountException.class, () -> tx.withdraw(a.getAccountId(), money("-1")));
        assertMoney("100.00", balanceOf(a));
    }

    @Test
    void savingsMinimumBalanceAppliesToWithdrawals() {
        BankAccount a = newAccount("Ana Reyes", AccountType.SAVINGS);
        tx.deposit(a.getAccountId(), money("1000.00"));
        assertThrows(InsufficientFundsException.class, () -> tx.withdraw(a.getAccountId(), money("600.00")));
        tx.withdraw(a.getAccountId(), money("500.00"));
        assertMoney("500.00", balanceOf(a));
    }

    // ---------- transfer ----------
    @Test
    void successfulTransferMovesMoneyAndWritesTwoRowsWithOneReference() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        BankAccount b = newAccount("Ben Cruz", AccountType.SAVINGS);
        tx.deposit(a.getAccountId(), money("1000.00"));

        TransferReceipt receipt = tx.transfer(a.getAccountId(), b.getAccountId(), money("250.25"));

        assertMoney("749.75", balanceOf(a));
        assertMoney("250.25", balanceOf(b));
        assertTrue(receipt.referenceNumber().startsWith("TRF-"));
        assertEquals(TransactionType.TRANSFER_SENT, receipt.sent().getType());
        assertEquals(TransactionType.TRANSFER_RECEIVED, receipt.received().getType());
        List<Transaction> rows = tx.getByReference(receipt.referenceNumber());
        assertEquals(2, rows.size());
        assertEquals(1, tx.searchTransactions(null, null, TransactionType.TRANSFER_SENT, null, true).size());
    }

    @Test
    void transferToSameAccountIsRejected() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("100.00"));
        assertThrows(InvalidTransferException.class,
                () -> tx.transfer(a.getAccountId(), a.getAccountId(), money("10.00")));
        assertMoney("100.00", balanceOf(a));
    }

    @Test
    void transferWithMissingAccountFails() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("100.00"));
        assertThrows(AccountNotFoundException.class, () -> tx.transfer(a.getAccountId(), 9999L, money("10")));
        assertThrows(AccountNotFoundException.class, () -> tx.transfer(a.getAccountId(), null, money("10")));
        assertThrows(AccountNotFoundException.class, () -> tx.transfer(9999L, a.getAccountId(), money("10")));
        assertMoney("100.00", balanceOf(a));
    }

    @Test
    void transferFailsOnInsufficientFundsInvalidAmountOrInactiveAccount() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        BankAccount b = newAccount("Ben Cruz", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("100.00"));
        tx.deposit(b.getAccountId(), money("50.00"));

        assertThrows(InsufficientFundsException.class, () -> tx.transfer(a.getAccountId(), b.getAccountId(), money("200")));
        assertThrows(InvalidAmountException.class, () -> tx.transfer(a.getAccountId(), b.getAccountId(), money("-1")));
        bank.deactivateAccount(b.getAccountId());
        assertThrows(InactiveAccountException.class, () -> tx.transfer(a.getAccountId(), b.getAccountId(), money("10")));

        assertMoney("100.00", balanceOf(a));
        assertMoney("50.00", balanceOf(b));
        assertEquals(2, count("transactions"));    // only the two setup deposits
    }

    /** Wraps the real repository but fails on the 2nd save, i.e. AFTER both balances were updated. */
    private static class FailingSecondSave implements TransactionRepositoryInterface {
        private final TransactionRepositoryInterface delegate;
        private int saves = 0;
        FailingSecondSave(TransactionRepositoryInterface delegate) { this.delegate = delegate; }
        @Override public Transaction save(Connection c, Transaction t) {
            if (++saves == 2) throw new DatabaseException("simulated failure");
            return delegate.save(c, t);
        }
        @Override public Optional<Transaction> findById(Long id) { return delegate.findById(id); }
        @Override public List<Transaction> findByReference(String r) { return delegate.findByReference(r); }
        @Override public List<Transaction> search(String r, String a, TransactionType t, LocalDate d, boolean n) {
            return delegate.search(r, a, t, d, n);
        }
        @Override public List<Transaction> findRecent(int limit) { return delegate.findRecent(limit); }
    }

    @Test
    void transferRollsBackEverythingWhenALaterStepFails() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        BankAccount b = newAccount("Ben Cruz", AccountType.CHECKING);
        tx.deposit(a.getAccountId(), money("1000.00"));

        TransactionService faulty = new TransactionService(ds, accounts, new FailingSecondSave(txRepo),
                new ReferenceNumberGenerator());

        assertThrows(DatabaseException.class, () -> faulty.transfer(a.getAccountId(), b.getAccountId(), money("300.00")));

        assertMoney("1000.00", balanceOf(a));      // source balance restored
        assertMoney("0.00", balanceOf(b));         // destination balance restored
        assertEquals(1, count("transactions"));    // the 'sent' row was rolled back; only the setup deposit remains
    }

    // ---------- persistence, history, reports ----------
    @Test
    void dataSurvivesAnApplicationRestart() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        BankAccount b = newAccount("Ben Cruz", AccountType.SAVINGS);
        tx.deposit(a.getAccountId(), money("800.00"));
        TransferReceipt r = tx.transfer(a.getAccountId(), b.getAccountId(), money("300.00"));

        build();   // new DataSource, repositories and services over the same file

        assertEquals(2, bank.listAccounts().size());
        assertMoney("500.00", bank.getAccountByNumber(a.getAccountNumber()).getBalance());
        assertMoney("300.00", bank.getAccountByNumber(b.getAccountNumber()).getBalance());
        assertEquals(2, tx.getByReference(r.referenceNumber()).size());
        assertEquals(3, count("transactions"));
    }

    @Test
    void historyFiltersByReferenceTypeAndSortOrder() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        Transaction d1 = tx.deposit(a.getAccountId(), money("100.00"));
        tx.deposit(a.getAccountId(), money("200.00"));
        tx.withdraw(a.getAccountId(), money("50.00"));

        assertEquals(1, tx.searchTransactions(d1.getReferenceNumber(), null, null, null, true).size());
        assertEquals(2, tx.searchTransactions(null, null, TransactionType.DEPOSIT, null, true).size());
        assertEquals(1, tx.searchTransactions(null, null, TransactionType.WITHDRAWAL, null, true).size());
        assertEquals(3, tx.searchTransactions(null, null, null, LocalDate.now(), true).size());
        assertEquals(0, tx.searchTransactions(null, null, null, LocalDate.now().minusDays(1), true).size());

        List<Transaction> newest = tx.searchTransactions(null, null, null, null, true);
        List<Transaction> oldest = tx.searchTransactions(null, null, null, null, false);
        assertEquals(newest.get(0).getTransactionId(), oldest.get(2).getTransactionId());
    }

    @Test
    void dashboardAndReportsUseStoredRecords() {
        BankAccount a = newAccount("Ana Reyes", AccountType.CHECKING);
        BankAccount b = newAccount("Ben Cruz", AccountType.SAVINGS);
        tx.deposit(a.getAccountId(), money("1000.00"));
        tx.withdraw(a.getAccountId(), money("100.00"));
        tx.transfer(a.getAccountId(), b.getAccountId(), money("200.00"));
        bank.deactivateAccount(b.getAccountId());

        DashboardStats s = reports.getDashboard();
        assertEquals(2, s.totalAccounts());
        assertEquals(1, s.activeAccounts());
        assertEquals(1, s.inactiveAccounts());
        assertMoney("900.00", s.totalBalance());
        assertMoney("1000.00", s.totalDeposits());
        assertMoney("100.00", s.totalWithdrawals());
        assertMoney("200.00", s.totalTransfers());      // counted once, not twice
        assertEquals(4, s.recentTransactions().size());

        ReportData today = reports.generateReport(LocalDate.now(), LocalDate.now(), "balance", true);
        assertMoney("1000.00", today.totalDeposits());
        assertEquals(a.getAccountNumber(), today.accounts().get(0).getAccountNumber());   // highest balance first

        ReportData past = reports.generateReport(LocalDate.now().minusDays(10), LocalDate.now().minusDays(5), "name", false);
        assertMoney("0.00", past.totalDeposits());

        assertThrows(IllegalArgumentException.class,
                () -> reports.generateReport(LocalDate.now(), LocalDate.now().minusDays(1), "name", false));
    }
}
