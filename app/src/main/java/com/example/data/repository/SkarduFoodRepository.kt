package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.core.Formatters
import com.example.core.GbRegions
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseRestClient
import kotlinx.coroutines.flow.*
import java.util.UUID

private val Context.skarduPrefs by preferencesDataStore(name = "skardu_food_prefs")

class SkarduFoodRepository(private val context: Context) {
    private val db = SkarduFoodDatabase.getInstance(context)
    val supabase = SupabaseRestClient()

    private val KEY_USER_ID = stringPreferencesKey("current_user_id")
    private val KEY_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_CITY = stringPreferencesKey("selected_city")
    private val KEY_ACTIVE_RESTAURANT_ID = stringPreferencesKey("active_restaurant_id")

    val currentUserIdFlow: Flow<String?> = context.skarduPrefs.data.map { it[KEY_USER_ID] }
    val languageFlow: Flow<AppLanguage> = context.skarduPrefs.data.map { AppLanguage.fromCode(it[KEY_LANGUAGE] ?: "en") }
    val selectedCityFlow: Flow<String> = context.skarduPrefs.data.map { it[KEY_CITY] ?: "Skardu" }
    val activeRestaurantIdFlow: Flow<String?> = context.skarduPrefs.data.map { it[KEY_ACTIVE_RESTAURANT_ID] }

    val usersFlow: Flow<List<UserProfile>> = db.userDao().observeAll().map { list -> list.map { it.toDomain() } }
    val restaurantsFlow: Flow<List<Restaurant>> = db.restaurantDao().observeAll().map { list -> list.map { it.toDomain() } }
    val membersFlow: Flow<List<RestaurantMember>> = db.restaurantMemberDao().observeAll().map { list -> list.map { it.toDomain() } }
    val foodItemsFlow: Flow<List<FoodItem>> = db.foodItemDao().observeAll().map { list -> list.map { it.toDomain() } }
    val ordersFlow: Flow<List<Order>> = db.orderDao().observeAll().map { list -> list.map { it.toDomain() } }
    val orderHistoryFlow: Flow<List<OrderStatusEvent>> = db.orderHistoryDao().observeAll().map { list -> list.map { it.toDomain() } }
    val ridersFlow: Flow<List<RiderProfile>> = db.riderDao().observeAll().map { list -> list.map { it.toDomain() } }
    val couponsFlow: Flow<List<Coupon>> = db.couponDao().observeAll().map { list -> list.map { it.toDomain() } }
    val reviewsFlow: Flow<List<Review>> = db.reviewDao().observeAll().map { list -> list.map { it.toDomain() } }
    val favoritesFlow: Flow<List<FavoriteEntity>> = db.favoriteDao().observeAll()
    val notificationsFlow: Flow<List<AppNotification>> = db.notificationDao().observeAll().map { list -> list.map { it.toDomain() } }
    val payoutsFlow: Flow<List<RestaurantPayout>> = db.financeDao().observePayouts().map { list -> list.map { it.toDomain() } }
    val riderEarningsFlow: Flow<List<RiderEarning>> = db.financeDao().observeRiderEarnings().map { list -> list.map { it.toDomain() } }
    val supportTicketsFlow: Flow<List<SupportTicket>> = db.supportDao().observeAll().map { list -> list.map { it.toDomain() } }
    val bannersFlow: Flow<List<PromoBanner>> = db.platformDao().observeBanners().map { list -> list.map { it.toDomain() } }
    val settingsFlow: Flow<PlatformSettings> = db.platformDao().observeSettings().map { it?.toDomain() ?: PlatformSettings() }
    val adminLogsFlow: Flow<List<AdminActivityLog>> = db.platformDao().observeAdminLogs().map { list -> list.map { it.toDomain() } }

    fun addressesForUser(userId: String): Flow<List<SavedAddress>> =
        db.addressDao().observeForUser(userId).map { list -> list.map { it.toDomain() } }

    suspend fun initialize() {
        SeedData.populateIfEmpty(db)
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.skarduPrefs.edit { it[KEY_LANGUAGE] = lang.code }
    }

    suspend fun setSelectedCity(city: String) {
        context.skarduPrefs.edit { it[KEY_CITY] = city }
    }

    suspend fun setActiveRestaurantId(restaurantId: String) {
        context.skarduPrefs.edit { it[KEY_ACTIVE_RESTAURANT_ID] = restaurantId }
    }

    suspend fun configureSupabase(url: String, anonKey: String) {
        supabase.updateConfig(SupabaseConfig(url.trim(), anonKey.trim()))
    }

    // =========================================================================
    // AUTHENTICATION & REGISTRATION
    // =========================================================================

    suspend fun login(email: String, password: String): Result<UserProfile> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid email and password."))
        }
        if (supabase.isConfigured()) {
            val remote = supabase.signInWithPassword(cleanEmail, password)
            if (remote.accessToken == null && remote.errorMessage != null) {
                return Result.failure(IllegalStateException(remote.errorMessage))
            }
        }
        val user = db.userDao().getByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for $cleanEmail."))
        if (!user.isActive) {
            return Result.failure(IllegalStateException("This account has been deactivated by Admin."))
        }
        if (user.passwordHash != SeedData.sha256(password)) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        context.skarduPrefs.edit { it[KEY_USER_ID] = user.id }
        return Result.success(user.toDomain())
    }

    suspend fun enterDemoSession(role: UserRole): Result<UserProfile> {
        // Safe dev-only demo mode: quick sign-in for Customer, Restaurant, Rider, or dev Admin sandbox
        val targetId = when (role) {
            UserRole.CUSTOMER -> "usr_cust_1"
            UserRole.RESTAURANT -> "usr_rest_1"
            UserRole.RIDER -> "usr_rider_1"
            UserRole.ADMIN -> "usr_admin_1"
        }
        val user = db.userDao().getById(targetId)
            ?: return Result.failure(IllegalStateException("Demo user unavailable"))
        context.skarduPrefs.edit { it[KEY_USER_ID] = user.id }
        return Result.success(user.toDomain())
    }

    suspend fun registerCustomer(fullName: String, email: String, phone: String, password: String, city: String): Result<UserProfile> {
        if (fullName.isBlank()) return Result.failure(IllegalArgumentException("Full name is required."))
        if (!email.contains("@")) return Result.failure(IllegalArgumentException("Valid email is required."))
        if (!Formatters.isValidPakPhone(phone)) return Result.failure(IllegalArgumentException("Use Pakistan mobile format (e.g. 03455123456)."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (db.userDao().getByEmail(email.trim()) != null) return Result.failure(IllegalArgumentException("Email already registered."))

        if (supabase.isConfigured()) {
            supabase.signUp(email.trim(), password, fullName.trim(), phone.trim())
        }
        val id = "usr_${UUID.randomUUID().toString().take(8)}"
        val entity = UserEntity(id, fullName.trim(), email.trim(), SeedData.sha256(password), phone.trim(), city, UserRole.CUSTOMER.key, true, "en", System.currentTimeMillis())
        db.userDao().upsert(entity)
        val center = GbRegions.cityCenters[city] ?: GbRegions.cityCenters.getValue("Skardu")
        db.addressDao().upsert(SavedAddressEntity("addr_${UUID.randomUUID().toString().take(6)}", id, "Home", "Main Bazaar, $city", city, "City Center", center.latitude, center.longitude, true))
        context.skarduPrefs.edit { it[KEY_USER_ID] = id }
        return Result.success(entity.toDomain())
    }

    suspend fun registerRestaurantOwner(
        ownerName: String,
        restaurantName: String,
        category: String,
        description: String,
        email: String,
        phone: String,
        address: String,
        city: String,
        openingHours: String,
        bankName: String,
        bankIban: String,
        documentRef: String,
        password: String
    ): Result<UserProfile> {
        if (ownerName.isBlank() || restaurantName.isBlank()) return Result.failure(IllegalArgumentException("Owner and restaurant name are required."))
        if (!Formatters.isValidPakPhone(phone)) return Result.failure(IllegalArgumentException("Enter valid Pakistan phone (03XX-XXXXXXX)."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (db.userDao().getByEmail(email.trim()) != null) return Result.failure(IllegalArgumentException("Email already registered."))

        val userId = "usr_${UUID.randomUUID().toString().take(8)}"
        val restId = "rest_${UUID.randomUUID().toString().take(8)}"
        val user = UserEntity(userId, ownerName.trim(), email.trim(), SeedData.sha256(password), phone.trim(), city, UserRole.RESTAURANT.key, true, "en", System.currentTimeMillis())
        db.userDao().upsert(user)

        val center = GbRegions.cityCenters[city] ?: GbRegions.cityCenters.getValue("Skardu")
        // Security Rule: Restaurant registration ALWAYS starts as PENDING; owners cannot self-approve.
        val rest = RestaurantEntity(
            id = restId, ownerId = userId, name = restaurantName.trim(), category = category,
            description = description.ifBlank { "Fresh food delivered in $city" },
            phone = phone.trim(), email = email.trim(), address = address.trim(), city = city,
            latitude = center.latitude, longitude = center.longitude,
            openingHours = openingHours.ifBlank { "09:00 - 23:00" },
            deliveryTimeMins = 30, deliveryFeePkr = 100, minimumOrderPkr = 350,
            commissionPercent = 15.0, rating = 5.0, totalReviews = 0,
            isOpen = false, isDeliveryAvailable = true, isFeatured = false,
            approvalStatusKey = ApprovalStatus.PENDING.key,
            bankName = bankName, bankIban = bankIban, documentRef = documentRef.ifBlank { "DOC-SUBMITTED" },
            imageResKey = "karahi"
        )
        db.restaurantDao().upsert(rest)
        db.restaurantMemberDao().upsert(
            RestaurantMemberEntity("rm_${UUID.randomUUID().toString().take(6)}", restId, userId, ownerName.trim(), email.trim(), "owner", true, true, true, true)
        )
        notifyAdmins("New Restaurant Registration", "$restaurantName ($city) submitted documents for approval.", "approval", restId)
        context.skarduPrefs.edit { it[KEY_USER_ID] = userId; it[KEY_ACTIVE_RESTAURANT_ID] = restId }
        return Result.success(user.toDomain())
    }

    suspend fun registerRider(
        fullName: String,
        email: String,
        phone: String,
        cnic: String,
        vehicleType: String,
        vehicleReg: String,
        address: String,
        city: String,
        documentRef: String,
        password: String
    ): Result<UserProfile> {
        if (fullName.isBlank() || cnic.isBlank() || vehicleReg.isBlank()) {
            return Result.failure(IllegalArgumentException("Full name, CNIC, and vehicle registration are required."))
        }
        if (!Formatters.isValidPakPhone(phone)) return Result.failure(IllegalArgumentException("Enter valid Pakistan mobile number."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (db.userDao().getByEmail(email.trim()) != null) return Result.failure(IllegalArgumentException("Email already registered."))

        val userId = "usr_${UUID.randomUUID().toString().take(8)}"
        val riderId = "rider_${UUID.randomUUID().toString().take(8)}"
        val user = UserEntity(userId, fullName.trim(), email.trim(), SeedData.sha256(password), phone.trim(), city, UserRole.RIDER.key, true, "en", System.currentTimeMillis())
        db.userDao().upsert(user)

        val center = GbRegions.cityCenters[city] ?: GbRegions.cityCenters.getValue("Skardu")
        // Security Rule: Rider ALWAYS starts as PENDING until Admin approves.
        val rider = RiderEntity(
            id = riderId, userId = userId, fullName = fullName.trim(), phone = phone.trim(), email = email.trim(),
            cnicNumber = cnic.trim(), vehicleType = vehicleType, vehicleRegistration = vehicleReg.trim(),
            address = address.trim(), city = city, isOnline = false,
            approvalStatusKey = ApprovalStatus.PENDING.key,
            totalDeliveries = 0, rating = 5.0,
            currentLat = center.latitude, currentLng = center.longitude,
            documentRef = documentRef.ifBlank { "CNIC-UPLOADED" }
        )
        db.riderDao().upsert(rider)
        notifyAdmins("New Rider Application", "$fullName ($city - $vehicleType) applied as delivery rider.", "approval", riderId)
        context.skarduPrefs.edit { it[KEY_USER_ID] = userId }
        return Result.success(user.toDomain())
    }

    suspend fun resetPassword(email: String): Result<String> {
        val user = db.userDao().getByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("No account registered with ${email.trim()}."))
        return Result.success("Password reset instructions prepared for ${user.email}.")
    }

    suspend fun logout() {
        context.skarduPrefs.edit {
            it.remove(KEY_USER_ID)
            it.remove(KEY_ACTIVE_RESTAURANT_ID)
        }
    }

    suspend fun updateProfile(userId: String, fullName: String, phone: String, city: String) {
        val existing = db.userDao().getById(userId) ?: return
        db.userDao().upsert(existing.copy(fullName = fullName.trim(), phone = phone.trim(), city = city))
    }

    // =========================================================================
    // CUSTOMER: ADDRESSES, FAVORITES, ORDERS, REVIEWS
    // =========================================================================

    suspend fun saveAddress(userId: String, label: String, street: String, city: String, landmark: String, lat: Double, lng: Double) {
        val id = "addr_${UUID.randomUUID().toString().take(8)}"
        db.addressDao().upsert(SavedAddressEntity(id, userId, label, street, city, landmark, lat, lng, false))
    }

    suspend fun deleteAddress(addressId: String) {
        db.addressDao().deleteById(addressId)
    }

    suspend fun toggleFavorite(userId: String, restaurantId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            db.favoriteDao().delete(userId, restaurantId)
        } else {
            db.favoriteDao().insert(FavoriteEntity("fav_${userId}_$restaurantId", userId, restaurantId))
        }
    }

    suspend fun validateCoupon(code: String, subtotalPkr: Int): Result<Pair<Coupon, Int>> {
        val coupon = db.couponDao().getActiveByCode(code.trim())
            ?: return Result.failure(IllegalArgumentException("Coupon code not found or inactive."))
        if (coupon.expiresAt < System.currentTimeMillis()) {
            return Result.failure(IllegalArgumentException("This coupon has expired."))
        }
        if (subtotalPkr < coupon.minOrderPkr) {
            return Result.failure(IllegalArgumentException("Minimum order ${Formatters.formatPkr(coupon.minOrderPkr)} required."))
        }
        val discount = if (coupon.isPercentage) {
            ((subtotalPkr * coupon.discountValue) / 100).coerceAtMost(coupon.maxDiscountPkr)
        } else {
            coupon.discountValue.coerceAtMost(subtotalPkr)
        }
        return Result.success(coupon.toDomain() to discount)
    }

    /**
     * Server/Repository-validated order placement: recalculates line totals, subtotal,
     * delivery fee, tax, and coupon discount from authoritative DB records.
     */
    suspend fun placeOrder(
        customer: UserProfile,
        restaurantId: String,
        cartItems: List<CartEntry>,
        deliveryAddress: String,
        deliveryCity: String,
        deliveryLat: Double,
        deliveryLng: Double,
        customerPhone: String,
        deliveryInstructions: String,
        paymentMethod: String,
        couponCode: String?
    ): Result<Order> {
        if (cartItems.isEmpty()) return Result.failure(IllegalArgumentException("Your cart is empty."))
        val restaurant = db.restaurantDao().getById(restaurantId)
            ?: return Result.failure(IllegalArgumentException("Restaurant not found."))
        if (restaurant.approvalStatusKey != ApprovalStatus.APPROVED.key || !restaurant.isOpen || !restaurant.isDeliveryAvailable) {
            return Result.failure(IllegalStateException("${restaurant.name} is currently closed or unavailable for delivery."))
        }

        // Recalculate authoritative item prices from DB
        val validatedLines = mutableListOf<OrderItemLine>()
        var calculatedSubtotal = 0
        for (entry in cartItems) {
            val dbItem = db.foodItemDao().getById(entry.foodItem.id)?.toDomain()
                ?: return Result.failure(IllegalArgumentException("${entry.foodItem.name} is no longer available."))
            if (!dbItem.isAvailable || dbItem.isOutOfStock) {
                return Result.failure(IllegalStateException("${dbItem.name} is out of stock."))
            }
            val variant = entry.selectedVariant?.let { v -> dbItem.variants.firstOrNull { it.id == v.id } }
            val addons = entry.selectedAddons.mapNotNull { a -> dbItem.addons.firstOrNull { it.id == a.id } }
            val unitPrice = dbItem.effectivePricePkr + (variant?.priceDeltaPkr ?: 0) + addons.sumOf { it.pricePkr }
            val lineTotal = unitPrice * entry.quantity.coerceAtLeast(1)
            calculatedSubtotal += lineTotal
            validatedLines += OrderItemLine(
                id = UUID.randomUUID().toString().take(8),
                foodItemId = dbItem.id,
                itemName = dbItem.name,
                variantName = variant?.name,
                addonNames = addons.map { it.name },
                unitPricePkr = unitPrice,
                quantity = entry.quantity.coerceAtLeast(1),
                lineTotalPkr = lineTotal,
                specialNote = entry.specialNote
            )
        }

        if (calculatedSubtotal < restaurant.minimumOrderPkr) {
            return Result.failure(IllegalArgumentException("Minimum order for ${restaurant.name} is ${Formatters.formatPkr(restaurant.minimumOrderPkr)}."))
        }

        val settings = db.platformDao().observeSettings().firstOrNull()?.toDomain() ?: PlatformSettings()
        val deliveryFee = restaurant.deliveryFeePkr
        val tax = ((calculatedSubtotal * settings.taxPercent) / 100.0).toInt()
        var discount = 0
        var appliedCode: String? = null
        if (!couponCode.isNullOrBlank()) {
            val couponRes = validateCoupon(couponCode, calculatedSubtotal)
            if (couponRes.isSuccess) {
                val (c, d) = couponRes.getOrThrow()
                discount = d
                appliedCode = c.code
            }
        }
        val finalTotal = (calculatedSubtotal + deliveryFee + tax - discount).coerceAtLeast(0)
        val orderId = "ord_${UUID.randomUUID().toString().take(8)}"
        val orderNum = "SKD-${(1003..9999).random()}"
        val pin = (1000..9999).random().toString()
        val now = System.currentTimeMillis()

        val entity = OrderEntity(
            id = orderId,
            orderNumber = orderNum,
            customerId = customer.id,
            customerName = customer.fullName,
            customerPhone = customerPhone.ifBlank { customer.phone },
            restaurantId = restaurant.id,
            restaurantName = restaurant.name,
            riderId = null,
            riderName = null,
            statusKey = OrderStatus.PENDING.key,
            itemsSerialized = serializeOrderLines(validatedLines),
            subtotalPkr = calculatedSubtotal,
            deliveryFeePkr = deliveryFee,
            discountPkr = discount,
            taxPkr = tax,
            totalPkr = finalTotal,
            couponCode = appliedCode,
            paymentMethod = paymentMethod,
            paymentStatus = if (paymentMethod.contains("Online")) "Authorized" else "Pending",
            deliveryAddress = deliveryAddress,
            deliveryCity = deliveryCity,
            deliveryLatitude = deliveryLat,
            deliveryLongitude = deliveryLng,
            deliveryInstructions = deliveryInstructions,
            deliveryPin = pin,
            prepTimeMins = restaurant.deliveryTimeMins,
            placedAt = now,
            deliveredAt = null
        )
        db.orderDao().upsert(entity)
        db.orderHistoryDao().insert(OrderStatusEventEntity("evt_${UUID.randomUUID().toString().take(8)}", orderId, OrderStatus.PENDING.key, "Order placed by ${customer.fullName}", now))

        // Notify Customer, Restaurant, and Admin
        notify(customer.id, UserRole.CUSTOMER, "Order Placed ($orderNum)", "Your order from ${restaurant.name} (${Formatters.formatPkr(finalTotal)}) was sent.", "order", orderId)
        notify(restaurant.ownerId, UserRole.RESTAURANT, "New Order $orderNum", "${customer.fullName} ordered ${validatedLines.sumOf { it.quantity }} item(s) • ${Formatters.formatPkr(finalTotal)}", "order", orderId)
        notifyAdmins("New Order $orderNum", "${restaurant.name} received a ${Formatters.formatPkr(finalTotal)} order.", "order", orderId)

        return Result.success(entity.toDomain())
    }

    suspend fun cancelOrderByCustomer(customerId: String, orderId: String): Result<Unit> {
        val order = db.orderDao().getById(orderId) ?: return Result.failure(IllegalArgumentException("Order not found"))
        if (order.customerId != customerId) return Result.failure(SecurityException("Unauthorized"))
        if (order.statusKey != OrderStatus.PENDING.key) {
            return Result.failure(IllegalStateException("Only pending orders can be cancelled before kitchen confirmation."))
        }
        val now = System.currentTimeMillis()
        db.orderDao().upsert(order.copy(statusKey = OrderStatus.CANCELLED.key))
        db.orderHistoryDao().insert(OrderStatusEventEntity("evt_${UUID.randomUUID().toString().take(8)}", orderId, OrderStatus.CANCELLED.key, "Cancelled by customer", now))
        val rest = db.restaurantDao().getById(order.restaurantId)
        if (rest != null) {
            notify(rest.ownerId, UserRole.RESTAURANT, "Order Cancelled", "Customer cancelled order ${order.orderNumber}.", "order", orderId)
        }
        return Result.success(Unit)
    }

    suspend fun submitReview(customer: UserProfile, orderId: String, restaurantId: String, rating: Int, comment: String) {
        val revId = "rev_${UUID.randomUUID().toString().take(8)}"
        db.reviewDao().insert(ReviewEntity(revId, orderId, customer.id, customer.fullName, restaurantId, rating.coerceIn(1, 5), comment.trim(), System.currentTimeMillis()))
        val rest = db.restaurantDao().getById(restaurantId)
        if (rest != null) {
            val newTotal = rest.totalReviews + 1
            val newRating = ((rest.rating * rest.totalReviews) + rating) / newTotal
            db.restaurantDao().upsert(rest.copy(rating = (Math.round(newRating * 10.0) / 10.0), totalReviews = newTotal))
            notify(rest.ownerId, UserRole.RESTAURANT, "New ${rating}★ Review", "${customer.fullName}: ${comment.take(60)}", "review", restaurantId)
        }
    }

    // =========================================================================
    // RESTAURANT OPERATIONS
    // =========================================================================

    suspend fun updateOrderStatusByRestaurant(actorUserId: String, orderId: String, nextStatus: OrderStatus, prepMins: Int? = null): Result<Unit> {
        val order = db.orderDao().getById(orderId) ?: return Result.failure(IllegalArgumentException("Order not found"))
        val rest = db.restaurantDao().getById(order.restaurantId) ?: return Result.failure(IllegalArgumentException("Restaurant not found"))
        val isMember = db.restaurantMemberDao().observeAll().first().any { it.restaurantId == rest.id && it.userId == actorUserId && it.isActive }
        if (rest.ownerId != actorUserId && !isMember) return Result.failure(SecurityException("Not authorized for this restaurant"))

        val allowed = setOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP, OrderStatus.REJECTED)
        if (nextStatus !in allowed) return Result.failure(SecurityException("Restaurant cannot set status to ${nextStatus.label}"))

        val now = System.currentTimeMillis()
        db.orderDao().upsert(order.copy(statusKey = nextStatus.key, prepTimeMins = prepMins ?: order.prepTimeMins))
        db.orderHistoryDao().insert(OrderStatusEventEntity("evt_${UUID.randomUUID().toString().take(8)}", orderId, nextStatus.key, "Updated by ${rest.name}", now))

        notify(order.customerId, UserRole.CUSTOMER, "Order ${order.orderNumber}: ${nextStatus.label}", "${rest.name} updated your order to ${nextStatus.label}.", "order", orderId)
        if (nextStatus == OrderStatus.READY_FOR_PICKUP) {
            // Broadcast delivery request to approved online riders
            db.riderDao().observeAll().first()
                .filter { it.approvalStatusKey == ApprovalStatus.APPROVED.key }
                .forEach { rider ->
                    notify(rider.userId, UserRole.RIDER, "New Delivery Request", "${order.orderNumber} ready at ${rest.name} (${rest.city}). Earn ${Formatters.formatPkr(order.deliveryFeePkr)}.", "delivery", orderId)
                }
        }
        return Result.success(Unit)
    }

    suspend fun saveFoodItem(item: FoodItem) {
        val variantsStr = item.variants.joinToString(";") { "${it.id}|${it.name}|${it.priceDeltaPkr}" }
        val addonsStr = item.addons.joinToString(";") { "${it.id}|${it.name}|${it.pricePkr}" }
        db.foodItemDao().upsert(
            FoodItemEntity(
                id = item.id.ifBlank { "food_${UUID.randomUUID().toString().take(8)}" },
                restaurantId = item.restaurantId,
                categoryName = item.categoryName,
                name = item.name,
                description = item.description,
                pricePkr = item.pricePkr,
                discountPricePkr = item.discountPricePkr,
                isAvailable = item.isAvailable,
                isOutOfStock = item.isOutOfStock,
                isBestSeller = item.isBestSeller,
                isRecommended = item.isRecommended,
                prepTimeMins = item.prepTimeMins,
                imageResKey = item.imageResKey,
                variantsSerialized = variantsStr,
                addonsSerialized = addonsStr
            )
        )
    }

    suspend fun deleteFoodItem(foodId: String) {
        db.foodItemDao().deleteById(foodId)
    }

    suspend fun updateRestaurantSettings(
        restaurantId: String,
        name: String,
        description: String,
        openingHours: String,
        minOrder: Int,
        prepMins: Int,
        isOpen: Boolean,
        isDeliveryAvailable: Boolean
    ) {
        val existing = db.restaurantDao().getById(restaurantId) ?: return
        db.restaurantDao().upsert(
            existing.copy(
                name = name,
                description = description,
                openingHours = openingHours,
                minimumOrderPkr = minOrder,
                deliveryTimeMins = prepMins,
                isOpen = isOpen,
                isDeliveryAvailable = isDeliveryAvailable
            )
        )
    }

    suspend fun addRestaurantStaff(restaurantId: String, name: String, email: String, role: String, canMenu: Boolean, canOrders: Boolean, canReports: Boolean) {
        db.restaurantMemberDao().upsert(
            RestaurantMemberEntity(
                id = "rm_${UUID.randomUUID().toString().take(8)}",
                restaurantId = restaurantId,
                userId = "usr_staff_${UUID.randomUUID().toString().take(6)}",
                staffName = name.trim(),
                staffEmail = email.trim(),
                staffRole = role,
                canManageMenu = canMenu,
                canManageOrders = canOrders,
                canViewReports = canReports,
                isActive = true
            )
        )
    }

    suspend fun removeRestaurantStaff(memberId: String) {
        db.restaurantMemberDao().deleteById(memberId)
    }

    // =========================================================================
    // RIDER OPERATIONS
    // =========================================================================

    suspend fun setRiderOnline(riderId: String, isOnline: Boolean, lat: Double? = null, lng: Double? = null): Result<Unit> {
        val rider = db.riderDao().getById(riderId) ?: return Result.failure(IllegalArgumentException("Rider not found"))
        if (rider.approvalStatusKey != ApprovalStatus.APPROVED.key) {
            return Result.failure(IllegalStateException("Admin approval is required before going online."))
        }
        db.riderDao().upsert(
            rider.copy(
                isOnline = isOnline,
                currentLat = if (isOnline && lat != null) lat else rider.currentLat,
                currentLng = if (isOnline && lng != null) lng else rider.currentLng
            )
        )
        return Result.success(Unit)
    }

    suspend fun acceptDeliveryRequest(riderId: String, orderId: String): Result<Unit> {
        val rider = db.riderDao().getById(riderId) ?: return Result.failure(IllegalArgumentException("Rider not found"))
        if (rider.approvalStatusKey != ApprovalStatus.APPROVED.key || !rider.isOnline) {
            return Result.failure(IllegalStateException("Go online with an approved rider account to accept deliveries."))
        }
        val order = db.orderDao().getById(orderId) ?: return Result.failure(IllegalArgumentException("Order not found"))
        if (order.riderId != null || order.statusKey != OrderStatus.READY_FOR_PICKUP.key) {
            return Result.failure(IllegalStateException("This order is already assigned or not ready for pickup."))
        }
        val now = System.currentTimeMillis()
        db.orderDao().upsert(order.copy(riderId = rider.id, riderName = rider.fullName, statusKey = OrderStatus.RIDER_ASSIGNED.key))
        db.orderHistoryDao().insert(OrderStatusEventEntity("evt_${UUID.randomUUID().toString().take(8)}", orderId, OrderStatus.RIDER_ASSIGNED.key, "Accepted by rider ${rider.fullName}", now))
        notify(order.customerId, UserRole.CUSTOMER, "Rider Assigned", "${rider.fullName} is heading to ${order.restaurantName} for ${order.orderNumber}.", "order", orderId)
        val rest = db.restaurantDao().getById(order.restaurantId)
        if (rest != null) notify(rest.ownerId, UserRole.RESTAURANT, "Rider Assigned", "${rider.fullName} accepted ${order.orderNumber}.", "order", orderId)
        return Result.success(Unit)
    }

    suspend fun advanceDeliveryWorkflow(riderId: String, orderId: String, nextStatus: OrderStatus, enteredPin: String? = null): Result<Unit> {
        val order = db.orderDao().getById(orderId) ?: return Result.failure(IllegalArgumentException("Order not found"))
        if (order.riderId != riderId) return Result.failure(SecurityException("You are not assigned to this order."))
        val rider = db.riderDao().getById(riderId) ?: return Result.failure(IllegalArgumentException("Rider not found"))

        if (nextStatus == OrderStatus.DELIVERED) {
            if (enteredPin.isNullOrBlank() || enteredPin.trim() != order.deliveryPin) {
                return Result.failure(IllegalArgumentException("Enter the customer's 4-digit delivery confirmation PIN (${order.deliveryPin}) to complete delivery."))
            }
        }
        val now = System.currentTimeMillis()
        val updated = order.copy(
            statusKey = nextStatus.key,
            paymentStatus = if (nextStatus == OrderStatus.DELIVERED) "Paid" else order.paymentStatus,
            deliveredAt = if (nextStatus == OrderStatus.DELIVERED) now else order.deliveredAt
        )
        db.orderDao().upsert(updated)
        db.orderHistoryDao().insert(OrderStatusEventEntity("evt_${UUID.randomUUID().toString().take(8)}", orderId, nextStatus.key, "Rider ${rider.fullName}: ${nextStatus.label}", now))

        if (nextStatus == OrderStatus.DELIVERED) {
            db.riderDao().upsert(rider.copy(totalDeliveries = rider.totalDeliveries + 1))
            db.financeDao().upsertRiderEarning(
                RiderEarningEntity(
                    id = "re_${UUID.randomUUID().toString().take(8)}",
                    riderId = rider.id,
                    orderId = order.id,
                    orderNumber = order.orderNumber,
                    deliveryFeePkr = order.deliveryFeePkr,
                    cashCollectedPkr = if (order.paymentMethod.contains("Cash")) order.totalPkr else 0,
                    payoutStatus = "pending",
                    createdAt = now
                )
            )
        }
        notify(order.customerId, UserRole.CUSTOMER, "Order ${order.orderNumber}: ${nextStatus.label}", "Your order status is now ${nextStatus.label}.", "order", orderId)
        return Result.success(Unit)
    }

    // =========================================================================
    // ADMIN MANAGEMENT & AUDIT LOGGING
    // =========================================================================

    suspend fun adminSetRestaurantStatus(adminName: String, restaurantId: String, status: ApprovalStatus) {
        val rest = db.restaurantDao().getById(restaurantId) ?: return
        db.restaurantDao().upsert(rest.copy(approvalStatusKey = status.key, isOpen = status == ApprovalStatus.APPROVED))
        logAdminAction(adminName, "Set Restaurant ${status.label}", rest.name)
        notify(rest.ownerId, UserRole.RESTAURANT, "Restaurant ${status.label}", "${rest.name} status was updated to ${status.label} by Admin.", "approval", restaurantId)
    }

    suspend fun adminUpdateRestaurantCommission(adminName: String, restaurantId: String, commissionPercent: Double) {
        val rest = db.restaurantDao().getById(restaurantId) ?: return
        db.restaurantDao().upsert(rest.copy(commissionPercent = commissionPercent))
        logAdminAction(adminName, "Updated Commission to $commissionPercent%", rest.name)
    }

    suspend fun adminSetRiderStatus(adminName: String, riderId: String, status: ApprovalStatus) {
        val rider = db.riderDao().getById(riderId) ?: return
        db.riderDao().upsert(rider.copy(approvalStatusKey = status.key, isOnline = if (status != ApprovalStatus.APPROVED) false else rider.isOnline))
        logAdminAction(adminName, "Set Rider ${status.label}", rider.fullName)
        notify(rider.userId, UserRole.RIDER, "Rider Application ${status.label}", "Your rider status is now ${status.label}.", "approval", riderId)
    }

    suspend fun adminToggleUserActive(adminName: String, userId: String, active: Boolean) {
        val user = db.userDao().getById(userId) ?: return
        db.userDao().upsert(user.copy(isActive = active))
        logAdminAction(adminName, if (active) "Activated Account" else "Deactivated Account", user.email)
    }

    suspend fun adminForceOrderStatus(adminName: String, orderId: String, status: OrderStatus, reason: String) {
        val order = db.orderDao().getById(orderId) ?: return
        db.orderDao().upsert(order.copy(statusKey = status.key))
        db.orderHistoryDao().insert(OrderStatusEventEntity("evt_${UUID.randomUUID().toString().take(8)}", orderId, status.key, "Admin override: $reason", System.currentTimeMillis()))
        logAdminAction(adminName, "Order Dispute -> ${status.label}", "${order.orderNumber}: $reason")
    }

    suspend fun adminCreatePayout(adminName: String, restaurantId: String, restaurantName: String, amountPkr: Int) {
        val id = "pay_${UUID.randomUUID().toString().take(8)}"
        db.financeDao().upsertPayout(RestaurantPayoutEntity(id, restaurantId, restaurantName, amountPkr, "paid", "TXN-${(10000..99999).random()}", System.currentTimeMillis()))
        logAdminAction(adminName, "Processed Restaurant Payout", "$restaurantName (${Formatters.formatPkr(amountPkr)})")
    }

    suspend fun adminSaveCoupon(adminName: String, code: String, title: String, isPercent: Boolean, value: Int, minOrder: Int, maxDisc: Int) {
        val id = "cpn_${UUID.randomUUID().toString().take(8)}"
        db.couponDao().upsert(CouponEntity(id, code.uppercase().trim(), title.trim(), isPercent, value, minOrder, maxDisc, System.currentTimeMillis() + 86400_000L * 30, true))
        logAdminAction(adminName, "Created Coupon ${code.uppercase()}", title)
    }

    suspend fun adminDeleteCoupon(adminName: String, couponId: String) {
        db.couponDao().deleteById(couponId)
        logAdminAction(adminName, "Deleted Coupon", couponId)
    }

    suspend fun adminSaveBanner(adminName: String, title: String, subtitle: String, promoCode: String, city: String) {
        val id = "ban_${UUID.randomUUID().toString().take(8)}"
        db.platformDao().upsertBanner(PromoBannerEntity(id, title, subtitle, promoCode.uppercase(), city, true))
        logAdminAction(adminName, "Added Banner", title)
    }

    suspend fun adminDeleteBanner(adminName: String, bannerId: String) {
        db.platformDao().deleteBanner(bannerId)
        logAdminAction(adminName, "Removed Banner", bannerId)
    }

    suspend fun adminSavePlatformSettings(adminName: String, settings: PlatformSettings) {
        db.platformDao().upsertSettings(
            PlatformSettingsEntity(
                id = "singleton",
                platformName = settings.platformName,
                supportPhone = settings.supportPhone,
                supportEmail = settings.supportEmail,
                defaultCommissionPercent = settings.defaultCommissionPercent,
                baseDeliveryFeePkr = settings.baseDeliveryFeePkr,
                taxPercent = settings.taxPercent,
                serviceAreasCsv = settings.serviceAreas.joinToString(","),
                announcementBanner = settings.announcementBanner
            )
        )
        logAdminAction(adminName, "Updated Platform Settings", settings.serviceAreas.joinToString(", "))
    }

    suspend fun createSupportTicket(user: UserProfile, subject: String, message: String) {
        db.supportDao().upsert(
            SupportTicketEntity(
                id = "sup_${UUID.randomUUID().toString().take(8)}",
                userId = user.id,
                userName = user.fullName,
                roleKey = user.role.key,
                subject = subject.trim(),
                message = message.trim(),
                status = "open",
                adminReply = "",
                createdAt = System.currentTimeMillis()
            )
        )
        notifyAdmins("New Support Ticket", "${user.fullName} (${user.role.label}): $subject", "support", null)
    }

    suspend fun adminReplySupportTicket(adminName: String, ticketId: String, reply: String, status: String) {
        val ticket = db.supportDao().observeAll().first().firstOrNull { it.id == ticketId } ?: return
        db.supportDao().upsert(ticket.copy(adminReply = reply, status = status))
        logAdminAction(adminName, "Updated Support Ticket", "${ticket.subject} ($status)")
    }

    suspend fun markNotificationRead(id: String) {
        db.notificationDao().markRead(id)
    }

    suspend fun markAllNotificationsRead(userId: String, role: UserRole) {
        db.notificationDao().markAllRead(userId, role.key)
    }

    suspend fun buildOrdersCsvReport(): String {
        val orders = ordersFlow.first()
        val header = "OrderNumber,DatePKT,City,Restaurant,Customer,Rider,Status,SubtotalPKR,DeliveryFeePKR,DiscountPKR,TotalPKR,PaymentMethod"
        val rows = orders.map {
            listOf(
                it.orderNumber,
                Formatters.formatKarachiTime(it.placedAt).replace(",", ""),
                it.deliveryCity,
                it.restaurantName.replace(",", " "),
                it.customerName.replace(",", " "),
                (it.riderName ?: "Unassigned").replace(",", " "),
                it.status.label,
                it.subtotalPkr,
                it.deliveryFeePkr,
                it.discountPkr,
                it.totalPkr,
                it.paymentMethod
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    private suspend fun notify(userId: String, role: UserRole, title: String, body: String, type: String, refId: String?) {
        db.notificationDao().insert(
            NotificationEntity("notif_${UUID.randomUUID().toString().take(8)}", userId, role.key, title, body, type, refId, false, System.currentTimeMillis())
        )
    }

    private suspend fun notifyAdmins(title: String, body: String, type: String, refId: String?) {
        notify("usr_admin_1", UserRole.ADMIN, title, body, type, refId)
    }

    private suspend fun logAdminAction(adminName: String, action: String, targetInfo: String) {
        db.platformDao().insertAdminLog(
            AdminActivityLogEntity("log_${UUID.randomUUID().toString().take(8)}", adminName, action, targetInfo, System.currentTimeMillis())
        )
    }
}

// =========================================================================
// MAPPERS
// =========================================================================

private fun UserEntity.toDomain() = UserProfile(id, fullName, email, phone, city, UserRole.fromKey(roleKey), isActive, preferredLanguage, createdAt)
private fun SavedAddressEntity.toDomain() = SavedAddress(id, userId, label, streetAddress, city, landmark, latitude, longitude, isDefault)
private fun RestaurantEntity.toDomain() = Restaurant(
    id, ownerId, name, category, description, phone, email, address, city, latitude, longitude,
    openingHours, deliveryTimeMins, deliveryFeePkr, minimumOrderPkr, commissionPercent,
    rating, totalReviews, isOpen, isDeliveryAvailable, isFeatured, ApprovalStatus.fromKey(approvalStatusKey),
    bankName, bankIban, documentRef, imageResKey
)
private fun RestaurantMemberEntity.toDomain() = RestaurantMember(id, restaurantId, userId, staffName, staffEmail, staffRole, canManageMenu, canManageOrders, canViewReports, isActive)

private fun FoodItemEntity.toDomain(): FoodItem {
    val parsedVariants = variantsSerialized.split(";").filter { it.isNotBlank() }.mapNotNull { part ->
        val seg = part.split("|")
        if (seg.size >= 3) FoodVariant(seg[0], seg[1], seg[2].toIntOrNull() ?: 0) else null
    }
    val parsedAddons = addonsSerialized.split(";").filter { it.isNotBlank() }.mapNotNull { part ->
        val seg = part.split("|")
        if (seg.size >= 3) FoodAddon(seg[0], seg[1], seg[2].toIntOrNull() ?: 0) else null
    }
    return FoodItem(id, restaurantId, categoryName, name, description, pricePkr, discountPricePkr, isAvailable, isOutOfStock, isBestSeller, isRecommended, prepTimeMins, imageResKey, parsedVariants, parsedAddons)
}

private fun serializeOrderLines(lines: List<OrderItemLine>): String =
    lines.joinToString("\n") { l ->
        listOf(
            l.foodItemId,
            l.itemName.replace("|", " "),
            (l.variantName ?: "").replace("|", " "),
            l.addonNames.joinToString(",").replace("|", " "),
            l.unitPricePkr.toString(),
            l.quantity.toString(),
            l.lineTotalPkr.toString(),
            l.specialNote.replace("|", " ").replace("\n", " ")
        ).joinToString("|")
    }

private fun OrderEntity.toDomain(): Order {
    val lines = itemsSerialized.split("\n").filter { it.isNotBlank() }.mapIndexedNotNull { idx, row ->
        val seg = row.split("|")
        if (seg.size >= 7) {
            OrderItemLine(
                id = "${id}_$idx",
                foodItemId = seg[0],
                itemName = seg[1],
                variantName = seg[2].ifBlank { null },
                addonNames = seg[3].split(",").filter { it.isNotBlank() },
                unitPricePkr = seg[4].toIntOrNull() ?: 0,
                quantity = seg[5].toIntOrNull() ?: 1,
                lineTotalPkr = seg[6].toIntOrNull() ?: 0,
                specialNote = seg.getOrElse(7) { "" }
            )
        } else null
    }
    return Order(
        id, orderNumber, customerId, customerName, customerPhone, restaurantId, restaurantName,
        riderId, riderName, OrderStatus.fromKey(statusKey), lines, subtotalPkr, deliveryFeePkr,
        discountPkr, taxPkr, totalPkr, couponCode, paymentMethod, paymentStatus,
        deliveryAddress, deliveryCity, deliveryLatitude, deliveryLongitude, deliveryInstructions,
        deliveryPin, prepTimeMins, placedAt, deliveredAt
    )
}

private fun OrderStatusEventEntity.toDomain() = OrderStatusEvent(id, orderId, OrderStatus.fromKey(statusKey), note, timestamp)
private fun RiderEntity.toDomain() = RiderProfile(id, userId, fullName, phone, email, cnicNumber, vehicleType, vehicleRegistration, address, city, isOnline, ApprovalStatus.fromKey(approvalStatusKey), totalDeliveries, rating, currentLat, currentLng, documentRef)
private fun CouponEntity.toDomain() = Coupon(id, code, title, isPercentage, discountValue, minOrderPkr, maxDiscountPkr, expiresAt, isActive)
private fun ReviewEntity.toDomain() = Review(id, orderId, customerId, customerName, restaurantId, rating, comment, createdAt)
private fun NotificationEntity.toDomain() = AppNotification(id, userId, UserRole.fromKey(targetRoleKey), title, body, type, referenceId, isRead, createdAt)
private fun RestaurantPayoutEntity.toDomain() = RestaurantPayout(id, restaurantId, restaurantName, amountPkr, status, referenceNo, createdAt)
private fun RiderEarningEntity.toDomain() = RiderEarning(id, riderId, orderId, orderNumber, deliveryFeePkr, cashCollectedPkr, payoutStatus, createdAt)
private fun SupportTicketEntity.toDomain() = SupportTicket(id, userId, userName, UserRole.fromKey(roleKey), subject, message, status, adminReply, createdAt)
private fun PromoBannerEntity.toDomain() = PromoBanner(id, title, subtitle, promoCode, city, isActive)
private fun PlatformSettingsEntity.toDomain() = PlatformSettings(platformName, supportPhone, supportEmail, defaultCommissionPercent, baseDeliveryFeePkr, taxPercent, serviceAreasCsv.split(",").filter { it.isNotBlank() }, announcementBanner)
private fun AdminActivityLogEntity.toDomain() = AdminActivityLog(id, adminName, action, targetInfo, createdAt)
