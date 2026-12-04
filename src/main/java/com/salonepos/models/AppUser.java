package com.salonepos.models;
public record AppUser(String id, String email, String fullName, UserRole role, boolean active) {}
