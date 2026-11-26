package com.javabank.service;

import com.javabank.model.Transaction;

/** Result of a transfer: both ledger rows share one reference number. */
public record TransferReceipt(String referenceNumber, Transaction sent, Transaction received) { }
