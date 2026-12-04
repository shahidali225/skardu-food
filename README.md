# Skardu Food — Multi-Vendor Food Delivery Platform

**Skardu Food** (`com.skardufood.app`) is a unified native Android application (Kotlin + Jetpack Compose + Material 3) designed for **Skardu, Gilgit, Hunza, Nagar, Ghizer, Astore, and Diamer**, scalable across Pakistan.

## Unified Four-Role Architecture

1. **Customer Dashboard**: Browse Gilgit-Baltistan restaurants by city & category, view menus with variants/add-ons, apply coupons (`KARAKORAM`, `SKARDU200`, `HUNZA15`), pin delivery location on OpenStreetMap, place orders, cancel pending orders, reorder, review restaurants, and track live delivery progress.
2. **Restaurant Dashboard**: Multi-branch business switcher, kitchen order queue (`Accept`, `Reject`, `Preparing`, `Ready for Pickup`), full Menu & Variant/Add-on CRUD, availability & out-of-stock toggles, staff management, sales analytics, and CSV reports.
3. **Delivery Rider Dashboard**: Online/Offline GPS toggle (active only when online or on delivery), delivery request inbox with pickup/dropoff distances, step-by-step delivery workflow with 4-digit customer PIN verification, OpenStreetMap navigation, and earnings ledger.
4. **Super Admin Dashboard**: Platform KPIs, Restaurant & Rider approval queues, commission & payout controls, order dispute resolution, customer account activation, coupon & banner management, service area configuration, CSV export, and audit logs.

## Localization & Regional Formatting
- **Languages**: English, Urdu (full RTL layout), Chinese, Korean, Filipino.
- **Currency**: PKR (`PKR 1,250`).
- **Phone**: Pakistan mobile validation (`03XX-XXXXXXX` / `+92 3XX XXXXXXX`).
- **Timezone**: `Asia/Karachi` (`PKT`).

## Supabase Backend Setup (Optional Cloud Sync)
1. Create a free project at [supabase.com](https://supabase.com).
2. Open the **SQL Editor** and run `supabase/migrations/001_skardu_food_schema.sql` (32 tables, RLS policies, triggers, Realtime publication, storage buckets).
3. Run `supabase/seed.sql` to populate Gilgit-Baltistan categories, coupons, banners, and settings.
4. Enter your **Project URL** and **Public Anon Key** in the app's Cloud Config icon on the Login screen (or in AI Studio Secrets). Never place a `service_role` key in the mobile app.

## Building the APK from an Android Smartphone (GitHub Actions)
1. Push this repository to GitHub.
2. Open the **Actions** tab on GitHub (mobile browser or GitHub app) and run **Build Skardu Food Android APK**.
3. Wait for the workflow to complete and download the `skardu-food-debug-apk` artifact directly onto your Android phone.
