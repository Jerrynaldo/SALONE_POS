# SALONE-POS Live Analytics Setup

This patch connects the existing Dashboard and Reports screens to real Supabase data. It does not change the current login screen, navigation shell, product-management screen, POS checkout screen, user-management feature, or existing tables.

## What the patch adds

- A protected `public.get_pos_analytics(integer)` PostgreSQL RPC.
- Live dashboard metrics: today's completed sales, today's completed order count, active products, and low-stock products.
- Sales trend for the last 7 days.
- Current inventory distribution by category.
- Best-selling products, recent transactions, and low-stock watchlist.
- Reports for 7, 30, or 90 days: period revenue, transaction count, average order value, inventory value, revenue trend, payment mix, best sellers, and inventory by category.
- JFreeChart line, doughnut, and horizontal bar charts using the existing `jfreechart` dependency in `pom.xml`.

## 1. Install the database function first

1. Open the Supabase project used by SALONE-POS.
2. Open **SQL Editor** and create a **New query**.
3. Open `database/06_analytics_rpc.sql` from this patch in a text editor.
4. Copy the entire file and paste it into the blank Supabase query editor.
5. Run the script once.
6. Check the verification row. Expected values:
   - `security_definer = true`
   - `owner_name = postgres`
   - `authenticated_can_execute = true`
   - `anon_can_execute = false`

Do not edit or replace `process_sale`, existing RLS policies, or any existing table definitions for this analytics patch.

## 2. Install the Java files

1. Close SALONE-POS.
2. Extract the patch ZIP into the root of the existing `SALONE-POS` project folder.
3. Merge folders and replace the two existing page files when Windows asks.
4. Confirm these paths exist:
   - `src/main/java/com/salonepos/repositories/AnalyticsRepository.java`
   - `src/main/java/com/salonepos/components/ModernChartFactory.java`
   - `src/main/java/com/salonepos/views/pages/DashboardPanel.java`
   - `src/main/java/com/salonepos/views/pages/ReportsPanel.java`
5. In IntelliJ, reload Maven changes and run `Main.java`.

No additional Maven dependency is required. JFreeChart is already declared in the project's `pom.xml`.

## 3. Verify the data

1. Sign in as an administrator or manager and open Dashboard.
2. Click **Refresh data**. Check today's sales, orders, product count, low-stock count, revenue trend, category doughnut chart, best sellers, recent transactions, and low-stock list.
3. Open Reports, choose 7, 30, or 90 days, and click **Refresh**.
4. Confirm the report cards and charts update when the date range changes.
5. Sign in as a cashier and confirm sales totals are limited to that cashier's transactions. Product and current-stock counts remain store-wide.

The app loads analytics when each page is opened and also provides a manual refresh control. It does not fabricate figures. When a period has no transactions, the chart displays an explanatory empty state while numerical totals show zero.

## 4. Important data definitions

- Revenue and order charts include sales whose status is `COMPLETED`; voided and refunded transactions are excluded from those totals.
- Today's figures use the `Africa/Freetown` calendar day.
- Inventory value is current on-hand quantity multiplied by current unit price; it is not a historical cost valuation.
- Low stock means `quantity <= reorder_level` for active products.
- Dashboard and Reports read from the protected analytics RPC. Cashier sales scope is enforced inside PostgreSQL using the authenticated user ID and active profile role.

## Troubleshooting

- **Function not found / `PGRST202`:** confirm the SQL script completed successfully; the script requests a PostgREST schema-cache reload. Reopen the app and retry.
- **401:** sign out and sign back in, then refresh.
- **403 / active staff error:** check that the user's `profiles` row exists, `is_active` is true, and the role is `ADMIN`, `MANAGER`, or `CASHIER`.
- **The dashboard shows zero sales:** check that completed rows exist in `public.sales` and that their `created_at` falls inside the selected period. Rows with `VOIDED` or `REFUNDED` status are intentionally excluded from revenue.
- **Analytics unavailable:** copy the complete non-secret error shown beside the Refresh control. Do not share passwords, access tokens, or API keys.
