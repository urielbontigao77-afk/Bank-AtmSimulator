package com.javabank.service;

import com.javabank.model.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * One generated report. Transaction figures respect the date range;
 * account counts, balances and the account list are a snapshot of the current state.
 */
public record ReportData(
        LocalDate from, LocalDate to,
        long activeAccounts, long inactiveAccounts, BigDecimal totalBalance,
        BigDecimal totalDeposits, BigDecimal totalWithdrawals, BigDecimal totalTransfers,
        Map<TransactionType, TransactionAggregate> transactionSummary,
        Map<AccountType, AccountAggregate> accountSummary,
        List<BankAccount> accounts, String sortBy, boolean descending) { }
