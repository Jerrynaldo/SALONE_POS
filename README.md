# SALONE POS

A Java Swing retail Point-of-Sale and Inventory Management desktop application for PROG209 Event Driven Programming.

## Features
- Role-aware login using Supabase Auth.
- Administrator, manager and cashier roles.
- Product search and product creation.
- POS cart and atomic checkout through PostgreSQL RPC.
- Inventory visibility and low-stock status.
- Sales history with role-based visibility.
- Administrator user management: create staff, assign roles, enable/disable accounts and record audit events.
- FlatLaf theme switching.
- Layered Java architecture and Maven build.
- PostgreSQL schema, triggers, constraints and RLS policies.

## Technology
Java 21 bytecode baseline (works with newer JDKs including JDK 27), Swing, Maven, FlatLaf, Gson, Supabase Auth REST, PostgREST, PostgreSQL, JFreeChart, PDFBox, Apache POI and JUnit 5.

## Prerequisites
- JDK 21 or later.
- IntelliJ IDEA.
- Maven (or IntelliJ's bundled Maven).
- Supabase project with Auth enabled.

## Setup
1. Open this folder in IntelliJ IDEA as a Maven project.
2. Ensure Project SDK is JDK 21+.
3. Copy `.env.example` to `.env`.
4. Set `SUPABASE_URL` and `SUPABASE_ANON_KEY` using your Supabase project's URL and publishable/anon key.
5. In Supabase SQL Editor, run `database/01_schema.sql`, `02_functions.sql`, `03_triggers.sql`, `04_rls_policies.sql`, then `05_seed_data.sql`.
6. Create the first trusted administrator in Supabase Authentication; the trigger creates the initial CASHIER profile.
7. Promote that first administrator using the SQL statement documented in `05_seed_data.sql`.
8. Deploy `supabase/functions/manage-users/index.ts` as an Edge Function named `manage-users`, keeping JWT verification enabled. Follow `docs/USER_MANAGEMENT_SETUP.md`.
9. Run `mvn clean test`.
10. Run `com.salonepos.Main` from IntelliJ or `mvn package`.

## Security
Never put a Supabase `service_role` key in `.env` or source code. The desktop app must use the publishable/anon key and signed-in user's access token. RLS is required because desktop binaries can be inspected. Role changes and user provisioning are performed by the `manage-users` Edge Function. It validates the signed-in JWT and active ADMIN profile before using a server-side Supabase secret. Never put that server-side secret in `.env`, IntelliJ Run Configuration, Java source or the desktop distribution. Protect `.env` and do not commit it.

## Known implementation boundaries
This generated baseline provides login, role-aware navigation, product creation/search, checkout, inventory listing and sales history. Advanced reporting queries/charts, PDF/Excel export, refunds, full product editing, stock adjustment UI, persistent theme preference, token refresh and rate-limiting require further implementation and acceptance testing. User administration is available after the `manage-users` Edge Function is deployed. The dashboard/report chart currently contains explicit non-live placeholder presentation and must not be represented as real analytics until connected to aggregate database views.

## Database backup
Use Supabase Dashboard database backups or `pg_dump` with a dedicated, protected database credential from a trusted environment. Never distribute database credentials in the desktop application.

## License
MIT. See LICENSE.
