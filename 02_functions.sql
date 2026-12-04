-- Helper role check. SECURITY DEFINER is narrowly scoped and has a fixed search_path.
create or replace function public.current_app_role()
returns text language sql stable security definer
set search_path = public, auth
as $$
  select role from public.profiles where id = auth.uid() and is_active = true
$$;

-- Atomic checkout: validates stock and writes sale, lines, stock movements in one transaction.
create or replace function public.process_sale(items jsonb, payment_method text)
returns table(sale_id uuid, receipt_number text, total_amount numeric, status text)
language plpgsql security invoker
set search_path = public
as $$
declare
  v_sale_id uuid := gen_random_uuid();
  v_receipt text := 'SL-' || to_char(now(), 'YYYYMMDD-HH24MISS') || '-' || upper(substr(replace(gen_random_uuid()::text,'-',''),1,6));
  v_subtotal numeric(12,2) := 0;
  v_total numeric(12,2) := 0;
  v_line record;
  v_product public.products%rowtype;
  v_qty integer;
begin
  if auth.uid() is null then raise exception 'Authentication required'; end if;
  if public.current_app_role() not in ('ADMIN','MANAGER','CASHIER') then raise exception 'Active POS role required'; end if;
  if jsonb_typeof(items) <> 'array' or jsonb_array_length(items) = 0 then raise exception 'Cart cannot be empty'; end if;
  if payment_method not in ('CASH','MOBILE_MONEY','CARD') then raise exception 'Unsupported payment method'; end if;

  for v_line in select value from jsonb_array_elements(items)
  loop
    v_qty := (v_line.value->>'quantity')::integer;
    if v_qty < 1 then raise exception 'Invalid quantity'; end if;
    select * into v_product from public.products where id = (v_line.value->>'product_id')::uuid and is_active = true for update;
    if not found then raise exception 'Product unavailable'; end if;
    if v_product.quantity < v_qty then raise exception 'Insufficient stock for %', v_product.name; end if;
    v_subtotal := v_subtotal + (v_product.unit_price * v_qty);
  end loop;

  v_total := v_subtotal;
  insert into public.sales(id,receipt_number,cashier_id,subtotal,discount,total_amount,payment_method,status)
  values(v_sale_id,v_receipt,auth.uid(),v_subtotal,0,v_total,payment_method,'COMPLETED');

  for v_line in select value from jsonb_array_elements(items)
  loop
    v_qty := (v_line.value->>'quantity')::integer;
    select * into v_product from public.products where id = (v_line.value->>'product_id')::uuid for update;
    insert into public.sale_items(sale_id,product_id,product_name,sku,quantity,unit_price,line_total)
    values(v_sale_id,v_product.id,v_product.name,v_product.sku,v_qty,v_product.unit_price,v_product.unit_price*v_qty);
    update public.products set quantity = quantity - v_qty, updated_at = now() where id = v_product.id;
    insert into public.stock_movements(product_id,movement_type,quantity_change,reason,reference_id,performed_by)
    values(v_product.id,'SALE',-v_qty,'POS checkout',v_sale_id,auth.uid());
  end loop;

  insert into public.audit_logs(actor_id,action,entity_type,entity_id,details)
  values(auth.uid(),'SALE_COMPLETED','SALE',v_sale_id::text,jsonb_build_object('receipt_number',v_receipt,'total',v_total));
  return query select v_sale_id,v_receipt,v_total,'COMPLETED'::text;
end;
$$;

grant execute on function public.process_sale(jsonb,text) to authenticated;
grant execute on function public.current_app_role() to authenticated;
