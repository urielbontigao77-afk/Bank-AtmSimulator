package com.javabank.repository;

import com.javabank.model.*;

import java.time.LocalDate;
import java.util.Map;

/** Read-only aggregate queries used by the dashboard and the reports page. */
public interface ReportRepositoryInterface {
    Map<AccountStatus, AccountAggregate> accountAggregatesByStatus();
    Map<AccountType, AccountAggregate> accountAggregatesByType();
    /** from/to are inclusive and optional (null = unbounded). Only COMPLETED transactions count. */
    Map<TransactionType, TransactionAggregate> transactionAggregates(LocalDate from, LocalDate to);
}
