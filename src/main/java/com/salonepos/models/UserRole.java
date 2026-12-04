package com.salonepos.models;
public enum UserRole {
    ADMIN, MANAGER, CASHIER;
    public static UserRole from(String value) {
        if (value == null) return CASHIER;
        try { return valueOf(value.trim().toUpperCase()); }
        catch (IllegalArgumentException ex) { return CASHIER; }
    }
}
