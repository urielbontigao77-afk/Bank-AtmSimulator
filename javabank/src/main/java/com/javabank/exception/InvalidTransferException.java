package com.javabank.exception;

/** Thrown when a transfer request itself is invalid (e.g. same source and destination). */
public class InvalidTransferException extends BankException {
    public InvalidTransferException(String message) { super(message); }
}
