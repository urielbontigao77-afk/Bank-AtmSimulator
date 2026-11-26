package com.javabank.service;

import com.javabank.model.AccountAggregate;
import com.javabank.model.AccountType;
import com.javabank.model.Transaction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Everything the dashboard page shows, all computed from stored records. */
public record DashboardStats(
        long totalAccounts, long activeAccounts, long inactiveAccounts,
        BigDecimal totalBalance,
        BigDecimal totalDeposits, BigDecimal totalWithdrawals, BigDecimal totalTransfers,
        long depositCount, long withdrawalCount, long transferCount,
        List<Transaction> recentTransactions,
        Map<AccountType, AccountAggregate> accountSummary) { }
