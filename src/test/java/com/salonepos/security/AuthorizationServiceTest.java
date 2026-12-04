package com.salonepos.security;
import com.salonepos.models.UserRole;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthorizationServiceTest {
    private final AuthorizationService service=new AuthorizationService();
    @Test void cashierCanProcessSalesButCannotManageProducts(){
        assertTrue(service.canProcessSales(UserRole.CASHIER));
        assertFalse(service.canManageProducts(UserRole.CASHIER));
        assertFalse(service.canViewReports(UserRole.CASHIER));
    }
    @Test void managerCanManageProductsAndReportsButNotUsers(){
        assertTrue(service.canManageProducts(UserRole.MANAGER));
        assertTrue(service.canViewReports(UserRole.MANAGER));
        assertFalse(service.canManageUsers(UserRole.MANAGER));
    }
    @Test void adminHasAdministrativePermissions(){
        assertTrue(service.canManageUsers(UserRole.ADMIN));
        assertTrue(service.canManageProducts(UserRole.ADMIN));
    }
}
