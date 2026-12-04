# SALONE-POS User Management — False Success Fix

## What this patch changes

The previous Java service accepted any JSON object as a successful create-user response. For example, a stale or incorrectly deployed function returning `{ "success": true }` could be interpreted as a new user with blank fields. That is not proof that Supabase created an Auth account or a matching `profiles` row.

This patch makes success strict. The Edge Function now returns `{ "ok": true, "user": { ...verified profile... } }` only after it creates the Auth user, updates the profile, and reads both records back successfully. The Java service rejects a generic success response, missing profile fields, invalid IDs, an unexpected email/name, or a role mismatch.

The Edge Function logs operation outcomes without logging passwords or secret keys.

## Apply the patch

1. Extract the patch ZIP into the existing project root and replace files when prompted.
2. In IntelliJ, open `src/main/java/com/salonepos/services/UserManagementService.java` and confirm the updated file is present.
3. In Supabase Dashboard, open Edge Functions > `manage-users` > Code.
4. Replace the function code with the full contents of `supabase/functions/manage-users/index.ts` from this patch.
5. Deploy the updated function.
6. Do not change or expose the service-role/secret key in the Java application.

## Verify the correct Supabase project

Compare the project reference in the `SUPABASE_URL` used by the IntelliJ Run Configuration with the project reference in the browser address / API URL of the Supabase dashboard you are inspecting. They must be the same. Do not share the anon/publishable key or any secret key.

## Capture the next result

1. In Supabase, open Edge Functions > `manage-users` > Logs.
2. Note the current time so the next attempt is easy to identify.
3. In SALONE-POS, attempt to create one staff account with a unique test email and a strong temporary password.
4. Return to the `manage-users` Logs page and inspect the invocation at that time.
5. Look for `USER_CREATE_STARTED`, then either `USER_CREATE_COMPLETE` or an error event such as `AUTH_USER_CREATE_FAILED`, `PROFILE_PROVISION_FAILED`, or `USER_CREATE_VERIFICATION_FAILED`.

Never paste passwords, access tokens, API keys, or secret values into logs or chat. If asking for help, share only the invocation status code and the non-secret error message / log event.

## Expected outcomes

- HTTP 201 and `USER_CREATE_COMPLETE`: the function verified the Auth user and profile in the project receiving this request. If the dashboard you're viewing shows no account, it is almost certainly a different Supabase project or you're viewing a filtered table.
- HTTP 4xx: inspect the message; likely input validation, duplicate email, expired session, or missing ADMIN permission.
- HTTP 5xx: inspect the Edge Function runtime log for the exact failure. Do not repeatedly retry until the root cause is known.
- No invocation at the attempt time: compare the project URL configured in IntelliJ with the dashboard project, then confirm the updated Java service is running.

The Edge Function uses Supabase-provided `SUPABASE_SECRET_KEYS` (new key system) or `SUPABASE_SERVICE_ROLE_KEY` (legacy key system) on the server only. These variables are injected into hosted Edge Functions; never put them in the Java desktop app.
