package com.javabank.model;

public enum TransactionStatus {
    COMPLETED("Completed"), FAILED("Failed");
    private final String label;
    TransactionStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
