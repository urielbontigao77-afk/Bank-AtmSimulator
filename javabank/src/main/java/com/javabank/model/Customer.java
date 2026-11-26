package com.javabank.model;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

/**
 * Fictional customer. Demonstrates ENCAPSULATION: private fields,
 * getters/setters, and validation before any field is modified.
 */
public final class Customer {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[+0-9][0-9\\- ]{6,19}$");

    private Long customerId;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private LocalDateTime createdAt;

    public Customer(String fullName, String email, String phone, String address) {
        setFullName(fullName);
        setEmail(email);
        setPhone(phone);
        setAddress(address);
        this.createdAt = LocalDateTime.now();
    }

    /** Used by the repository when rebuilding a customer from a database row. */
    public Customer(Long customerId, String fullName, String email, String phone,
                    String address, LocalDateTime createdAt) {
        this(fullName, email, phone, address);
        this.customerId = customerId;
        this.createdAt = createdAt;
    }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().length() < 2)
            throw new IllegalArgumentException("Account holder name must be at least 2 characters.");
        if (fullName.trim().length() > 100)
            throw new IllegalArgumentException("Account holder name is too long.");
        this.fullName = fullName.trim();
    }

    public String getEmail() { return email; }
    public void setEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches())
            throw new IllegalArgumentException("Please enter a valid email address.");
        this.email = email.trim();
    }

    public String getPhone() { return phone; }
    public void setPhone(String phone) {
        if (phone == null || !PHONE.matcher(phone.trim()).matches())
            throw new IllegalArgumentException("Please enter a valid phone number.");
        this.phone = phone.trim();
    }

    public String getAddress() { return address; }
    public void setAddress(String address) {
        this.address = (address == null || address.isBlank()) ? null : address.trim();
    }

    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() { return "Customer{" + customerId + ", " + fullName + "}"; }
}
