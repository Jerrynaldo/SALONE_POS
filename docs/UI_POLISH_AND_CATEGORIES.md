# SALONE-POS UI Polish and Product Categories

This patch makes four focused changes while preserving the existing business workflows and the current emerald-and-white design direction.

## Included

- A tighter dashboard content gutter and a compact dashboard arrangement intended to keep the KPI cards, charts, best sellers, low-stock list and recent transactions visible at common desktop sizes.
- Animated movement for the existing decorative circles on the green sign-in story panel only. The sign-in form, wording and overall layout are unchanged.
- A persistent Light/Dark appearance toggle in the workspace top bar. The selected appearance is saved in the user's local Java Preferences. The sign-in screen retains its original light presentation.
- Product category selection when creating a product, category names in the product list, and a category manager to create and rename categories. Products are linked to `categories.id` through the existing `products.category_id` field.

## Database requirements

No database migration is required for this patch. The existing schema already defines:

- `public.categories (id, name, description, created_at)`
- `public.products.category_id` referencing `public.categories(id)`
- the `categories_read` policy for authenticated users
- the `categories_write` policy allowing ADMIN and MANAGER roles to manage categories

The dashboard analytics RPC already groups active product quantities by the linked category, including an `Uncategorised` group for products without a category.

## Installation

1. Close SALONE-POS.
2. Make a backup copy of the existing project folder.
3. Extract this patch into the existing project root, preserving the `src` and `docs` folders.
4. When Windows asks, replace the matching files.
5. Reload Maven in IntelliJ.
6. Run **Build → Rebuild Project**.
7. Run `com.salonepos.Main`.

Do not replace `pom.xml`, `.env`, environment variables, Supabase functions, or existing SQL scripts.

## Acceptance checks

1. Open the dashboard at the normal application window size. Confirm the left gutter is tighter and the key dashboard sections fit with less scrolling.
2. Return to the sign-in screen. Confirm only the decorative circles on the green panel move; the form remains still.
3. Sign in and use the top-right appearance toggle. Confirm the workspace changes between light and dark and that the selected theme remains after restarting the app.
4. Open Products as ADMIN or MANAGER and select **Categories**.
5. Create a category, for example `Bakery`, with a short description.
6. Add a product and choose `Bakery` in the Category dropdown.
7. In Supabase Table Editor, confirm the product's `category_id` equals the new category's `id`.
8. Refresh the dashboard. Confirm the inventory-by-category chart includes the category after the analytics request reloads.

Cashier accounts can read categories and products but cannot create or rename categories; the existing database RLS policy remains the enforcement point.
