# Test Plan

## Automated tests
- AuthorizationService: each role's permission matrix.
- CartItem: line total calculations and decimal precision.
- ProductService validation: missing SKU/name, negative price/stock, unauthorized mutation.
- SalesService: empty cart and invalid quantities.

## Manual/integration tests
1. Sign in with valid account; verify profile and role load.
2. Sign in with incorrect password; verify generic failure feedback.
3. Disable a profile; verify login is denied after Auth sign-in/profile lookup.
4. Verify cashier cannot manage products or read manager-only inventory movement/audit data.
5. Add product with unique SKU; verify it appears after refresh.
6. Attempt duplicate SKU; verify database constraint error is presented.
7. Complete a sale; verify receipt, sale items, stock reduction, stock movements and audit record.
8. Attempt checkout with insufficient stock; verify no partial sale is recorded.
9. Search products and sort table columns.
10. Switch theme; inspect all visible components.
11. Sign out; verify the login screen returns and protected API calls no longer carry a user token.
12. Administrator can list staff accounts through the deployed `manage-users` Edge Function.
13. Administrator can create CASHIER, MANAGER and ADMIN accounts; the Auth user and matching profile must both exist with the selected role.
14. Administrator can change staff roles and disable/re-enable non-self accounts.
15. Edge Function rejects cashier/manager callers, inactive administrators, invalid JWTs and unsupported actions.
16. Edge Function prevents self-disable/self-demotion and removal of the last active administrator.
17. Each successful user create/role/status operation writes an audit log entry.
18. Export/report tests are acceptance items for the next implementation increment.

Do not mark any test passed until executed against the configured Supabase project.
