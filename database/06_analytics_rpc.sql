-- SALONE-POS live dashboard and reports analytics
-- Run once in Supabase SQL Editor as the project database owner.
-- Reads are exposed through one narrowly-scoped RPC. The function validates the
-- signed-in active staff profile and limits CASHIER sales to their own transactions.

BEGIN;

CREATE OR REPLACE FUNCTION public.get_pos_analytics(p_days integer DEFAULT 7)
RETURNS jsonb
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, public
SET row_security = off
AS $function$
DECLARE
    v_user_id uuid := auth.uid();
    v_role text;
    v_days integer;
    v_today date := (now() AT TIME ZONE 'Africa/Freetown')::date;
    v_from_date date;
    v_from_ts timestamptz;
    v_to_ts timestamptz;
    v_today_start timestamptz;
    v_tomorrow_start timestamptz;

    v_today_revenue numeric(14,2) := 0;
    v_today_orders bigint := 0;
    v_period_revenue numeric(14,2) := 0;
    v_period_orders bigint := 0;
    v_average_order numeric(14,2) := 0;
    v_active_products bigint := 0;
    v_low_stock_items bigint := 0;
    v_inventory_units bigint := 0;
    v_inventory_value numeric(14,2) := 0;

    v_sales_trend jsonb := '[]'::jsonb;
    v_payment_mix jsonb := '[]'::jsonb;
    v_top_products jsonb := '[]'::jsonb;
    v_inventory_by_category jsonb := '[]'::jsonb;
    v_recent_sales jsonb := '[]'::jsonb;
    v_low_stock_products jsonb := '[]'::jsonb;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;

    SELECT p.role
      INTO v_role
      FROM public.profiles p
     WHERE p.id = v_user_id
       AND p.is_active IS TRUE;

    IF v_role IS NULL OR v_role NOT IN ('ADMIN', 'MANAGER', 'CASHIER') THEN
        RAISE EXCEPTION 'An active POS staff account is required';
    END IF;

    v_days := LEAST(GREATEST(COALESCE(p_days, 7), 7), 90);
    v_from_date := v_today - (v_days - 1);
    v_from_ts := v_from_date::timestamp AT TIME ZONE 'Africa/Freetown';
    v_to_ts := (v_today + 1)::timestamp AT TIME ZONE 'Africa/Freetown';
    v_today_start := v_today::timestamp AT TIME ZONE 'Africa/Freetown';
    v_tomorrow_start := (v_today + 1)::timestamp AT TIME ZONE 'Africa/Freetown';

    -- Today's completed sales, scoped to the current cashier where applicable.
    SELECT COALESCE(SUM(s.total_amount), 0)::numeric(14,2), COUNT(*)
      INTO v_today_revenue, v_today_orders
      FROM public.sales s
     WHERE s.status = 'COMPLETED'
       AND s.created_at >= v_today_start
       AND s.created_at < v_tomorrow_start
       AND (v_role IN ('ADMIN', 'MANAGER') OR s.cashier_id = v_user_id);

    -- Selected reporting period totals.
    SELECT COALESCE(SUM(s.total_amount), 0)::numeric(14,2), COUNT(*)
      INTO v_period_revenue, v_period_orders
      FROM public.sales s
     WHERE s.status = 'COMPLETED'
       AND s.created_at >= v_from_ts
       AND s.created_at < v_to_ts
       AND (v_role IN ('ADMIN', 'MANAGER') OR s.cashier_id = v_user_id);

    IF v_period_orders > 0 THEN
        v_average_order := (v_period_revenue / v_period_orders)::numeric(14,2);
    END IF;

    -- Catalogue and stock metrics are store-wide; all authenticated POS staff
    -- already have read access to active product records.
    SELECT COUNT(*),
           COUNT(*) FILTER (WHERE p.quantity <= p.reorder_level),
           COALESCE(SUM(p.quantity), 0),
           COALESCE(SUM(p.quantity * p.unit_price), 0)::numeric(14,2)
      INTO v_active_products, v_low_stock_items, v_inventory_units, v_inventory_value
      FROM public.products p
     WHERE p.is_active IS TRUE;

    -- Daily revenue trend, including dates with zero sales.
    SELECT COALESCE(
               jsonb_agg(
                   jsonb_build_object(
                       'date', to_char(t.sales_date, 'YYYY-MM-DD'),
                       'revenue', t.revenue,
                       'orders', t.orders
                   ) ORDER BY t.sales_date
               ), '[]'::jsonb)
      INTO v_sales_trend
      FROM (
          SELECT g.day::date AS sales_date,
                 COALESCE(SUM(s.total_amount), 0)::numeric(14,2) AS revenue,
                 COUNT(s.id)::bigint AS orders
            FROM generate_series(v_from_date::timestamp, v_today::timestamp, interval '1 day') AS g(day)
            LEFT JOIN public.sales s
              ON s.created_at >= (g.day::date::timestamp AT TIME ZONE 'Africa/Freetown')
             AND s.created_at < ((g.day::date + 1)::timestamp AT TIME ZONE 'Africa/Freetown')
             AND s.status = 'COMPLETED'
             AND (v_role IN ('ADMIN', 'MANAGER') OR s.cashier_id = v_user_id)
           GROUP BY g.day::date
      ) t;

    -- Payment-method share for the selected period.
    SELECT COALESCE(
               jsonb_agg(
                   jsonb_build_object(
                       'payment_method', t.payment_method,
                       'amount', t.amount,
                       'transactions', t.transactions
                   ) ORDER BY t.amount DESC
               ), '[]'::jsonb)
      INTO v_payment_mix
      FROM (
          SELECT s.payment_method,
                 COALESCE(SUM(s.total_amount), 0)::numeric(14,2) AS amount,
                 COUNT(*)::bigint AS transactions
            FROM public.sales s
           WHERE s.status = 'COMPLETED'
             AND s.created_at >= v_from_ts
             AND s.created_at < v_to_ts
             AND (v_role IN ('ADMIN', 'MANAGER') OR s.cashier_id = v_user_id)
           GROUP BY s.payment_method
      ) t;

    -- Best-selling products in the selected period.
    SELECT COALESCE(
               jsonb_agg(
                   jsonb_build_object(
                       'product_name', t.product_name,
                       'sku', t.sku,
                       'units_sold', t.units_sold,
                       'revenue', t.revenue
                   ) ORDER BY t.units_sold DESC, t.revenue DESC
               ), '[]'::jsonb)
      INTO v_top_products
      FROM (
          SELECT si.product_name,
                 si.sku,
                 SUM(si.quantity)::bigint AS units_sold,
                 SUM(si.line_total)::numeric(14,2) AS revenue
            FROM public.sale_items si
            JOIN public.sales s ON s.id = si.sale_id
           WHERE s.status = 'COMPLETED'
             AND s.created_at >= v_from_ts
             AND s.created_at < v_to_ts
             AND (v_role IN ('ADMIN', 'MANAGER') OR s.cashier_id = v_user_id)
           GROUP BY si.product_name, si.sku
           ORDER BY SUM(si.quantity) DESC, SUM(si.line_total) DESC
           LIMIT 8
      ) t;

    -- Current inventory distribution, grouped by category.
    SELECT COALESCE(
               jsonb_agg(
                   jsonb_build_object(
                       'category', t.category,
                       'products', t.products,
                       'units', t.units,
                       'inventory_value', t.inventory_value
                   ) ORDER BY t.inventory_value DESC
               ), '[]'::jsonb)
      INTO v_inventory_by_category
      FROM (
          SELECT COALESCE(c.name, 'Uncategorised') AS category,
                 COUNT(p.id)::bigint AS products,
                 COALESCE(SUM(p.quantity), 0)::bigint AS units,
                 COALESCE(SUM(p.quantity * p.unit_price), 0)::numeric(14,2) AS inventory_value
            FROM public.products p
            LEFT JOIN public.categories c ON c.id = p.category_id
           WHERE p.is_active IS TRUE
           GROUP BY COALESCE(c.name, 'Uncategorised')
           ORDER BY SUM(p.quantity * p.unit_price) DESC NULLS LAST
           LIMIT 10
      ) t;

    -- Recent transactions visible to the signed-in staff member.
    SELECT COALESCE(
               jsonb_agg(
                   jsonb_build_object(
                       'receipt_number', t.receipt_number,
                       'created_at', t.created_at,
                       'total_amount', t.total_amount,
                       'payment_method', t.payment_method,
                       'status', t.status,
                       'cashier_name', t.cashier_name
                   ) ORDER BY t.created_at DESC
               ), '[]'::jsonb)
      INTO v_recent_sales
      FROM (
          SELECT s.receipt_number,
                 s.created_at,
                 s.total_amount,
                 s.payment_method,
                 s.status,
                 COALESCE(p.full_name, 'Staff member') AS cashier_name
            FROM public.sales s
            LEFT JOIN public.profiles p ON p.id = s.cashier_id
           WHERE (v_role IN ('ADMIN', 'MANAGER') OR s.cashier_id = v_user_id)
           ORDER BY s.created_at DESC
           LIMIT 8
      ) t;

    -- Low-stock watchlist.
    SELECT COALESCE(
               jsonb_agg(
                   jsonb_build_object(
                       'sku', t.sku,
                       'name', t.name,
                       'quantity', t.quantity,
                       'reorder_level', t.reorder_level
                   ) ORDER BY t.quantity ASC, t.name ASC
               ), '[]'::jsonb)
      INTO v_low_stock_products
      FROM (
          SELECT p.sku, p.name, p.quantity, p.reorder_level
            FROM public.products p
           WHERE p.is_active IS TRUE
             AND p.quantity <= p.reorder_level
           ORDER BY p.quantity ASC, p.name ASC
           LIMIT 8
      ) t;

    RETURN jsonb_build_object(
        'generated_at', now(),
        'role_scope', v_role,
        'period', jsonb_build_object(
            'days', v_days,
            'from', to_char(v_from_date, 'YYYY-MM-DD'),
            'to', to_char(v_today, 'YYYY-MM-DD')
        ),
        'summary', jsonb_build_object(
            'today_revenue', v_today_revenue,
            'today_orders', v_today_orders,
            'period_revenue', v_period_revenue,
            'period_orders', v_period_orders,
            'average_order_value', v_average_order,
            'active_products', v_active_products,
            'low_stock_items', v_low_stock_items,
            'inventory_units', v_inventory_units,
            'inventory_value', v_inventory_value
        ),
        'sales_trend', v_sales_trend,
        'payment_mix', v_payment_mix,
        'top_products', v_top_products,
        'inventory_by_category', v_inventory_by_category,
        'recent_sales', v_recent_sales,
        'low_stock_products', v_low_stock_products
    );
END;
$function$;

ALTER FUNCTION public.get_pos_analytics(integer) OWNER TO postgres;
REVOKE ALL ON FUNCTION public.get_pos_analytics(integer) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.get_pos_analytics(integer) FROM anon;
GRANT EXECUTE ON FUNCTION public.get_pos_analytics(integer) TO authenticated;

COMMIT;

-- Ask PostgREST to refresh its function schema cache.
NOTIFY pgrst, 'reload schema';

-- Verification: should return security_definer=true and the owner postgres.
SELECT p.proname,
       p.prosecdef AS security_definer,
       pg_get_userbyid(p.proowner) AS owner_name,
       has_function_privilege('authenticated', p.oid, 'EXECUTE') AS authenticated_can_execute,
       has_function_privilege('anon', p.oid, 'EXECUTE') AS anon_can_execute
  FROM pg_proc p
  JOIN pg_namespace n ON n.oid = p.pronamespace
 WHERE n.nspname = 'public'
   AND p.proname = 'get_pos_analytics';
