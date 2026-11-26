package com.javabank.service;

import com.javabank.model.*;
import com.javabank.repository.AccountRepositoryInterface;
import com.javabank.repository.ReportRepositoryInterface;
import com.javabank.repository.TransactionRepositoryInterface;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Dashboard statistics and reports. "Total transfers" counts only TRANSFER_SENT rows,
 * because every transfer also has a TRANSFER_RECEIVED row and would otherwise be counted twice.
 */
@Service
public class ReportService {
    public static final int RECENT_LIMIT = 8;

    private final ReportRepositoryInterface reports;
    private final AccountRepositoryInterface accounts;
    private final TransactionRepositoryInterface transactions;

    public ReportService(ReportRepositoryInterface reports, AccountRepositoryInterface accounts,
                         TransactionRepositoryInterface transactions) {
        this.reports = reports;
        this.accounts = accounts;
        this.transactions = transactions;
    }

    public DashboardStats getDashboard() {
        Map<AccountStatus, AccountAggregate> byStatus = reports.accountAggregatesByStatus();
        Map<AccountType, AccountAggregate> byType = reports.accountAggregatesByType();
        Map<TransactionType, TransactionAggregate> tx = reports.transactionAggregates(null, null);

        AccountAggregate active = byStatus.get(AccountStatus.ACTIVE);
        AccountAggregate inactive = byStatus.get(AccountStatus.INACTIVE);
        TransactionAggregate dep = tx.get(TransactionType.DEPOSIT);
        TransactionAggregate wdr = tx.get(TransactionType.WITHDRAWAL);
        TransactionAggregate trf = tx.get(TransactionType.TRANSFER_SENT);

        return new DashboardStats(
                active.count() + inactive.count(), active.count(), inactive.count(),
                active.totalBalance().add(inactive.totalBalance()),
                dep.totalAmount(), wdr.totalAmount(), trf.totalAmount(),
                dep.count(), wdr.count(), trf.count(),
                transactions.findRecent(RECENT_LIMIT), byType);
    }

    /**
     * @param from   inclusive start date, or null
     * @param to     inclusive end date, or null
     * @param sortBy one of: created, name, number, type, status, balance (anything else = created)
     */
    public ReportData generateReport(LocalDate from, LocalDate to, String sortBy, boolean descending) {
        if (from != null && to != null && from.isAfter(to))
            throw new IllegalArgumentException("The start date must not be after the end date.");

        Map<AccountStatus, AccountAggregate> byStatus = reports.accountAggregatesByStatus();
        Map<AccountType, AccountAggregate> byType = reports.accountAggregatesByType();
        Map<TransactionType, TransactionAggregate> tx = reports.transactionAggregates(from, to);

        List<BankAccount> rows = new ArrayList<>(accounts.findAll());
        Comparator<BankAccount> comparator = comparatorFor(sortBy);
        rows.sort(descending ? comparator.reversed() : comparator);

        return new ReportData(from, to,
                byStatus.get(AccountStatus.ACTIVE).count(), byStatus.get(AccountStatus.INACTIVE).count(),
                byStatus.get(AccountStatus.ACTIVE).totalBalance().add(byStatus.get(AccountStatus.INACTIVE).totalBalance()),
                tx.get(TransactionType.DEPOSIT).totalAmount(),
                tx.get(TransactionType.WITHDRAWAL).totalAmount(),
                tx.get(TransactionType.TRANSFER_SENT).totalAmount(),
                tx, byType, rows, normalizeSort(sortBy), descending);
    }

    private static String normalizeSort(String sortBy) {
        if (sortBy == null) return "created";
        return switch (sortBy) {
            case "name", "number", "type", "status", "balance" -> sortBy;
            default -> "created";
        };
    }

    private static Comparator<BankAccount> comparatorFor(String sortBy) {
        return switch (normalizeSort(sortBy)) {
            case "name"    -> Comparator.comparing((BankAccount a) -> a.getCustomer().getFullName(), String.CASE_INSENSITIVE_ORDER);
            case "number"  -> Comparator.comparing(BankAccount::getAccountNumber);
            case "type"    -> Comparator.comparing(BankAccount::getAccountType);
            case "status"  -> Comparator.comparing(BankAccount::getStatus);
            case "balance" -> Comparator.comparing(BankAccount::getBalance);
            default        -> Comparator.comparing(BankAccount::getCreatedAt);
        };
    }
}
