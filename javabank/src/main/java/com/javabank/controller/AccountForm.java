package com.javabank.controller;

/** Plain form-backing object for creating/editing an account holder's details. */
public class AccountForm {
    private String fullName = "";
    private String email = "";
    private String phone = "";
    private String address = "";
    private String accountType = "SAVINGS";

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }
}
