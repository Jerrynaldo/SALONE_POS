# System Architecture

SALONE POS is a Java Swing desktop client with a layered architecture.

1. Presentation: Swing frames, panels, tables and forms. UI events are handled by listeners; network calls run in SwingWorker.
2. Application services: validate use cases and check role permissions.
3. Repositories: translate application operations into Supabase API requests.
4. Integration: Java HttpClient calls Supabase Auth REST, PostgREST, RPC and the `manage-users` Edge Function over HTTPS.
5. Database: PostgreSQL with foreign keys, constraints, functions and Row Level Security.

The desktop client uses the Supabase publishable/anon key plus the signed-in user's JWT. The publishable key is not an authorization boundary: RLS is mandatory. Never ship the service_role key. Account provisioning and privileged role changes are performed by the `manage-users` Edge Function. The function validates the caller JWT and active ADMIN profile, then uses a server-side secret that never enters the desktop client. It also writes administrative activity to `audit_logs`.

Checkout uses `process_sale` so sale header, line items, stock deductions, stock movements and audit entry commit atomically.
