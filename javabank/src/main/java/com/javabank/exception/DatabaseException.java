package com.javabank.exception;

/** Thrown when a banking rule is violated. Default message: "A database error occurred. Please try again." */
public class DatabaseException extends BankException {
    public DatabaseException() { super("A database error occurred. Please try again."); }
    public DatabaseException(String message) { super(message); }
    public DatabaseException(String message, Throwable cause) { super(message, cause); }
}
