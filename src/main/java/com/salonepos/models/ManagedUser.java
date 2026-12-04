package com.salonepos.models;

public record ManagedUser(
        String id,
        String email,
        String fullName,
        UserRole role,
        boolean active,
        String createdAt
) {}
