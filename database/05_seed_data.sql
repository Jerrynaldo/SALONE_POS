insert into public.categories(name,description) values
('Groceries','Food and household essentials'),
('Beverages','Drinks and bottled water'),
('Personal Care','Personal hygiene products'),
('Household','Cleaning and home supplies')
on conflict (name) do nothing;

-- Create staff users in Supabase Authentication first. The auth trigger creates profiles.
-- Promote the first trusted account to ADMIN manually in SQL Editor:
-- update public.profiles set role='ADMIN', full_name='System Administrator' where email='YOUR_ADMIN_EMAIL';
