package com.salonepos.security;

import com.salonepos.models.UserRole;
import java.util.Set;

public final class AuthorizationService {
    public boolean canManageUsers(UserRole role) { return role == UserRole.ADMIN; }
    public boolean canManageProducts(UserRole role) { return role == UserRole.ADMIN || role == UserRole.MANAGER; }
    public boolean canManageInventory(UserRole role) { return role == UserRole.ADMIN || role == UserRole.MANAGER; }
    public boolean canViewReports(UserRole role) { return role == UserRole.ADMIN || role == UserRole.MANAGER; }
    public boolean canProcessSales(UserRole role) { return Set.of(UserRole.ADMIN, UserRole.MANAGER, UserRole.CASHIER).contains(role); }
}
