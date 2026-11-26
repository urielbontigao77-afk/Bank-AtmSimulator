package com.javabank.model;

import java.math.BigDecimal;

/** Number of completed transactions and their combined amount for one transaction type. */
public record TransactionAggregate(long count, BigDecimal totalAmount) {
    public static final TransactionAggregate EMPTY = new TransactionAggregate(0, new BigDecimal("0.00"));
}
