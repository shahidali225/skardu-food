-- ============================================================================
-- SKARDU FOOD - Seed Data (Gilgit-Baltistan Marketplace)
-- Safe initial catalog & settings (no public admin credentials exposed)
-- ============================================================================

INSERT INTO public.platform_settings (
  platform_name, support_phone, support_email, default_commission_percent,
  base_delivery_fee_pkr, tax_percent, service_areas, announcement_banner, timezone
) VALUES (
  'Skardu Food',
  '+92 5815 450100',
  'support@skardufood.pk',
  15.00,
  100,
  0.00,
  ARRAY['Skardu','Gilgit','Hunza','Nagar','Ghizer','Astore','Diamer'],
  'Free delivery in Skardu Town on orders above PKR 1,500 with code KARAKORAM!',
  'Asia/Karachi'
) ON CONFLICT DO NOTHING;

INSERT INTO public.restaurant_categories (name, slug, icon_name, sort_order) VALUES
  ('Balti & Mountain Cuisine', 'balti-mountain', 'mountain', 1),
  ('Pakistani & Karahi', 'pakistani-karahi', 'flame', 2),
  ('Fast Food & Burgers', 'fast-food', 'burger', 3),
  ('Pizza & Italian', 'pizza', 'pizza', 4),
  ('Chinese & Momos', 'chinese-momos', 'soup', 5),
  ('Cafes & Bakery', 'cafes-bakery', 'coffee', 6)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO public.food_categories (name, slug, sort_order) VALUES
  ('Pizza', 'pizza', 1),
  ('Burgers', 'burgers', 2),
  ('Fast Food', 'fast-food', 3),
  ('Pakistani Food', 'pakistani-food', 4),
  ('Chinese Food', 'chinese-food', 5),
  ('BBQ', 'bbq', 6),
  ('Biryani', 'biryani', 7),
  ('Desi Food', 'desi-food', 8),
  ('Breakfast', 'breakfast', 9),
  ('Desserts', 'desserts', 10),
  ('Beverages', 'beverages', 11),
  ('Other', 'other', 12)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO public.coupons (code, title, discount_type, discount_value, min_order_pkr, max_discount_pkr, expires_at, is_active) VALUES
  ('KARAKORAM', '20% Off Mountain Feast', 'percentage', 20, 800, 500, NOW() + INTERVAL '90 days', TRUE),
  ('SKARDU200', 'PKR 200 Flat Discount', 'fixed', 200, 1000, 200, NOW() + INTERVAL '60 days', TRUE),
  ('HUNZA15', '15% Off Hunza & Gilgit Orders', 'percentage', 15, 600, 350, NOW() + INTERVAL '45 days', TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO public.banners (title, subtitle, promo_code, city, is_active, sort_order) VALUES
  ('Taste of Skardu & Karakoram', 'Hot Balti Mamtu, Mutton Karahi & Chai delivered in 30 mins', 'KARAKORAM', 'Skardu', TRUE, 1),
  ('Weekend Biryani & BBQ Fest', 'Save PKR 200 on orders above PKR 1,000 across Gilgit-Baltistan', 'SKARDU200', 'All', TRUE, 2)
ON CONFLICT DO NOTHING;
