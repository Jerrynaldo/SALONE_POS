# SALONE-POS User Management — Deployment and Test Guide

This increment replaces the old User Management placeholder with a staff-management screen. It supports listing profiles, creating Supabase Auth accounts with a selected SALONE-POS role, changing staff roles, and disabling/re-enabling accounts.

## Security design

The Java desktop app sends the currently signed-in user's access token to the `manage-users` Edge Function. The function validates that token against Supabase Auth, reads the caller's `profiles` row, and rejects anyone who is not an active `ADMIN`.

Only the Edge Function uses the Supabase server secret. Never place a service-role key or `sb_secret_...` key in Java code, `.env`, IntelliJ Run Configuration, source control, or a distributed desktop build. The Edge Function also protects the last active administrator and prevents an administrator from disabling or demoting their own account.

## 1. Apply the Java patch

Copy the files from the supplied patch ZIP into the existing `SALONE-POS` project folder, preserving the directory structure. Allow the modified `MainFrame.java` and `SupabaseClient.java` to replace their old versions. Keep your own `.env` file and IntelliJ Run Configuration unchanged.

## 2. Deploy the Edge Function in Supabase Dashboard

1. Open the correct Supabase project.
2. In the left navigation, open **Edge Functions**.
3. Choose **Deploy a new function** and select **Via Editor**.
4. Name the function exactly `manage-users`.
5. Replace the editor's starter code with the complete contents of `supabase/functions/manage-users/index.ts` from this project patch.
6. Ensure JWT verification is enabled for the function (`verify_jwt = true`). Do not disable it to work around authentication errors.
7. Deploy the function.

Supabase injects the project URL and its server-side secret-key environment variables into hosted Edge Functions. The function reads the legacy `SUPABASE_SERVICE_ROLE_KEY` when available, or the default entry in `SUPABASE_SECRET_KEYS` for projects using the newer key format. These credentials remain inside the Edge Function environment.

## 3. Run the updated Java application

1. Return to IntelliJ IDEA and allow Maven to reload the project if prompted.
2. Confirm the existing `SUPABASE_URL` and `SUPABASE_ANON_KEY` environment variables are still configured in the Run Configuration.
3. Run `com.salonepos.Main`.
4. Sign in using your administrator account.
5. Open **User Management**. The table should load the profiles from Supabase.

## 4. Acceptance tests

Run these tests in order:

1. **List staff:** your existing administrator profile appears with role `ADMIN` and status `ACTIVE`.
2. **Create cashier:** create a test staff account with a unique email, a strong temporary password (10+ characters), and role `CASHIER`. Confirm it appears in the table.
3. **Create manager:** create a second test account with role `MANAGER`. Confirm the role is correct.
4. **Change role:** change the test cashier to `MANAGER`, refresh, and verify the role changed.
5. **Disable/re-enable:** disable the test account and verify its status changes to `DISABLED`; then re-enable it.
6. **Self-protection:** the signed-in administrator cannot disable their own account or remove their own ADMIN role.
7. **Last-admin protection:** the Edge Function must reject disabling or demoting the last active administrator.
8. **Non-admin rejection:** a cashier or manager must not be able to invoke administrative actions successfully.

Use test-only email addresses you control. Share temporary passwords privately; do not put them in screenshots or public messages.

## 5. Troubleshooting

- **404 / Function not found:** confirm the deployed function name is exactly `manage-users`.
- **401 / Invalid session:** sign out of SALONE-POS, close it, reopen it, and sign in again. Confirm JWT verification remains enabled.
- **403 / Only an active administrator:** verify your own `profiles` row still has `role = 'ADMIN'` and `is_active = true`.
- **500 / server configuration incomplete:** check the Edge Function environment has `SUPABASE_URL` and the server-side secret-key variables available. Do not add the secret to Java.
- **Profile provisioning failed:** inspect the Edge Function logs and confirm the existing `on_auth_user_created` trigger is still attached to `auth.users` and creates a row in `public.profiles`.
- **Email already exists:** Auth users and profiles are unique by email. Use a different test email or remove an unused test account through the trusted Supabase dashboard.

No existing SQL migration needs to be rerun for this increment. The current `profiles` table, `handle_new_user()` trigger, and `audit_logs` table are used as they are.
