package com.javabank.exception;

/** Thrown when a banking rule is violated. Default message: "Account number already exists." */
public class DuplicateAccountException extends BankException {
    public DuplicateAccountException() { super("Account number already exists."); }
    public DuplicateAccountException(String message) { super(message); }
    public DuplicateAccountException(String message, Throwable cause) { super(message, cause); }
}
