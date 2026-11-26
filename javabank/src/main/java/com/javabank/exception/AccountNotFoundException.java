package com.javabank.exception;

/** Thrown when a banking rule is violated. Default message: "Account not found." */
public class AccountNotFoundException extends BankException {
    public AccountNotFoundException() { super("Account not found."); }
    public AccountNotFoundException(String message) { super(message); }
    public AccountNotFoundException(String message, Throwable cause) { super(message, cause); }
}
