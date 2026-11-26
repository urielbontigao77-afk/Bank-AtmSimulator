package com.javabank.model;

import com.javabank.exception.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Pure OOP tests: no database, no Spring. */
class BankAccountTest {

    private static Customer customer() {
        return new Customer("Ana Reyes", "ana@example.com", "0917 000 0000", "Quezon City");
    }

    private static BankAccount account(AccountType type, String balance, AccountStatus status) {
        return AccountFactory.create(type, 1L, "1234567890", customer(), new BigDecimal(balance), status, LocalDateTime.now());
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected).setScale(2), actual.setScale(2));
    }

    @Test
    void depositIncreasesBalance() {
        BankAccount a = account(AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        a.deposit(new BigDecimal("50.25"));
        assertMoney("150.25", a.getBalance());
    }

    @Test
    void invalidDepositAmountsAreRejectedAndBalanceIsUnchanged() {
        BankAccount a = account(AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        assertThrows(InvalidAmountException.class, () -> a.deposit(BigDecimal.ZERO));
        assertThrows(InvalidAmountException.class, () -> a.deposit(new BigDecimal("-10")));
        assertThrows(InvalidAmountException.class, () -> a.deposit(new BigDecimal("1.005")));
        assertThrows(InvalidAmountException.class, () -> a.deposit(null));
        assertMoney("100.00", a.getBalance());
    }

    @Test
    void withdrawalReducesBalance() {
        BankAccount a = account(AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        a.withdraw(new BigDecimal("40.00"));
        assertMoney("60.00", a.getBalance());
    }

    @Test
    void invalidWithdrawalAmountsAreRejected() {
        BankAccount a = account(AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        assertThrows(InvalidAmountException.class, () -> a.withdraw(BigDecimal.ZERO));
        assertThrows(InvalidAmountException.class, () -> a.withdraw(new BigDecimal("-5")));
        assertMoney("100.00", a.getBalance());
    }

    @Test
    void insufficientFundsPreventsNegativeBalance() {
        BankAccount a = account(AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        assertThrows(InsufficientFundsException.class, () -> a.withdraw(new BigDecimal("100.01")));
        assertMoney("100.00", a.getBalance());
        a.withdraw(new BigDecimal("100.00"));          // exactly zero is allowed for checking
        assertMoney("0.00", a.getBalance());
    }

    @Test
    void savingsAccountKeepsMinimumBalance() {
        BankAccount a = account(AccountType.SAVINGS, "1000.00", AccountStatus.ACTIVE);
        assertThrows(InsufficientFundsException.class, () -> a.withdraw(new BigDecimal("500.01")));
        a.withdraw(new BigDecimal("500.00"));
        assertMoney("500.00", a.getBalance());
    }

    @Test
    void withdrawalLimitDiffersPerAccountType() {
        BankAccount checking = account(AccountType.CHECKING, "90000.00", AccountStatus.ACTIVE);
        BankAccount savings = account(AccountType.SAVINGS, "90000.00", AccountStatus.ACTIVE);
        checking.withdraw(new BigDecimal("30000.00"));                                  // under checking limit
        assertThrows(InvalidAmountException.class, () -> savings.withdraw(new BigDecimal("30000.00"))); // over savings limit
    }

    @Test
    void inactiveAccountCannotTransact() {
        BankAccount a = account(AccountType.CHECKING, "100.00", AccountStatus.INACTIVE);
        assertThrows(InactiveAccountException.class, () -> a.deposit(BigDecimal.ONE));
        assertThrows(InactiveAccountException.class, () -> a.withdraw(BigDecimal.ONE));
    }

    @Test
    void polymorphismThroughBankAccountReferences() {
        BankAccount s = account(AccountType.SAVINGS, "0", AccountStatus.ACTIVE);
        BankAccount c = account(AccountType.CHECKING, "0", AccountStatus.ACTIVE);
        assertInstanceOf(SavingsAccount.class, s);
        assertInstanceOf(CheckingAccount.class, c);
        assertEquals(AccountType.SAVINGS, s.getAccountType());
        assertEquals(AccountType.CHECKING, c.getAccountType());
        assertTrue(s.getMinimumBalance().compareTo(c.getMinimumBalance()) > 0);
        assertNotEquals(s.getRulesDescription(), c.getRulesDescription());
    }

    @Test
    void customerValidatesItsFields() {
        assertThrows(IllegalArgumentException.class, () -> new Customer("A", "a@b.co", "0917 000 0000", null));
        assertThrows(IllegalArgumentException.class, () -> new Customer("Ana", "not-an-email", "0917 000 0000", null));
        assertThrows(IllegalArgumentException.class, () -> new Customer("Ana", "a@b.co", "abc", null));
        Customer c = customer();
        assertThrows(IllegalArgumentException.class, () -> c.setEmail("bad"));
        assertEquals("ana@example.com", c.getEmail());   // unchanged after a rejected update
    }
}
