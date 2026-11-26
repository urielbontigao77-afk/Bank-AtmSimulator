package com.javabank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Immutable record of one money movement on one account. */
public class Transaction {
    private Long transactionId;
    private final String referenceNumber;
    private final Long accountId;
    private final String accountNumber;   // convenience for display
    private final TransactionType type;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final TransactionStatus status;
    private final String description;
    private final Long relatedAccountId;  // the other side of a transfer, else null
    private final LocalDateTime createdAt;

    public Transaction(Long transactionId, String referenceNumber, Long accountId, String accountNumber,
                       TransactionType type, BigDecimal amount, BigDecimal balanceAfter,
                       TransactionStatus status, String description, Long relatedAccountId,
                       LocalDateTime createdAt) {
        this.transactionId = transactionId;
        this.referenceNumber = referenceNumber;
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.status = status;
        this.description = description;
        this.relatedAccountId = relatedAccountId;
        this.createdAt = createdAt;
    }

    public Long getTransactionId() { return transactionId; }
    public void setTransactionId(Long id) { this.transactionId = id; }
    public String getReferenceNumber() { return referenceNumber; }
    public Long getAccountId() { return accountId; }
    public String getAccountNumber() { return accountNumber; }
    public TransactionType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public TransactionStatus getStatus() { return status; }
    public String getDescription() { return description; }
    public Long getRelatedAccountId() { return relatedAccountId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
