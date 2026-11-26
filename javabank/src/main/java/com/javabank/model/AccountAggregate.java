package com.javabank.model;

import java.math.BigDecimal;

/** Number of accounts and their combined balance for one group (a status or an account type). */
public record AccountAggregate(long count, BigDecimal totalBalance) {
    public static final AccountAggregate EMPTY = new AccountAggregate(0, new BigDecimal("0.00"));
}
