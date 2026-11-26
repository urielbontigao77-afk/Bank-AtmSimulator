package com.javabank.model;

public enum AccountType {
    SAVINGS("Savings Account"), CHECKING("Checking Account");
    private final String label;
    AccountType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
