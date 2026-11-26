package com.javabank.exception;

/** Thrown when a banking rule is violated. Default message: "This account is inactive." */
public class InactiveAccountException extends BankException {
    public InactiveAccountException() { super("This account is inactive."); }
    public InactiveAccountException(String message) { super(message); }
    public InactiveAccountException(String message, Throwable cause) { super(message, cause); }
}
