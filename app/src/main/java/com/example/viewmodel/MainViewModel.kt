package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.GeoPoint
import com.example.core.LocalizedStrings
import com.example.core.LocationHelper
import com.example.data.model.*
import com.example.data.repository.SkarduFoodRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class AppUiState(
    val isLoading: Boolean = true,
    val currentUser: UserProfile? = null,
    val language: AppLanguage = AppLanguage.EN,
    val strings: LocalizedStrings = AppStrings.forLanguage(AppLanguage.EN),
    val selectedCity: String = "Skardu",
    val deviceGps: GeoPoint? = null,
    val users: List<UserProfile> = emptyList(),
    val restaurants: List<Restaurant> = emptyList(),
    val activeRestaurantId: String? = null,
    val members: List<RestaurantMember> = emptyList(),
    val foodItems: List<FoodItem> = emptyList(),
    val cart: List<CartEntry> = emptyList(),
    val orders: List<Order> = emptyList(),
    val orderHistory: List<OrderStatusEvent> = emptyList(),
    val riders: List<RiderProfile> = emptyList(),
    val coupons: List<Coupon> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val favoriteRestaurantIds: Set<String> = emptySet(),
    val recentlyViewedIds: List<String> = emptyList(),
    val addresses: List<SavedAddress> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val payouts: List<RestaurantPayout> = emptyList(),
    val riderEarnings: List<RiderEarning> = emptyList(),
    val supportTickets: List<SupportTicket> = emptyList(),
    val banners: List<PromoBanner> = emptyList(),
    val settings: PlatformSettings = PlatformSettings(),
    val adminLogs: List<AdminActivityLog> = emptyList(),
    val toastMessage: String? = null
) {
    val cartRestaurantId: String? get() = cart.firstOrNull()?.restaurantId
    val cartSubtotalPkr: Int get() = cart.sumOf { it.lineTotalPkr }
    val cartItemCount: Int get() = cart.sumOf { it.quantity }

    val managedRestaurants: List<Restaurant>
        get() {
            val uid = currentUser?.id ?: return emptyList()
            val memberRestIds = members.filter { it.userId == uid && it.isActive }.map { it.restaurantId }.toSet()
            return restaurants.filter { it.ownerId == uid || it.id in memberRestIds }
        }

    val currentManagedRestaurant: Restaurant?
        get() = managedRestaurants.firstOrNull { it.id == activeRestaurantId } ?: managedRestaurants.firstOrNull()

    val currentRiderProfile: RiderProfile?
        get() = riders.firstOrNull { it.userId == currentUser?.id }

    val unreadNotificationsCount: Int
        get() {
            val user = currentUser ?: return 0
            return notifications.count {
                !it.isRead && (it.userId == user.id || (user.role == UserRole.ADMIN && it.targetRole == UserRole.ADMIN))
            }
        }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SkarduFoodRepository(application.applicationContext)

    private val cartFlow = MutableStateFlow<List<CartEntry>>(emptyList())
    private val recentIdsFlow = MutableStateFlow<List<String>>(emptyList())
    private val gpsFlow = MutableStateFlow<GeoPoint?>(null)
    private val toastFlow = MutableStateFlow<String?>(null)
    private val initializedFlow = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repo.initialize()
            initializedFlow.value = true
        }
    }

    private val coreSessionFlow = combine(
        initializedFlow,
        repo.currentUserIdFlow,
        repo.languageFlow,
        repo.selectedCityFlow,
        repo.activeRestaurantIdFlow
    ) { initDone, userId, lang, city, activeRestId ->
        SessionSlice(initDone, userId, lang, city, activeRestId)
    }

    private val catalogFlow = combine(
        repo.usersFlow,
        repo.restaurantsFlow,
        repo.membersFlow,
        repo.foodItemsFlow,
        repo.bannersFlow
    ) { users, rests, members, items, banners ->
        CatalogSlice(users, rests, members, items, banners)
    }

    private val opsFlow = combine(
        repo.ordersFlow,
        repo.orderHistoryFlow,
        repo.ridersFlow,
        repo.couponsFlow,
        repo.reviewsFlow
    ) { orders, history, riders, coupons, reviews ->
        OpsSlice(orders, history, riders, coupons, reviews)
    }

    private val userDataFlow = combine(
        repo.favoritesFlow,
        repo.notificationsFlow,
        repo.payoutsFlow,
        repo.riderEarningsFlow,
        repo.supportTicketsFlow
    ) { favs, notifs, payouts, riderEarn, tickets ->
        UserDataSlice(favs, notifs, payouts, riderEarn, tickets)
    }

    private val extraFlow = combine(
        repo.settingsFlow,
        repo.adminLogsFlow,
        cartFlow,
        recentIdsFlow,
        toastFlow
    ) { settings, logs, cart, recents, toast ->
        ExtraSlice(settings, logs, cart, recents, toast)
    }

    val uiState: StateFlow<AppUiState> = combine(
        coreSessionFlow,
        catalogFlow,
        opsFlow,
        userDataFlow,
        extraFlow
    ) { session, catalog, ops, userData, extra ->
        val user = catalog.users.firstOrNull { it.id == session.userId }
        val favIds = userData.favorites.filter { it.userId == user?.id }.map { it.restaurantId }.toSet()
        AppUiState(
            isLoading = !session.initDone,
            currentUser = user,
            language = session.language,
            strings = AppStrings.forLanguage(session.language),
            selectedCity = session.city,
            deviceGps = gpsFlow.value,
            users = catalog.users,
            restaurants = catalog.restaurants,
            activeRestaurantId = session.activeRestaurantId,
            members = catalog.members,
            foodItems = catalog.foodItems,
            cart = extra.cart,
            orders = ops.orders,
            orderHistory = ops.history,
            riders = ops.riders,
            coupons = ops.coupons,
            reviews = ops.reviews,
            favoriteRestaurantIds = favIds,
            recentlyViewedIds = extra.recents,
            addresses = emptyList(),
            notifications = userData.notifications,
            payouts = userData.payouts,
            riderEarnings = userData.riderEarnings,
            supportTickets = userData.tickets,
            banners = catalog.banners,
            settings = extra.settings,
            adminLogs = extra.logs,
            toastMessage = extra.toast
        )
    }.combine(
        repo.currentUserIdFlow.flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList()) else repo.addressesForUser(uid)
        }
    ) { state, addrs ->
        state.copy(addresses = addrs)
    }.combine(gpsFlow) { state, gps ->
        state.copy(deviceGps = gps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppUiState())

    fun clearToast() {
        toastFlow.value = null
    }

    fun showToast(msg: String) {
        toastFlow.value = msg
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { repo.setLanguage(lang) }
    }

    fun setSelectedCity(city: String) {
        viewModelScope.launch { repo.setSelectedCity(city) }
    }

    fun switchManagedRestaurant(restaurantId: String) {
        viewModelScope.launch { repo.setActiveRestaurantId(restaurantId) }
    }

    fun fetchDeviceGps() {
        viewModelScope.launch {
            val point = LocationHelper.getCurrentLocation(getApplication())
            if (point != null) {
                gpsFlow.value = point
                showToast("GPS locked: ${"%.4f".format(point.latitude)}, ${"%.4f".format(point.longitude)}")
            } else {
                showToast("GPS unavailable on device; using selected city coordinates.")
            }
        }
    }

    fun configureSupabase(url: String, anonKey: String) {
        viewModelScope.launch {
            repo.configureSupabase(url, anonKey)
            showToast(if (repo.supabase.isConfigured()) "Supabase client configured." else "Invalid Supabase URL or anon key.")
        }
    }

    // AUTH
    fun login(email: String, password: String) {
        viewModelScope.launch {
            repo.login(email, password)
                .onSuccess { showToast("Welcome back, ${it.fullName}!") }
                .onFailure { showToast(it.message ?: "Login failed") }
        }
    }

    fun enterDemoRole(role: UserRole) {
        viewModelScope.launch {
            repo.enterDemoSession(role)
                .onSuccess { showToast("Signed in as ${it.role.label}: ${it.fullName}") }
                .onFailure { showToast(it.message ?: "Demo mode failed") }
        }
    }

    fun registerCustomer(fullName: String, email: String, phone: String, password: String, city: String) {
        viewModelScope.launch {
            repo.registerCustomer(fullName, email, phone, password, city)
                .onSuccess { showToast("Account created! Welcome to Skardu Food.") }
                .onFailure { showToast(it.message ?: "Registration failed") }
        }
    }

    fun registerRestaurant(
        ownerName: String, restName: String, category: String, desc: String,
        email: String, phone: String, address: String, city: String,
        hours: String, bankName: String, iban: String, docRef: String, password: String
    ) {
        viewModelScope.launch {
            repo.registerRestaurantOwner(ownerName, restName, category, desc, email, phone, address, city, hours, bankName, iban, docRef, password)
                .onSuccess { showToast("Restaurant submitted for Admin approval.") }
                .onFailure { showToast(it.message ?: "Registration failed") }
        }
    }

    fun registerRider(
        fullName: String, email: String, phone: String, cnic: String,
        vehicleType: String, vehicleReg: String, address: String, city: String, docRef: String, password: String
    ) {
        viewModelScope.launch {
            repo.registerRider(fullName, email, phone, cnic, vehicleType, vehicleReg, address, city, docRef, password)
                .onSuccess { showToast("Rider application submitted for Admin approval.") }
                .onFailure { showToast(it.message ?: "Registration failed") }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            repo.resetPassword(email)
                .onSuccess { showToast(it) }
                .onFailure { showToast(it.message ?: "Reset failed") }
        }
    }

    fun logout() {
        viewModelScope.launch {
            cartFlow.value = emptyList()
            repo.logout()
            showToast("Signed out")
        }
    }

    fun updateProfile(fullName: String, phone: String, city: String) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.updateProfile(uid, fullName, phone, city)
            showToast("Profile updated")
        }
    }

    // CUSTOMER CART & ORDERS
    fun markRestaurantViewed(restaurantId: String) {
        recentIdsFlow.value = (listOf(restaurantId) + recentIdsFlow.value.filter { it != restaurantId }).take(8)
    }

    fun toggleFavorite(restaurantId: String) {
        val uid = uiState.value.currentUser?.id ?: return
        val isFav = restaurantId in uiState.value.favoriteRestaurantIds
        viewModelScope.launch {
            repo.toggleFavorite(uid, restaurantId, isFav)
            showToast(if (isFav) "Removed from favorites" else "Added to favorites")
        }
    }

    fun addToCart(
        restaurant: Restaurant,
        foodItem: FoodItem,
        variant: FoodVariant?,
        addons: List<FoodAddon>,
        quantity: Int,
        note: String
    ) {
        val currentCart = cartFlow.value
        if (currentCart.isNotEmpty() && currentCart.first().restaurantId != restaurant.id) {
            // Clear previous restaurant cart automatically with feedback
            cartFlow.value = listOf(
                CartEntry(UUID.randomUUID().toString(), restaurant.id, restaurant.name, foodItem, variant, addons, quantity, note)
            )
            showToast("Started fresh cart from ${restaurant.name}")
            return
        }
        val existingIdx = currentCart.indexOfFirst {
            it.foodItem.id == foodItem.id &&
                it.selectedVariant?.id == variant?.id &&
                it.selectedAddons.map { a -> a.id }.toSet() == addons.map { a -> a.id }.toSet()
        }
        cartFlow.value = if (existingIdx >= 0) {
            currentCart.toMutableList().also { list ->
                val cur = list[existingIdx]
                list[existingIdx] = cur.copy(quantity = cur.quantity + quantity, specialNote = note.ifBlank { cur.specialNote })
            }
        } else {
            currentCart + CartEntry(UUID.randomUUID().toString(), restaurant.id, restaurant.name, foodItem, variant, addons, quantity, note)
        }
        showToast("${foodItem.name} added to cart")
    }

    fun updateCartQuantity(entryId: String, delta: Int) {
        cartFlow.value = cartFlow.value.mapNotNull { entry ->
            if (entry.id != entryId) entry
            else {
                val next = entry.quantity + delta
                if (next <= 0) null else entry.copy(quantity = next)
            }
        }
    }

    fun clearCart() {
        cartFlow.value = emptyList()
    }

    fun reorder(order: Order) {
        val rest = uiState.value.restaurants.firstOrNull { it.id == order.restaurantId } ?: return
        val newEntries = order.items.mapNotNull { line ->
            val item = uiState.value.foodItems.firstOrNull { it.id == line.foodItemId } ?: return@mapNotNull null
            CartEntry(
                id = UUID.randomUUID().toString(),
                restaurantId = rest.id,
                restaurantName = rest.name,
                foodItem = item,
                selectedVariant = item.variants.firstOrNull { it.name == line.variantName },
                selectedAddons = item.addons.filter { it.name in line.addonNames },
                quantity = line.quantity,
                specialNote = line.specialNote
            )
        }
        if (newEntries.isNotEmpty()) {
            cartFlow.value = newEntries
            showToast("${newEntries.size} item(s) added back to cart!")
        }
    }

    fun saveAddress(label: String, street: String, city: String, landmark: String, lat: Double, lng: Double) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.saveAddress(uid, label, street, city, landmark, lat, lng)
            showToast("Address saved")
        }
    }

    fun deleteAddress(id: String) {
        viewModelScope.launch { repo.deleteAddress(id) }
    }

    suspend fun previewCoupon(code: String, subtotalPkr: Int): Result<Pair<Coupon, Int>> =
        repo.validateCoupon(code, subtotalPkr)

    fun placeOrder(
        address: String,
        city: String,
        lat: Double,
        lng: Double,
        phone: String,
        instructions: String,
        paymentMethod: String,
        couponCode: String?,
        onSuccess: (Order) -> Unit
    ) {
        val user = uiState.value.currentUser ?: return
        val restId = uiState.value.cartRestaurantId ?: return
        val items = uiState.value.cart
        viewModelScope.launch {
            repo.placeOrder(user, restId, items, address, city, lat, lng, phone, instructions, paymentMethod, couponCode)
                .onSuccess { order ->
                    cartFlow.value = emptyList()
                    showToast("Order ${order.orderNumber} placed!")
                    onSuccess(order)
                }
                .onFailure { showToast(it.message ?: "Could not place order") }
        }
    }

    fun cancelOrder(orderId: String) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.cancelOrderByCustomer(uid, orderId)
                .onSuccess { showToast("Order cancelled") }
                .onFailure { showToast(it.message ?: "Cannot cancel order") }
        }
    }

    fun submitReview(orderId: String, restaurantId: String, rating: Int, comment: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repo.submitReview(user, orderId, restaurantId, rating, comment)
            showToast("Thanks for your $rating★ review!")
        }
    }

    // RESTAURANT ACTIONS
    fun updateOrderByRestaurant(orderId: String, status: OrderStatus, prepMins: Int? = null) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.updateOrderStatusByRestaurant(uid, orderId, status, prepMins)
                .onSuccess { showToast("Order updated: ${status.label}") }
                .onFailure { showToast(it.message ?: "Action denied") }
        }
    }

    fun saveFoodItem(item: FoodItem) {
        viewModelScope.launch {
            repo.saveFoodItem(item)
            showToast("${item.name} saved")
        }
    }

    fun deleteFoodItem(foodId: String) {
        viewModelScope.launch {
            repo.deleteFoodItem(foodId)
            showToast("Dish deleted")
        }
    }

    fun updateRestaurantSettings(
        restaurantId: String, name: String, desc: String, hours: String,
        minOrder: Int, prepMins: Int, isOpen: Boolean, isDelivery: Boolean
    ) {
        viewModelScope.launch {
            repo.updateRestaurantSettings(restaurantId, name, desc, hours, minOrder, prepMins, isOpen, isDelivery)
            showToast("Restaurant settings saved")
        }
    }

    fun addStaff(restaurantId: String, name: String, email: String, role: String, canMenu: Boolean, canOrders: Boolean, canReports: Boolean) {
        viewModelScope.launch {
            repo.addRestaurantStaff(restaurantId, name, email, role, canMenu, canOrders, canReports)
            showToast("Staff member added")
        }
    }

    fun removeStaff(memberId: String) {
        viewModelScope.launch { repo.removeRestaurantStaff(memberId) }
    }

    // RIDER ACTIONS
    fun toggleRiderOnline(isOnline: Boolean) {
        val rider = uiState.value.currentRiderProfile ?: return
        viewModelScope.launch {
            val gps = if (isOnline) LocationHelper.getCurrentLocation(getApplication()) else null
            if (gps != null) gpsFlow.value = gps
            repo.setRiderOnline(rider.id, isOnline, gps?.latitude, gps?.longitude)
                .onSuccess { showToast(if (isOnline) "You are ONLINE" else "You are OFFLINE") }
                .onFailure { showToast(it.message ?: "Cannot change online status") }
        }
    }

    fun acceptDelivery(orderId: String) {
        val rider = uiState.value.currentRiderProfile ?: return
        viewModelScope.launch {
            repo.acceptDeliveryRequest(rider.id, orderId)
                .onSuccess { showToast("Delivery accepted! Navigate to restaurant.") }
                .onFailure { showToast(it.message ?: "Could not accept") }
        }
    }

    fun advanceDelivery(orderId: String, nextStatus: OrderStatus, pin: String? = null) {
        val rider = uiState.value.currentRiderProfile ?: return
        viewModelScope.launch {
            repo.advanceDeliveryWorkflow(rider.id, orderId, nextStatus, pin)
                .onSuccess { showToast("Status updated: ${nextStatus.label}") }
                .onFailure { showToast(it.message ?: "Cannot update delivery") }
        }
    }

    // ADMIN ACTIONS
    fun adminSetRestaurantStatus(restaurantId: String, status: ApprovalStatus) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminSetRestaurantStatus(adminName, restaurantId, status)
            showToast("Restaurant marked ${status.label}")
        }
    }

    fun adminUpdateCommission(restaurantId: String, percent: Double) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminUpdateRestaurantCommission(adminName, restaurantId, percent)
            showToast("Commission updated to $percent%")
        }
    }

    fun adminSetRiderStatus(riderId: String, status: ApprovalStatus) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminSetRiderStatus(adminName, riderId, status)
            showToast("Rider marked ${status.label}")
        }
    }

    fun adminToggleUserActive(userId: String, active: Boolean) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminToggleUserActive(adminName, userId, active)
            showToast(if (active) "User activated" else "User suspended")
        }
    }

    fun adminResolveOrderDispute(orderId: String, status: OrderStatus, reason: String) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminForceOrderStatus(adminName, orderId, status, reason)
            showToast("Order dispute updated")
        }
    }

    fun adminProcessPayout(restaurantId: String, restaurantName: String, amountPkr: Int) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminCreatePayout(adminName, restaurantId, restaurantName, amountPkr)
            showToast("Payout processed for $restaurantName")
        }
    }

    fun adminSaveCoupon(code: String, title: String, isPercent: Boolean, value: Int, minOrder: Int, maxDisc: Int) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminSaveCoupon(adminName, code, title, isPercent, value, minOrder, maxDisc)
            showToast("Coupon ${code.uppercase()} published")
        }
    }

    fun adminDeleteCoupon(couponId: String) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch { repo.adminDeleteCoupon(adminName, couponId) }
    }

    fun adminSaveBanner(title: String, subtitle: String, promoCode: String, city: String) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminSaveBanner(adminName, title, subtitle, promoCode, city)
            showToast("Banner published")
        }
    }

    fun adminDeleteBanner(bannerId: String) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch { repo.adminDeleteBanner(adminName, bannerId) }
    }

    fun adminSavePlatformSettings(settings: PlatformSettings) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminSavePlatformSettings(adminName, settings)
            showToast("Platform settings saved")
        }
    }

    fun exportCsvReport(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val csv = repo.buildOrdersCsvReport()
            val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Skardu Food Orders CSV", csv))
            showToast("CSV report exported & copied to clipboard!")
            onReady(csv)
        }
    }

    // SUPPORT & NOTIFICATIONS
    fun submitSupportTicket(subject: String, message: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repo.createSupportTicket(user, subject, message)
            showToast("Support ticket submitted")
        }
    }

    fun adminReplyTicket(ticketId: String, reply: String, status: String) {
        val adminName = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.adminReplySupportTicket(adminName, ticketId, reply, status)
            showToast("Ticket updated")
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch { repo.markAllNotificationsRead(user.id, user.role) }
    }

    private data class SessionSlice(val initDone: Boolean, val userId: String?, val language: AppLanguage, val city: String, val activeRestaurantId: String?)
    private data class CatalogSlice(val users: List<UserProfile>, val restaurants: List<Restaurant>, val members: List<RestaurantMember>, val foodItems: List<FoodItem>, val banners: List<PromoBanner>)
    private data class OpsSlice(val orders: List<Order>, val history: List<OrderStatusEvent>, val riders: List<RiderProfile>, val coupons: List<Coupon>, val reviews: List<Review>)
    private data class UserDataSlice(val favorites: List<com.example.data.local.FavoriteEntity>, val notifications: List<AppNotification>, val payouts: List<RestaurantPayout>, val riderEarnings: List<RiderEarning>, val tickets: List<SupportTicket>)
    private data class ExtraSlice(val settings: PlatformSettings, val logs: List<AdminActivityLog>, val cart: List<CartEntry>, val recents: List<String>, val toast: String?)
}
