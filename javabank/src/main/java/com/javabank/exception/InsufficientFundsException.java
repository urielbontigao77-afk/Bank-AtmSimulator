package com.javabank.exception;

/** Thrown when a banking rule is violated. Default message: "Insufficient funds for this transaction." */
public class InsufficientFundsException extends BankException {
    public InsufficientFundsException() { super("Insufficient funds for this transaction."); }
    public InsufficientFundsException(String message) { super(message); }
    public InsufficientFundsException(String message, Throwable cause) { super(message, cause); }
}
