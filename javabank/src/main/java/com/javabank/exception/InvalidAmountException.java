package com.javabank.exception;

/** Thrown when a banking rule is violated. Default message: "Invalid amount." */
public class InvalidAmountException extends BankException {
    public InvalidAmountException() { super("Invalid amount."); }
    public InvalidAmountException(String message) { super(message); }
    public InvalidAmountException(String message, Throwable cause) { super(message, cause); }
}
