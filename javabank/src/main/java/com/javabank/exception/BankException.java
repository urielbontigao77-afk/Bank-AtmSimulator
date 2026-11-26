package com.javabank.exception;

/** Base class for all business-rule errors; messages are safe to show to users. */
public class BankException extends RuntimeException {
    public BankException(String message) { super(message); }
    public BankException(String message, Throwable cause) { super(message, cause); }
}
