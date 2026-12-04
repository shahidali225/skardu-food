-- ============================================================================
-- SKARDU FOOD - Complete Supabase PostgreSQL Schema (32 Tables + RLS + Triggers)
-- Target Region: Gilgit-Baltistan & Pakistan (Asia/Karachi timezone, PKR currency)
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Helper: updated_at trigger function
CREATE OR REPLACE FUNCTION public.handle_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = NOW();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 1. profiles
CREATE TABLE IF NOT EXISTS public.profiles (
  id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  full_name TEXT NOT NULL,
  email TEXT UNIQUE NOT NULL,
  phone TEXT,
  avatar_url TEXT,
  preferred_language TEXT NOT NULL DEFAULT 'en' CHECK (preferred_language IN ('en','ur','zh','ko','fil')),
  city TEXT NOT NULL DEFAULT 'Skardu',
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. user_roles
CREATE TABLE IF NOT EXISTS public.user_roles (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  role TEXT NOT NULL CHECK (role IN ('customer','restaurant','rider','admin')),
  is_primary BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE(user_id, role)
);

-- Helper: check user role in RLS
CREATE OR REPLACE FUNCTION public.has_role(target_user UUID, target_role TEXT)
RETURNS BOOLEAN AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.user_roles ur
    WHERE ur.user_id = target_user AND ur.role = target_role
  );
$$ LANGUAGE sql STABLE SECURITY DEFINER;

-- 3. addresses
CREATE TABLE IF NOT EXISTS public.addresses (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  label TEXT NOT NULL DEFAULT 'Home',
  street_address TEXT NOT NULL,
  city TEXT NOT NULL DEFAULT 'Skardu',
  area TEXT,
  landmark TEXT,
  latitude DOUBLE PRECISION,
  longitude DOUBLE PRECISION,
  is_default BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. restaurant_categories (referenced by restaurants)
CREATE TABLE IF NOT EXISTS public.restaurant_categories (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  name TEXT NOT NULL UNIQUE,
  slug TEXT NOT NULL UNIQUE,
  icon_name TEXT,
  sort_order INTEGER NOT NULL DEFAULT 0,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. restaurants
CREATE TABLE IF NOT EXISTS public.restaurants (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  owner_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
  category_id UUID REFERENCES public.restaurant_categories(id) ON DELETE SET NULL,
  name TEXT NOT NULL,
  description TEXT,
  phone TEXT NOT NULL,
  email TEXT NOT NULL,
  address TEXT NOT NULL,
  city TEXT NOT NULL DEFAULT 'Skardu',
  latitude DOUBLE PRECISION,
  longitude DOUBLE PRECISION,
  logo_url TEXT,
  cover_url TEXT,
  opening_hours TEXT NOT NULL DEFAULT '09:00 - 23:00',
  delivery_time_mins INTEGER NOT NULL DEFAULT 30,
  delivery_fee_pkr INTEGER NOT NULL DEFAULT 100,
  minimum_order_pkr INTEGER NOT NULL DEFAULT 300,
  commission_percent NUMERIC(5,2) NOT NULL DEFAULT 15.00,
  rating NUMERIC(3,2) NOT NULL DEFAULT 4.80,
  total_reviews INTEGER NOT NULL DEFAULT 0,
  is_open BOOLEAN NOT NULL DEFAULT TRUE,
  is_delivery_available BOOLEAN NOT NULL DEFAULT TRUE,
  is_featured BOOLEAN NOT NULL DEFAULT FALSE,
  approval_status TEXT NOT NULL DEFAULT 'pending' CHECK (approval_status IN ('pending','approved','rejected','suspended')),
  bank_name TEXT,
  bank_account_title TEXT,
  bank_iban TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. restaurant_members
CREATE TABLE IF NOT EXISTS public.restaurant_members (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  staff_role TEXT NOT NULL DEFAULT 'staff' CHECK (staff_role IN ('owner','manager','kitchen','cashier','staff')),
  permissions JSONB NOT NULL DEFAULT '{"orders": true, "menu": true, "reports": false, "settings": false}'::jsonb,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE(restaurant_id, user_id)
);

-- 6. restaurant_documents
CREATE TABLE IF NOT EXISTS public.restaurant_documents (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE CASCADE,
  document_type TEXT NOT NULL,
  document_url TEXT NOT NULL,
  verified_status TEXT NOT NULL DEFAULT 'pending' CHECK (verified_status IN ('pending','verified','rejected')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. food_categories
CREATE TABLE IF NOT EXISTS public.food_categories (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  name TEXT NOT NULL UNIQUE,
  slug TEXT NOT NULL UNIQUE,
  image_url TEXT,
  sort_order INTEGER NOT NULL DEFAULT 0,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. food_items
CREATE TABLE IF NOT EXISTS public.food_items (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE CASCADE,
  category_id UUID REFERENCES public.food_categories(id) ON DELETE SET NULL,
  name TEXT NOT NULL,
  description TEXT,
  price_pkr INTEGER NOT NULL CHECK (price_pkr >= 0),
  discount_price_pkr INTEGER CHECK (discount_price_pkr IS NULL OR discount_price_pkr >= 0),
  image_url TEXT,
  is_available BOOLEAN NOT NULL DEFAULT TRUE,
  is_out_of_stock BOOLEAN NOT NULL DEFAULT FALSE,
  is_best_seller BOOLEAN NOT NULL DEFAULT FALSE,
  is_recommended BOOLEAN NOT NULL DEFAULT FALSE,
  prep_time_mins INTEGER NOT NULL DEFAULT 20,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 10. food_variants
CREATE TABLE IF NOT EXISTS public.food_variants (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  food_item_id UUID NOT NULL REFERENCES public.food_items(id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  price_delta_pkr INTEGER NOT NULL DEFAULT 0,
  is_default BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. food_addons
CREATE TABLE IF NOT EXISTS public.food_addons (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  food_item_id UUID NOT NULL REFERENCES public.food_items(id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  price_pkr INTEGER NOT NULL DEFAULT 0 CHECK (price_pkr >= 0),
  is_available BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 12. carts
CREATE TABLE IF NOT EXISTS public.carts (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  customer_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  restaurant_id UUID REFERENCES public.restaurants(id) ON DELETE SET NULL,
  special_instructions TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE(customer_id)
);

-- 13. cart_items
CREATE TABLE IF NOT EXISTS public.cart_items (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  cart_id UUID NOT NULL REFERENCES public.carts(id) ON DELETE CASCADE,
  food_item_id UUID NOT NULL REFERENCES public.food_items(id) ON DELETE CASCADE,
  variant_id UUID REFERENCES public.food_variants(id) ON DELETE SET NULL,
  selected_addon_ids UUID[] NOT NULL DEFAULT '{}',
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  special_note TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 17. riders (referenced by orders and delivery_assignments)
CREATE TABLE IF NOT EXISTS public.riders (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
  full_name TEXT NOT NULL,
  phone TEXT NOT NULL,
  email TEXT NOT NULL,
  cnic_number TEXT NOT NULL,
  vehicle_type TEXT NOT NULL DEFAULT 'Motorcycle',
  vehicle_registration TEXT NOT NULL,
  address TEXT NOT NULL,
  city TEXT NOT NULL DEFAULT 'Skardu',
  profile_photo_url TEXT,
  is_online BOOLEAN NOT NULL DEFAULT FALSE,
  approval_status TEXT NOT NULL DEFAULT 'pending' CHECK (approval_status IN ('pending','approved','rejected','suspended')),
  total_deliveries INTEGER NOT NULL DEFAULT 0,
  rating NUMERIC(3,2) NOT NULL DEFAULT 4.90,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 21. coupons
CREATE TABLE IF NOT EXISTS public.coupons (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  code TEXT NOT NULL UNIQUE,
  title TEXT NOT NULL,
  discount_type TEXT NOT NULL CHECK (discount_type IN ('percentage','fixed')),
  discount_value INTEGER NOT NULL CHECK (discount_value > 0),
  min_order_pkr INTEGER NOT NULL DEFAULT 0,
  max_discount_pkr INTEGER,
  expires_at TIMESTAMPTZ NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 14. orders
CREATE TABLE IF NOT EXISTS public.orders (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  order_number TEXT NOT NULL UNIQUE,
  customer_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE RESTRICT,
  rider_id UUID REFERENCES public.riders(id) ON DELETE SET NULL,
  coupon_id UUID REFERENCES public.coupons(id) ON DELETE SET NULL,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (
    status IN ('pending','confirmed','preparing','ready_for_pickup','rider_assigned','picked_up','on_the_way','delivered','rejected','cancelled')
  ),
  subtotal_pkr INTEGER NOT NULL DEFAULT 0 CHECK (subtotal_pkr >= 0),
  delivery_fee_pkr INTEGER NOT NULL DEFAULT 0 CHECK (delivery_fee_pkr >= 0),
  discount_pkr INTEGER NOT NULL DEFAULT 0 CHECK (discount_pkr >= 0),
  tax_pkr INTEGER NOT NULL DEFAULT 0 CHECK (tax_pkr >= 0),
  total_pkr INTEGER NOT NULL DEFAULT 0 CHECK (total_pkr >= 0),
  payment_method TEXT NOT NULL DEFAULT 'cod' CHECK (payment_method IN ('cod','online_ready')),
  payment_status TEXT NOT NULL DEFAULT 'pending' CHECK (payment_status IN ('pending','paid','refunded','failed')),
  delivery_address TEXT NOT NULL,
  delivery_city TEXT NOT NULL DEFAULT 'Skardu',
  delivery_latitude DOUBLE PRECISION,
  delivery_longitude DOUBLE PRECISION,
  customer_phone TEXT NOT NULL,
  delivery_instructions TEXT,
  delivery_pin TEXT NOT NULL DEFAULT LPAD((FLOOR(RANDOM() * 9000) + 1000)::TEXT, 4, '0'),
  prep_time_mins INTEGER NOT NULL DEFAULT 25,
  placed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  delivered_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 15. order_items
CREATE TABLE IF NOT EXISTS public.order_items (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  food_item_id UUID REFERENCES public.food_items(id) ON DELETE SET NULL,
  item_name TEXT NOT NULL,
  variant_name TEXT,
  addon_names TEXT[] NOT NULL DEFAULT '{}',
  unit_price_pkr INTEGER NOT NULL CHECK (unit_price_pkr >= 0),
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  line_total_pkr INTEGER NOT NULL CHECK (line_total_pkr >= 0),
  special_note TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 16. order_status_history
CREATE TABLE IF NOT EXISTS public.order_status_history (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  status TEXT NOT NULL,
  changed_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
  note TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 18. rider_documents
CREATE TABLE IF NOT EXISTS public.rider_documents (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  rider_id UUID NOT NULL REFERENCES public.riders(id) ON DELETE CASCADE,
  document_type TEXT NOT NULL,
  document_url TEXT NOT NULL,
  verified_status TEXT NOT NULL DEFAULT 'pending' CHECK (verified_status IN ('pending','verified','rejected')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 19. rider_locations
CREATE TABLE IF NOT EXISTS public.rider_locations (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  rider_id UUID NOT NULL REFERENCES public.riders(id) ON DELETE CASCADE,
  order_id UUID REFERENCES public.orders(id) ON DELETE SET NULL,
  latitude DOUBLE PRECISION NOT NULL,
  longitude DOUBLE PRECISION NOT NULL,
  heading DOUBLE PRECISION DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 20. delivery_assignments
CREATE TABLE IF NOT EXISTS public.delivery_assignments (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  rider_id UUID NOT NULL REFERENCES public.riders(id) ON DELETE CASCADE,
  status TEXT NOT NULL DEFAULT 'offered' CHECK (status IN ('offered','accepted','arrived_restaurant','picked_up','on_the_way','arrived_customer','delivered','rejected')),
  distance_km NUMERIC(6,2),
  rider_fee_pkr INTEGER NOT NULL DEFAULT 80,
  cash_collected_pkr INTEGER NOT NULL DEFAULT 0,
  assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 22. coupon_usage
CREATE TABLE IF NOT EXISTS public.coupon_usage (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  coupon_id UUID NOT NULL REFERENCES public.coupons(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  discount_applied_pkr INTEGER NOT NULL,
  used_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 23. reviews
CREATE TABLE IF NOT EXISTS public.reviews (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  customer_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE CASCADE,
  rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE(order_id, customer_id)
);

-- 24. favorites
CREATE TABLE IF NOT EXISTS public.favorites (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  restaurant_id UUID REFERENCES public.restaurants(id) ON DELETE CASCADE,
  food_item_id UUID REFERENCES public.food_items(id) ON DELETE CASCADE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 25. notifications
CREATE TABLE IF NOT EXISTS public.notifications (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  target_role TEXT NOT NULL,
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  type TEXT NOT NULL DEFAULT 'order',
  reference_id UUID,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 26. commissions
CREATE TABLE IF NOT EXISTS public.commissions (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  order_id UUID NOT NULL UNIQUE REFERENCES public.orders(id) ON DELETE CASCADE,
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE CASCADE,
  commission_percent NUMERIC(5,2) NOT NULL,
  commission_amount_pkr INTEGER NOT NULL,
  restaurant_net_pkr INTEGER NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 27. restaurant_payouts
CREATE TABLE IF NOT EXISTS public.restaurant_payouts (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  restaurant_id UUID NOT NULL REFERENCES public.restaurants(id) ON DELETE CASCADE,
  amount_pkr INTEGER NOT NULL CHECK (amount_pkr > 0),
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','processing','paid')),
  reference_no TEXT,
  paid_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 28. rider_earnings
CREATE TABLE IF NOT EXISTS public.rider_earnings (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  rider_id UUID NOT NULL REFERENCES public.riders(id) ON DELETE CASCADE,
  order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  delivery_fee_pkr INTEGER NOT NULL,
  tip_pkr INTEGER NOT NULL DEFAULT 0,
  cash_collected_pkr INTEGER NOT NULL DEFAULT 0,
  payout_status TEXT NOT NULL DEFAULT 'pending' CHECK (payout_status IN ('pending','settled')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 29. support_tickets
CREATE TABLE IF NOT EXISTS public.support_tickets (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  role TEXT NOT NULL,
  order_id UUID REFERENCES public.orders(id) ON DELETE SET NULL,
  subject TEXT NOT NULL,
  message TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open','in_progress','resolved','closed')),
  admin_reply TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 30. banners
CREATE TABLE IF NOT EXISTS public.banners (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  title TEXT NOT NULL,
  subtitle TEXT,
  image_url TEXT,
  promo_code TEXT,
  city TEXT NOT NULL DEFAULT 'All',
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 31. platform_settings
CREATE TABLE IF NOT EXISTS public.platform_settings (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  platform_name TEXT NOT NULL DEFAULT 'Skardu Food',
  support_phone TEXT NOT NULL DEFAULT '+92 5815 450100',
  support_email TEXT NOT NULL DEFAULT 'support@skardufood.pk',
  default_commission_percent NUMERIC(5,2) NOT NULL DEFAULT 15.00,
  base_delivery_fee_pkr INTEGER NOT NULL DEFAULT 100,
  tax_percent NUMERIC(5,2) NOT NULL DEFAULT 0.00,
  service_areas TEXT[] NOT NULL DEFAULT ARRAY['Skardu','Gilgit','Hunza','Nagar','Ghizer','Astore','Diamer'],
  announcement_banner TEXT,
  timezone TEXT NOT NULL DEFAULT 'Asia/Karachi',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 32. admin_activity_logs
CREATE TABLE IF NOT EXISTS public.admin_activity_logs (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  admin_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
  action TEXT NOT NULL,
  target_table TEXT NOT NULL,
  target_id UUID,
  details JSONB,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_restaurants_city_status ON public.restaurants(city, approval_status);
CREATE INDEX IF NOT EXISTS idx_food_items_restaurant ON public.food_items(restaurant_id, is_available);
CREATE INDEX IF NOT EXISTS idx_orders_customer ON public.orders(customer_id, placed_at DESC);
CREATE INDEX IF NOT EXISTS idx_orders_restaurant ON public.orders(restaurant_id, status);
CREATE INDEX IF NOT EXISTS idx_orders_rider ON public.orders(rider_id, status);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON public.notifications(user_id, is_read, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rider_locations_rider ON public.rider_locations(rider_id, updated_at DESC);

-- Server-side order total recalculation & validation trigger
CREATE OR REPLACE FUNCTION public.validate_order_totals()
RETURNS TRIGGER AS $$
DECLARE
  calc_subtotal INTEGER := 0;
BEGIN
  SELECT COALESCE(SUM(line_total_pkr), 0) INTO calc_subtotal
  FROM public.order_items WHERE order_id = NEW.id;
  IF calc_subtotal > 0 THEN
    NEW.subtotal_pkr = calc_subtotal;
  END IF;
  NEW.total_pkr = GREATEST(0, NEW.subtotal_pkr + NEW.delivery_fee_pkr + NEW.tax_pkr - NEW.discount_pkr);
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_validate_order_totals ON public.orders;
CREATE TRIGGER trg_validate_order_totals
  BEFORE UPDATE ON public.orders
  FOR EACH ROW EXECUTE FUNCTION public.validate_order_totals();

-- Updated_at triggers
DO $$
DECLARE
  tbl TEXT;
BEGIN
  FOR tbl IN SELECT unnest(ARRAY[
    'profiles','addresses','restaurant_categories','restaurants','restaurant_members',
    'restaurant_documents','food_categories','food_items','carts','cart_items',
    'riders','coupons','orders','rider_documents','delivery_assignments',
    'restaurant_payouts','support_tickets','banners','platform_settings'
  ])
  LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_updated_%I ON public.%I;', tbl, tbl);
    EXECUTE format('CREATE TRIGGER trg_updated_%I BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.handle_updated_at();', tbl, tbl);
  END LOOP;
END $$;

-- ============================================================================
-- ROW LEVEL SECURITY (RLS) POLICIES
-- ============================================================================
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.addresses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.restaurants ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.restaurant_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.restaurant_documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.restaurant_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.food_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.food_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.food_variants ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.food_addons ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.carts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cart_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_status_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.riders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rider_documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rider_locations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.delivery_assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.coupons ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.coupon_usage ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.favorites ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.commissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.restaurant_payouts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rider_earnings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.support_tickets ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.banners ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.platform_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_activity_logs ENABLE ROW LEVEL SECURITY;

-- Profiles: own profile or admin
CREATE POLICY "profiles_select" ON public.profiles FOR SELECT USING (auth.uid() = id OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "profiles_update_own" ON public.profiles FOR UPDATE USING (auth.uid() = id OR public.has_role(auth.uid(), 'admin'));

-- User roles: own roles or admin
CREATE POLICY "roles_select" ON public.user_roles FOR SELECT USING (auth.uid() = user_id OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "roles_admin_manage" ON public.user_roles FOR ALL USING (public.has_role(auth.uid(), 'admin'));

-- Addresses: owner or admin
CREATE POLICY "addresses_own" ON public.addresses FOR ALL USING (auth.uid() = user_id OR public.has_role(auth.uid(), 'admin'));

-- Public catalog reads
CREATE POLICY "public_food_cats" ON public.food_categories FOR SELECT USING (is_active = TRUE OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "admin_food_cats" ON public.food_categories FOR ALL USING (public.has_role(auth.uid(), 'admin'));
CREATE POLICY "public_rest_cats" ON public.restaurant_categories FOR SELECT USING (is_active = TRUE OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "admin_rest_cats" ON public.restaurant_categories FOR ALL USING (public.has_role(auth.uid(), 'admin'));
CREATE POLICY "public_banners" ON public.banners FOR SELECT USING (is_active = TRUE OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "admin_banners" ON public.banners FOR ALL USING (public.has_role(auth.uid(), 'admin'));
CREATE POLICY "public_settings" ON public.platform_settings FOR SELECT USING (TRUE);
CREATE POLICY "admin_settings" ON public.platform_settings FOR ALL USING (public.has_role(auth.uid(), 'admin'));

-- Restaurants: approved visible to all; owners/members see own; cannot self-approve
CREATE POLICY "restaurants_select" ON public.restaurants FOR SELECT USING (
  approval_status = 'approved'
  OR owner_id = auth.uid()
  OR EXISTS (SELECT 1 FROM public.restaurant_members rm WHERE rm.restaurant_id = id AND rm.user_id = auth.uid() AND rm.is_active = TRUE)
  OR public.has_role(auth.uid(), 'admin')
);
CREATE POLICY "restaurants_insert" ON public.restaurants FOR INSERT WITH CHECK (
  owner_id = auth.uid() AND approval_status = 'pending'
);
CREATE POLICY "restaurants_update_owner" ON public.restaurants FOR UPDATE USING (
  owner_id = auth.uid() OR public.has_role(auth.uid(), 'admin')
) WITH CHECK (
  public.has_role(auth.uid(), 'admin') OR (approval_status <> 'approved' OR approval_status = (SELECT r.approval_status FROM public.restaurants r WHERE r.id = id))
);

-- Food items / variants / addons
CREATE POLICY "food_items_select" ON public.food_items FOR SELECT USING (TRUE);
CREATE POLICY "food_items_manage" ON public.food_items FOR ALL USING (
  EXISTS (SELECT 1 FROM public.restaurants r WHERE r.id = restaurant_id AND r.owner_id = auth.uid())
  OR EXISTS (SELECT 1 FROM public.restaurant_members rm WHERE rm.restaurant_id = restaurant_id AND rm.user_id = auth.uid() AND rm.is_active = TRUE)
  OR public.has_role(auth.uid(), 'admin')
);

-- Orders: strict role-scoped access
CREATE POLICY "orders_select" ON public.orders FOR SELECT USING (
  customer_id = auth.uid()
  OR EXISTS (SELECT 1 FROM public.restaurants r WHERE r.id = restaurant_id AND r.owner_id = auth.uid())
  OR EXISTS (SELECT 1 FROM public.restaurant_members rm WHERE rm.restaurant_id = restaurant_id AND rm.user_id = auth.uid() AND rm.is_active = TRUE)
  OR EXISTS (SELECT 1 FROM public.riders rd WHERE rd.id = rider_id AND rd.user_id = auth.uid())
  OR (status = 'ready_for_pickup' AND rider_id IS NULL AND public.has_role(auth.uid(), 'rider'))
  OR public.has_role(auth.uid(), 'admin')
);
CREATE POLICY "orders_insert_customer" ON public.orders FOR INSERT WITH CHECK (
  customer_id = auth.uid() AND status = 'pending'
);
CREATE POLICY "orders_update_scoped" ON public.orders FOR UPDATE USING (
  (customer_id = auth.uid() AND status = 'pending')
  OR EXISTS (SELECT 1 FROM public.restaurants r WHERE r.id = restaurant_id AND r.owner_id = auth.uid())
  OR EXISTS (SELECT 1 FROM public.restaurant_members rm WHERE rm.restaurant_id = restaurant_id AND rm.user_id = auth.uid() AND rm.is_active = TRUE)
  OR EXISTS (SELECT 1 FROM public.riders rd WHERE rd.id = rider_id AND rd.user_id = auth.uid())
  OR public.has_role(auth.uid(), 'admin')
);

-- Riders: own profile, admin, or customer viewing assigned rider
CREATE POLICY "riders_select" ON public.riders FOR SELECT USING (
  user_id = auth.uid()
  OR public.has_role(auth.uid(), 'admin')
  OR EXISTS (SELECT 1 FROM public.orders o WHERE o.rider_id = id AND o.customer_id = auth.uid())
);
CREATE POLICY "riders_insert" ON public.riders FOR INSERT WITH CHECK (
  user_id = auth.uid() AND approval_status = 'pending'
);
CREATE POLICY "riders_update" ON public.riders FOR UPDATE USING (
  user_id = auth.uid() OR public.has_role(auth.uid(), 'admin')
);

-- Notifications, Favorites, Carts, Support Tickets
CREATE POLICY "notifications_own" ON public.notifications FOR ALL USING (user_id = auth.uid() OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "favorites_own" ON public.favorites FOR ALL USING (user_id = auth.uid());
CREATE POLICY "carts_own" ON public.carts FOR ALL USING (customer_id = auth.uid());
CREATE POLICY "support_own" ON public.support_tickets FOR ALL USING (user_id = auth.uid() OR public.has_role(auth.uid(), 'admin'));
CREATE POLICY "admin_logs_only" ON public.admin_activity_logs FOR ALL USING (public.has_role(auth.uid(), 'admin'));

-- Realtime publication
ALTER PUBLICATION supabase_realtime ADD TABLE public.orders;
ALTER PUBLICATION supabase_realtime ADD TABLE public.order_status_history;
ALTER PUBLICATION supabase_realtime ADD TABLE public.rider_locations;
ALTER PUBLICATION supabase_realtime ADD TABLE public.notifications;
ALTER PUBLICATION supabase_realtime ADD TABLE public.delivery_assignments;

-- Storage buckets (food-images, restaurant-assets, verification-docs)
INSERT INTO storage.buckets (id, name, public) VALUES ('food-images', 'food-images', TRUE) ON CONFLICT (id) DO NOTHING;
INSERT INTO storage.buckets (id, name, public) VALUES ('restaurant-assets', 'restaurant-assets', TRUE) ON CONFLICT (id) DO NOTHING;
INSERT INTO storage.buckets (id, name, public) VALUES ('verification-docs', 'verification-docs', FALSE) ON CONFLICT (id) DO NOTHING;
