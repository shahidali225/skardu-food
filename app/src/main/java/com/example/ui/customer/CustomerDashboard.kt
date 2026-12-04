package com.example.ui.customer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Formatters
import com.example.core.GeoPoint
import com.example.core.GbRegions
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AppUiState
import com.example.viewmodel.MainViewModel

enum class CustomerTab { HOME, SEARCH, ORDERS, FAVORITES, PROFILE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDashboard(
    state: AppUiState,
    vm: MainViewModel
) {
    var activeTab by remember { mutableStateOf(CustomerTab.HOME) }
    var selectedRestaurantId by remember { mutableStateOf<String?>(null) }
    var showCartCheckout by remember { mutableStateOf(false) }
    var trackingOrderId by remember { mutableStateOf<String?>(null) }
    var showNotifications by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var customizingFood by remember { mutableStateOf<Pair<Restaurant, FoodItem>?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            vm.fetchDeviceGps()
        } else {
            vm.showToast("Location permission denied; using ${state.selectedCity} city center.")
        }
    }

    if (selectedRestaurantId != null) {
        BackHandler { selectedRestaurantId = null }
    } else if (showCartCheckout) {
        BackHandler { showCartCheckout = false }
    } else if (trackingOrderId != null) {
        BackHandler { trackingOrderId = null }
    } else if (activeTab != CustomerTab.HOME) {
        BackHandler { activeTab = CustomerTab.HOME }
    }

    val approvedRestaurants = remember(state.restaurants) {
        state.restaurants.filter { it.approvalStatus == ApprovalStatus.APPROVED }
    }

    val currentUser = state.currentUser
    val userOrders = remember(state.orders, currentUser) {
        state.orders.filter { it.customerId == currentUser?.id }
    }

    Scaffold(
        containerColor = SkarduBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (selectedRestaurantId == null && !showCartCheckout) {
                Surface(color = SkarduWhite, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCityPicker = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(SkarduCrimsonContainer)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = "Delivery City", tint = SkarduCrimson)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(state.strings.deliveryArea, style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${state.selectedCity}, GB", style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = SkarduCrimson)
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                locationLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                                )
                            },
                            modifier = Modifier.testTag("gps_locate_btn")
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = "Use GPS", tint = SkarduNavy)
                        }

                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationsCount > 0) {
                                    Badge { Text("${state.unreadNotificationsCount}") }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = { showNotifications = true },
                                modifier = Modifier.testTag("customer_notifications_btn")
                            ) {
                                Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (selectedRestaurantId == null && !showCartCheckout) {
                Column {
                    if (state.cartItemCount > 0) {
                        Surface(
                            color = SkarduCrimson,
                            contentColor = SkarduWhite,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCartCheckout = true }
                                .testTag("floating_cart_bar")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = SkarduWhite.copy(alpha = 0.22f), shape = CircleShape) {
                                        Text(
                                            "${state.cartItemCount}",
                                            color = SkarduWhite,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text("View Cart & Checkout", style = MaterialTheme.typography.titleMedium, color = SkarduWhite)
                                }
                                Text(Formatters.formatPkr(state.cartSubtotalPkr), style = MaterialTheme.typography.titleMedium, color = SkarduWhite)
                            }
                        }
                    }
                    NavigationBar(containerColor = SkarduWhite) {
                        val tabs = listOf(
                            Triple(CustomerTab.HOME, state.strings.home, Icons.Filled.Home to Icons.Outlined.Home),
                            Triple(CustomerTab.SEARCH, state.strings.search, Icons.Filled.Search to Icons.Outlined.Search),
                            Triple(CustomerTab.ORDERS, state.strings.orders, Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong),
                            Triple(CustomerTab.FAVORITES, state.strings.favorites, Icons.Filled.Favorite to Icons.Outlined.FavoriteBorder),
                            Triple(CustomerTab.PROFILE, state.strings.profile, Icons.Filled.Person to Icons.Outlined.Person)
                        )
                        tabs.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = { Icon(if (selected) icons.first else icons.second, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("customer_nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val activeRest = approvedRestaurants.firstOrNull { it.id == selectedRestaurantId }
            when {
                showCartCheckout -> {
                    CartAndCheckoutScreen(
                        state = state,
                        vm = vm,
                        onBack = { showCartCheckout = false },
                        onOrderPlaced = { order ->
                            showCartCheckout = false
                            activeTab = CustomerTab.ORDERS
                            trackingOrderId = order.id
                        }
                    )
                }
                activeRest != null -> {
                    RestaurantDetailScreen(
                        restaurant = activeRest,
                        foodItems = state.foodItems.filter { it.restaurantId == activeRest.id },
                        reviews = state.reviews.filter { it.restaurantId == activeRest.id },
                        isFavorite = activeRest.id in state.favoriteRestaurantIds,
                        cartCount = state.cartItemCount,
                        cartSubtotal = state.cartSubtotalPkr,
                        onBack = { selectedRestaurantId = null },
                        onToggleFavorite = { vm.toggleFavorite(activeRest.id) },
                        onSelectFood = { customizingFood = activeRest to it },
                        onOpenCart = { selectedRestaurantId = null; showCartCheckout = true }
                    )
                }
                else -> {
                    when (activeTab) {
                        CustomerTab.HOME -> CustomerHomeTab(
                            state = state,
                            approvedRestaurants = approvedRestaurants,
                            onSearchTap = { activeTab = CustomerTab.SEARCH },
                            onOpenRestaurant = {
                                vm.markRestaurantViewed(it.id)
                                selectedRestaurantId = it.id
                            },
                            onToggleFavorite = { vm.toggleFavorite(it.id) },
                            onSelectFood = { item ->
                                val rest = approvedRestaurants.firstOrNull { it.id == item.restaurantId }
                                if (rest != null) customizingFood = rest to item
                            },
                            onApplyPromoBanner = { code ->
                                vm.showToast("Use promo code $code at checkout!")
                            }
                        )
                        CustomerTab.SEARCH -> CustomerSearchTab(
                            state = state,
                            approvedRestaurants = approvedRestaurants,
                            onOpenRestaurant = {
                                vm.markRestaurantViewed(it.id)
                                selectedRestaurantId = it.id
                            },
                            onSelectFood = { item ->
                                val rest = approvedRestaurants.firstOrNull { it.id == item.restaurantId }
                                if (rest != null) customizingFood = rest to item
                            }
                        )
                        CustomerTab.ORDERS -> CustomerOrdersTab(
                            orders = userOrders,
                            onTrackOrder = { trackingOrderId = it.id },
                            onCancelOrder = { vm.cancelOrder(it.id) },
                            onReorder = {
                                vm.reorder(it)
                                showCartCheckout = true
                            },
                            onSubmitReview = { order, rating, comment ->
                                vm.submitReview(order.id, order.restaurantId, rating, comment)
                            }
                        )
                        CustomerTab.FAVORITES -> CustomerFavoritesTab(
                            favoriteRestaurants = approvedRestaurants.filter { it.id in state.favoriteRestaurantIds },
                            onOpenRestaurant = { selectedRestaurantId = it.id },
                            onRemoveFavorite = { vm.toggleFavorite(it.id) }
                        )
                        CustomerTab.PROFILE -> CustomerProfileTab(
                            state = state,
                            vm = vm,
                            onOpenLanguage = { showLanguageDialog = true },
                            onOpenSupport = { showSupportDialog = true }
                        )
                    }
                }
            }
        }
    }

    customizingFood?.let { (rest, item) ->
        FoodCustomizationDialog(
            foodItem = item,
            onDismiss = { customizingFood = null },
            onAddToCart = { variant, addons, qty, note ->
                vm.addToCart(rest, item, variant, addons, qty, note)
                customizingFood = null
            }
        )
    }

    trackingOrderId?.let { ordId ->
        val order = state.orders.firstOrNull { it.id == ordId }
        if (order != null) {
            OrderLiveTrackingDialog(
                order = order,
                restaurant = state.restaurants.firstOrNull { it.id == order.restaurantId },
                rider = state.riders.firstOrNull { it.id == order.riderId },
                history = state.orderHistory.filter { it.orderId == order.id },
                onDismiss = { trackingOrderId = null }
            )
        }
    }

    if (showNotifications) {
        val myNotifs = state.notifications.filter { it.userId == currentUser?.id }
        NotificationsDialog(
            notifications = myNotifs,
            onMarkRead = { vm.markNotificationRead(it) },
            onMarkAllRead = { vm.markAllNotificationsRead() },
            onDismiss = { showNotifications = false }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            current = state.language,
            onSelect = { vm.setLanguage(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showSupportDialog) {
        SupportTicketDialog(
            onSubmit = { sub, msg -> vm.submitSupportTicket(sub, msg) },
            onDismiss = { showSupportDialog = false }
        )
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text("Choose Gilgit-Baltistan Area") },
            text = {
                Column {
                    state.settings.serviceAreas.forEach { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.setSelectedCity(city); showCityPicker = false }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = state.selectedCity == city, onClick = { vm.setSelectedCity(city); showCityPicker = false })
                            Spacer(Modifier.width(8.dp))
                            Text(city, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCityPicker = false }) { Text("Done") } }
        )
    }
}

@Composable
private fun CustomerHomeTab(
    state: AppUiState,
    approvedRestaurants: List<Restaurant>,
    onSearchTap: () -> Unit,
    onOpenRestaurant: (Restaurant) -> Unit,
    onToggleFavorite: (Restaurant) -> Unit,
    onSelectFood: (FoodItem) -> Unit,
    onApplyPromoBanner: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val cityRestaurants = remember(approvedRestaurants, state.selectedCity) {
        val local = approvedRestaurants.filter { it.city.equals(state.selectedCity, ignoreCase = true) }
        if (local.isNotEmpty()) local else approvedRestaurants
    }
    val userPoint = state.deviceGps ?: (GbRegions.cityCenters[state.selectedCity] ?: GbRegions.cityCenters.getValue("Skardu"))

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Announcement strip
        if (state.settings.announcementBanner.isNotBlank()) {
            item {
                Surface(
                    color = SkarduGoldContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = SkarduAmber)
                        Spacer(Modifier.width(10.dp))
                        Text(state.settings.announcementBanner, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Search Bar
        item {
            Surface(
                color = SkarduWhite,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSearchTap)
                    .testTag("home_search_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search", tint = SkarduCrimson)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = state.strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SkarduTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Promotional Banners
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.banners.filter { it.isActive }) { banner ->
                    Box(
                        modifier = Modifier
                            .width(305.dp)
                            .height(145.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onApplyPromoBanner(banner.promoCode) }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_skardu),
                            contentDescription = banner.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SkarduNavy.copy(alpha = 0.92f), SkarduCrimson.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatusPill(text = "CODE: ${banner.promoCode}", containerColor = SkarduGold, contentColor = SkarduText)
                            Column {
                                Text(banner.title, style = MaterialTheme.typography.titleLarge, color = SkarduWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(banner.subtitle, style = MaterialTheme.typography.bodySmall, color = SkarduWhite.copy(alpha = 0.9f), maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        // Food Categories
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FoodArtwork.allCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SkarduCrimson,
                            selectedLabelColor = SkarduWhite
                        )
                    )
                }
            }
        }

        // Special Offers / Best-Selling Dishes
        val filteredDishes = state.foodItems.filter { item ->
            item.isAvailable && !item.isOutOfStock &&
                (selectedCategory == "All" || item.categoryName.equals(selectedCategory, ignoreCase = true)) &&
                approvedRestaurants.any { it.id == item.restaurantId }
        }
        val bestSellers = filteredDishes.filter { it.isBestSeller || it.discountPricePkr != null }.ifEmpty { filteredDishes.take(5) }

        if (bestSellers.isNotEmpty()) {
            item {
                Text(state.strings.bestSellers, style = MaterialTheme.typography.headlineSmall)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(bestSellers, key = { it.id }) { dish ->
                        DishHighlightCard(dish = dish, onClick = { onSelectFood(dish) })
                    }
                }
            }
        }

        // Recently Viewed
        val recentlyViewed = state.recentlyViewedIds.mapNotNull { id -> approvedRestaurants.firstOrNull { it.id == id } }
        if (recentlyViewed.isNotEmpty()) {
            item {
                Text("Recently Viewed", style = MaterialTheme.typography.headlineSmall)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyViewed, key = { it.id }) { rest ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.width(200.dp).clickable { onOpenRestaurant(rest) }
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(FoodArtwork.drawableForKey(rest.imageResKey)),
                                    contentDescription = rest.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(rest.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${rest.deliveryTimeMins} min • ★ ${rest.rating}", style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popular & Nearby Restaurants
        item {
            Text(state.strings.popularRestaurants, style = MaterialTheme.typography.headlineSmall)
        }
        val displayRests = if (selectedCategory == "All") cityRestaurants else {
            approvedRestaurants.filter { r ->
                state.foodItems.any { it.restaurantId == r.id && it.categoryName.equals(selectedCategory, ignoreCase = true) }
            }.ifEmpty { cityRestaurants }
        }
        items(displayRests, key = { it.id }) { rest ->
            val distanceKm = GbRegions.haversineKm(userPoint, GeoPoint(rest.latitude, rest.longitude))
            RestaurantCard(
                restaurant = rest,
                distanceKm = distanceKm,
                isFavorite = rest.id in state.favoriteRestaurantIds,
                onClick = { onOpenRestaurant(rest) },
                onToggleFavorite = { onToggleFavorite(rest) }
            )
        }
    }
}

@Composable
private fun DishHighlightCard(dish: FoodItem, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(190.dp)
            .clickable(onClick = onClick)
            .testTag("dish_card_${dish.id}")
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                Image(
                    painter = painterResource(FoodArtwork.drawableForKey(dish.imageResKey)),
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (dish.discountPricePkr != null) {
                    StatusPill(
                        text = "OFFER",
                        containerColor = SkarduCrimson,
                        contentColor = SkarduWhite,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(dish.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(dish.categoryName, style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(Formatters.formatPkr(dish.effectivePricePkr), style = MaterialTheme.typography.titleSmall, color = SkarduCrimson)
                    if (dish.discountPricePkr != null) {
                        Text(
                            Formatters.formatPkr(dish.pricePkr),
                            style = MaterialTheme.typography.labelSmall,
                            textDecoration = TextDecoration.LineThrough,
                            color = SkarduTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RestaurantCard(
    restaurant: Restaurant,
    distanceKm: Double,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("restaurant_card_${restaurant.id}")
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                Image(
                    painter = painterResource(FoodArtwork.drawableForKey(restaurant.imageResKey)),
                    contentDescription = restaurant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (restaurant.isOpen) "${restaurant.deliveryTimeMins} mins • ${restaurant.city}" else "Closed",
                        containerColor = if (restaurant.isOpen) SkarduWhite else SkarduCrimsonDark,
                        contentColor = if (restaurant.isOpen) SkarduText else SkarduWhite
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = SkarduWhite.copy(alpha = 0.9f))
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = SkarduCrimson
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(restaurant.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Surface(color = SkarduEmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "★ ${restaurant.rating} (${restaurant.totalReviews})",
                            style = MaterialTheme.typography.labelMedium,
                            color = SkarduEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(restaurant.description, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Fee: ${Formatters.formatPkr(restaurant.deliveryFeePkr)}", style = MaterialTheme.typography.labelMedium, color = SkarduNavy)
                    Text("Min: ${Formatters.formatPkr(restaurant.minimumOrderPkr)}", style = MaterialTheme.typography.labelMedium, color = SkarduTextSecondary)
                    Text("${"%.1f".format(distanceKm)} km", style = MaterialTheme.typography.labelMedium, color = SkarduTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun CustomerSearchTab(
    state: AppUiState,
    approvedRestaurants: List<Restaurant>,
    onOpenRestaurant: (Restaurant) -> Unit,
    onSelectFood: (FoodItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matchedRestaurants = remember(query, approvedRestaurants) {
        approvedRestaurants.filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                it.city.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
        }
    }
    val matchedDishes = remember(query, state.foodItems, approvedRestaurants) {
        val approvedIds = approvedRestaurants.map { it.id }.toSet()
        state.foodItems.filter {
            it.restaurantId in approvedIds && it.isAvailable && !it.isOutOfStock &&
                (query.isBlank() || it.name.contains(query, ignoreCase = true) || it.categoryName.contains(query, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(state.strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "Clear") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("search_query_input")
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (matchedDishes.isNotEmpty()) {
                item { Text("Dishes (${matchedDishes.size})", style = MaterialTheme.typography.titleMedium) }
                items(matchedDishes, key = { it.id }) { dish ->
                    val rest = approvedRestaurants.firstOrNull { it.id == dish.restaurantId }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectFood(dish) }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(FoodArtwork.drawableForKey(dish.imageResKey)),
                                contentDescription = dish.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dish.name, style = MaterialTheme.typography.titleMedium)
                                Text("${rest?.name ?: ""} • ${dish.categoryName}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                            Text(Formatters.formatPkr(dish.effectivePricePkr), style = MaterialTheme.typography.titleSmall, color = SkarduCrimson)
                        }
                    }
                }
            }
            if (matchedRestaurants.isNotEmpty()) {
                item { Text("Restaurants (${matchedRestaurants.size})", style = MaterialTheme.typography.titleMedium) }
                items(matchedRestaurants, key = { it.id }) { rest ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenRestaurant(rest) }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(FoodArtwork.drawableForKey(rest.imageResKey)),
                                contentDescription = rest.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rest.name, style = MaterialTheme.typography.titleMedium)
                                Text("${rest.city} • ★ ${rest.rating} • ${rest.deliveryTimeMins} mins", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOrdersTab(
    orders: List<Order>,
    onTrackOrder: (Order) -> Unit,
    onCancelOrder: (Order) -> Unit,
    onReorder: (Order) -> Unit,
    onSubmitReview: (Order, Int, String) -> Unit
) {
    var reviewingOrder by remember { mutableStateOf<Order?>(null) }

    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(56.dp), tint = SkarduTextSecondary)
                Spacer(Modifier.height(10.dp))
                Text("No orders yet", style = MaterialTheme.typography.titleLarge)
                Text("Explore Skardu restaurants and place your first order!", style = MaterialTheme.typography.bodyMedium, color = SkarduTextSecondary)
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(orders, key = { it.id }) { order ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(order.restaurantName, style = MaterialTheme.typography.titleLarge)
                            Text("${order.orderNumber} • ${Formatters.formatKarachiTime(order.placedAt)}", style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                        }
                        OrderStatusBadge(order.status)
                    }
                    Text(
                        order.items.joinToString { "${it.quantity}x ${it.itemName}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SkarduTextSecondary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total: ${Formatters.formatPkr(order.totalPkr)}", style = MaterialTheme.typography.titleMedium, color = SkarduCrimson)
                        if (order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED && order.status != OrderStatus.REJECTED) {
                            Text("Delivery PIN: ${order.deliveryPin}", style = MaterialTheme.typography.labelLarge, color = SkarduNavy)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onTrackOrder(order) }, modifier = Modifier.weight(1f).testTag("track_order_${order.id}")) {
                            Text("Live Track")
                        }
                        if (order.status == OrderStatus.PENDING) {
                            OutlinedButton(onClick = { onCancelOrder(order) }, modifier = Modifier.weight(1f)) {
                                Text("Cancel")
                            }
                        } else {
                            OutlinedButton(onClick = { onReorder(order) }, modifier = Modifier.weight(1f)) {
                                Text("Reorder")
                            }
                        }
                        if (order.status == OrderStatus.DELIVERED) {
                            FilledTonalButton(onClick = { reviewingOrder = order }) {
                                Text("Rate")
                            }
                        }
                    }
                }
            }
        }
    }

    reviewingOrder?.let { ord ->
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewingOrder = null },
            title = { Text("Rate ${ord.restaurantName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = SkarduGold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Your review") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(ord, rating, comment.ifBlank { "Great food and service!" })
                    reviewingOrder = null
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { reviewingOrder = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CustomerFavoritesTab(
    favoriteRestaurants: List<Restaurant>,
    onOpenRestaurant: (Restaurant) -> Unit,
    onRemoveFavorite: (Restaurant) -> Unit
) {
    if (favoriteRestaurants.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Tap the heart on any restaurant to save favorites.", color = SkarduTextSecondary)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(favoriteRestaurants, key = { it.id }) { rest ->
            RestaurantCard(
                restaurant = rest,
                distanceKm = 1.2,
                isFavorite = true,
                onClick = { onOpenRestaurant(rest) },
                onToggleFavorite = { onRemoveFavorite(rest) }
            )
        }
    }
}

@Composable
private fun CustomerProfileTab(
    state: AppUiState,
    vm: MainViewModel,
    onOpenLanguage: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val user = state.currentUser ?: return
    var editName by remember(user.id) { mutableStateOf(user.fullName) }
    var editPhone by remember(user.id) { mutableStateOf(user.phone) }
    var newAddrLabel by remember { mutableStateOf("") }
    var newAddrStreet by remember { mutableStateOf("") }
    var showAddAddr by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Account Profile", style = MaterialTheme.typography.titleLarge)
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { vm.updateProfile(editName, editPhone, state.selectedCity) }) {
                        Text("Save Profile")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Saved Addresses", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { showAddAddr = true }) { Text("+ Add") }
                    }
                    state.addresses.forEach { addr ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Home, contentDescription = null, tint = SkarduCrimson)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${addr.label} (${addr.city})", style = MaterialTheme.typography.titleSmall)
                                Text(addr.streetAddress, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                            IconButton(onClick = { vm.deleteAddress(addr.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete address")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    ListTileRow(Icons.Outlined.Translate, "${state.strings.language}: ${state.language.displayName}", onOpenLanguage)
                    ListTileRow(Icons.Outlined.SupportAgent, "Customer Support (${state.settings.supportPhone})", onOpenSupport)
                    ListTileRow(Icons.Outlined.Logout, state.strings.logout, { vm.logout() }, tint = SkarduCrimsonDark)
                }
            }
        }
    }

    if (showAddAddr) {
        AlertDialog(
            onDismissRequest = { showAddAddr = false },
            title = { Text("Add Delivery Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newAddrLabel, onValueChange = { newAddrLabel = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
                    OutlinedTextField(value = newAddrStreet, onValueChange = { newAddrStreet = it }, label = { Text("Street / Mohalla / Landmark") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val c = GbRegions.cityCenters[state.selectedCity] ?: GbRegions.cityCenters.getValue("Skardu")
                    if (newAddrStreet.isNotBlank()) {
                        vm.saveAddress(newAddrLabel.ifBlank { "Home" }, newAddrStreet, state.selectedCity, "Saved pin", c.latitude, c.longitude)
                        showAddAddr = false
                        newAddrLabel = ""; newAddrStreet = ""
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAddr = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ListTileRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = SkarduText
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = tint, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SkarduTextSecondary)
    }
}
