alter table public.profiles enable row level security;
alter table public.categories enable row level security;
alter table public.products enable row level security;
alter table public.sales enable row level security;
alter table public.sale_items enable row level security;
alter table public.stock_movements enable row level security;
alter table public.audit_logs enable row level security;
alter table public.notifications enable row level security;

-- Profiles: user can read own profile; admin can read all. User cannot self-assign role.
drop policy if exists profiles_read on public.profiles;
create policy profiles_read on public.profiles for select to authenticated
using (id = auth.uid() or public.current_app_role() = 'ADMIN');
drop policy if exists profiles_admin_update on public.profiles;
create policy profiles_admin_update on public.profiles for update to authenticated
using (public.current_app_role() = 'ADMIN') with check (public.current_app_role() = 'ADMIN');

-- Product and category reads are available to authenticated staff; writes are manager/admin only.
drop policy if exists categories_read on public.categories;
create policy categories_read on public.categories for select to authenticated using (true);
drop policy if exists categories_write on public.categories;
create policy categories_write on public.categories for all to authenticated
using (public.current_app_role() in ('ADMIN','MANAGER'))
with check (public.current_app_role() in ('ADMIN','MANAGER'));

drop policy if exists products_read on public.products;
create policy products_read on public.products for select to authenticated using (true);
drop policy if exists products_write on public.products;
create policy products_write on public.products for all to authenticated
using (public.current_app_role() in ('ADMIN','MANAGER'))
with check (public.current_app_role() in ('ADMIN','MANAGER'));

-- Cashiers see their own sales; managers/admins see all.
drop policy if exists sales_read on public.sales;
create policy sales_read on public.sales for select to authenticated
using (cashier_id = auth.uid() or public.current_app_role() in ('ADMIN','MANAGER'));
drop policy if exists sale_items_read on public.sale_items;
create policy sale_items_read on public.sale_items for select to authenticated
using (exists(select 1 from public.sales s where s.id=sale_id and
 (s.cashier_id=auth.uid() or public.current_app_role() in ('ADMIN','MANAGER'))));

drop policy if exists stock_read on public.stock_movements;
create policy stock_read on public.stock_movements for select to authenticated
using (public.current_app_role() in ('ADMIN','MANAGER'));
drop policy if exists audit_read on public.audit_logs;
create policy audit_read on public.audit_logs for select to authenticated
using (public.current_app_role() = 'ADMIN');
drop policy if exists notification_read on public.notifications;
create policy notification_read on public.notifications for select to authenticated
using (recipient_id = auth.uid() or public.current_app_role() = 'ADMIN');
drop policy if exists notification_update on public.notifications;
create policy notification_update on public.notifications for update to authenticated
using (recipient_id = auth.uid()) with check (recipient_id = auth.uid());

-- No direct client insert/update/delete policies on sales, sale_items, stock movements or audit logs.
-- Checkout is performed by the constrained RPC function.
