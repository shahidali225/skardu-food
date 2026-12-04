package com.example.ui.restaurant

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.customer.ListTileRow
import com.example.ui.theme.*
import com.example.viewmodel.AppUiState
import com.example.viewmodel.MainViewModel
import java.util.UUID

enum class RestaurantTab { DASHBOARD, ORDERS, MENU, REPORTS, PROFILE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDashboard(
    state: AppUiState,
    vm: MainViewModel
) {
    var activeTab by remember { mutableStateOf(RestaurantTab.DASHBOARD) }
    var showNotifications by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showBusinessSwitcher by remember { mutableStateOf(false) }
    var editingFoodItem by remember { mutableStateOf<FoodItem?>(null) }
    var showAddFoodDialog by remember { mutableStateOf(false) }

    if (activeTab != RestaurantTab.DASHBOARD) {
        BackHandler { activeTab = RestaurantTab.DASHBOARD }
    }

    val restaurant = state.currentManagedRestaurant
    val restOrders = remember(state.orders, restaurant) {
        if (restaurant == null) emptyList() else state.orders.filter { it.restaurantId == restaurant.id }
    }
    val restMenu = remember(state.foodItems, restaurant) {
        if (restaurant == null) emptyList() else state.foodItems.filter { it.restaurantId == restaurant.id }
    }

    Scaffold(
        containerColor = SkarduBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = SkarduNavy, contentColor = SkarduWhite, shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = state.managedRestaurants.size > 1) { showBusinessSwitcher = true }
                    ) {
                        Text("KITCHEN COMMAND", style = MaterialTheme.typography.labelSmall, color = SkarduGold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                restaurant?.name ?: "No Restaurant Assigned",
                                style = MaterialTheme.typography.titleLarge,
                                color = SkarduWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.managedRestaurants.size > 1) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch Restaurant", tint = SkarduGold, modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }

                    BadgedBox(
                        badge = {
                            if (state.unreadNotificationsCount > 0) Badge { Text("${state.unreadNotificationsCount}") }
                        }
                    ) {
                        IconButton(onClick = { showNotifications = true }) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = SkarduWhite)
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SkarduWhite) {
                val tabs = listOf(
                    Triple(RestaurantTab.DASHBOARD, state.strings.dashboard, Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
                    Triple(RestaurantTab.ORDERS, state.strings.orders, Icons.Filled.Receipt to Icons.Outlined.Receipt),
                    Triple(RestaurantTab.MENU, state.strings.menu, Icons.Filled.RestaurantMenu to Icons.Outlined.RestaurantMenu),
                    Triple(RestaurantTab.REPORTS, state.strings.reports, Icons.Filled.Analytics to Icons.Outlined.Analytics),
                    Triple(RestaurantTab.PROFILE, state.strings.profile, Icons.Filled.Store to Icons.Outlined.Store)
                )
                tabs.forEach { (tab, label, icons) ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = { Icon(if (selected) icons.first else icons.second, contentDescription = label) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("rest_nav_${tab.name.lowercase()}")
                    )
                }
            }
        },
        floatingActionButton = {
            if (activeTab == RestaurantTab.MENU && restaurant != null) {
                FloatingActionButton(
                    onClick = { showAddFoodDialog = true },
                    containerColor = SkarduCrimson,
                    contentColor = SkarduWhite,
                    modifier = Modifier.testTag("add_food_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Dish")
                }
            }
        }
    ) { padding ->
        if (restaurant == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("No restaurant profile linked.", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.logout() }) { Text(state.strings.logout) }
                }
            }
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (restaurant.approvalStatus != ApprovalStatus.APPROVED) {
                Surface(color = SkarduGoldContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = SkarduAmber)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Status: ${restaurant.approvalStatus.label}. Super Admin approval is required before accepting live orders.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            when (activeTab) {
                RestaurantTab.DASHBOARD -> RestaurantOverviewTab(restaurant, restOrders, restMenu, onJumpOrders = { activeTab = RestaurantTab.ORDERS })
                RestaurantTab.ORDERS -> RestaurantOrdersTab(
                    orders = restOrders,
                    onUpdateStatus = { orderId, status, prep -> vm.updateOrderByRestaurant(orderId, status, prep) }
                )
                RestaurantTab.MENU -> RestaurantMenuTab(
                    restaurant = restaurant,
                    menu = restMenu,
                    onEdit = { editingFoodItem = it },
                    onToggleAvailability = { item -> vm.saveFoodItem(item.copy(isAvailable = !item.isAvailable)) },
                    onToggleOutOfStock = { item -> vm.saveFoodItem(item.copy(isOutOfStock = !item.isOutOfStock)) },
                    onDelete = { vm.deleteFoodItem(it.id) }
                )
                RestaurantTab.REPORTS -> RestaurantReportsTab(
                    restaurant = restaurant,
                    orders = restOrders,
                    payouts = state.payouts.filter { it.restaurantId == restaurant.id },
                    onExportCsv = { vm.exportCsvReport {} }
                )
                RestaurantTab.PROFILE -> RestaurantProfileTab(
                    restaurant = restaurant,
                    members = state.members.filter { it.restaurantId == restaurant.id },
                    reviews = state.reviews.filter { it.restaurantId == restaurant.id },
                    state = state,
                    vm = vm,
                    onOpenLanguage = { showLanguageDialog = true },
                    onOpenSupport = { showSupportDialog = true }
                )
            }
        }
    }

    if (showBusinessSwitcher) {
        AlertDialog(
            onDismissRequest = { showBusinessSwitcher = false },
            title = { Text("Switch Restaurant Branch") },
            text = {
                Column {
                    state.managedRestaurants.forEach { rest ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.switchManagedRestaurant(rest.id)
                                    showBusinessSwitcher = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = rest.id == restaurant?.id, onClick = {
                                vm.switchManagedRestaurant(rest.id)
                                showBusinessSwitcher = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(rest.name, style = MaterialTheme.typography.titleMedium)
                                Text("${rest.city} • ${rest.approvalStatus.label}", style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBusinessSwitcher = false }) { Text("Close") } }
        )
    }

    if (showAddFoodDialog && restaurant != null) {
        FoodEditorDialog(
            restaurantId = restaurant.id,
            existing = null,
            onSave = { vm.saveFoodItem(it); showAddFoodDialog = false },
            onDismiss = { showAddFoodDialog = false }
        )
    }

    editingFoodItem?.let { item ->
        FoodEditorDialog(
            restaurantId = item.restaurantId,
            existing = item,
            onSave = { vm.saveFoodItem(it); editingFoodItem = null },
            onDismiss = { editingFoodItem = null }
        )
    }

    if (showNotifications) {
        val myNotifs = state.notifications.filter { it.userId == state.currentUser?.id }
        NotificationsDialog(
            notifications = myNotifs,
            onMarkRead = { vm.markNotificationRead(it) },
            onMarkAllRead = { vm.markAllNotificationsRead() },
            onDismiss = { showNotifications = false }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(state.language, { vm.setLanguage(it) }, { showLanguageDialog = false })
    }

    if (showSupportDialog) {
        SupportTicketDialog({ s, m -> vm.submitSupportTicket(s, m) }, { showSupportDialog = false })
    }
}

@Composable
private fun RestaurantOverviewTab(
    restaurant: Restaurant,
    orders: List<Order>,
    menu: List<FoodItem>,
    onJumpOrders: () -> Unit
) {
    val pending = orders.count { it.status == OrderStatus.PENDING }
    val completed = orders.count { it.status == OrderStatus.DELIVERED }
    val cancelled = orders.count { it.status == OrderStatus.CANCELLED || it.status == OrderStatus.REJECTED }
    val totalSales = orders.filter { it.status != OrderStatus.CANCELLED && it.status != OrderStatus.REJECTED }.sumOf { it.subtotalPkr }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Total Revenue", Formatters.formatPkr(totalSales), SkarduNavy, Modifier.weight(1f))
                MetricTile("Pending Orders", "$pending", SkarduCrimson, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Total Orders", "${orders.size}", SkarduText, Modifier.weight(1f))
                MetricTile("Completed / Canc.", "$completed / $cancelled", SkarduEmerald, Modifier.weight(1f))
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Recent Incoming Orders", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onJumpOrders) { Text("Manage All") }
                    }
                    if (orders.isEmpty()) {
                        Text("No orders received yet.", color = SkarduTextSecondary)
                    } else {
                        orders.take(4).forEach { ord ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ord.orderNumber} • ${ord.customerName}", style = MaterialTheme.typography.titleSmall)
                                    Text("${ord.items.sumOf { it.quantity }} item(s) • ${Formatters.formatPkr(ord.totalPkr)}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                                }
                                OrderStatusBadge(ord.status)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Popular Menu Items (${menu.size})", style = MaterialTheme.typography.titleLarge)
                    menu.take(4).forEach { dish ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(dish.name, style = MaterialTheme.typography.bodyMedium)
                            Text(Formatters.formatPkr(dish.effectivePricePkr), style = MaterialTheme.typography.titleSmall, color = SkarduCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestaurantOrdersTab(
    orders: List<Order>,
    onUpdateStatus: (String, OrderStatus, Int?) -> Unit
) {
    var filter by remember { mutableStateOf("Active") }
    val shown = orders.filter {
        when (filter) {
            "Active" -> it.status !in setOf(OrderStatus.DELIVERED, OrderStatus.REJECTED, OrderStatus.CANCELLED)
            "History" -> it.status in setOf(OrderStatus.DELIVERED, OrderStatus.REJECTED, OrderStatus.CANCELLED)
            else -> true
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Active", "History", "All").forEach { tab ->
                FilterChip(selected = filter == tab, onClick = { filter = tab }, label = { Text(tab) })
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(shown, key = { it.id }) { order ->
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleLarge)
                                Text("${order.customerPhone} • ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                            OrderStatusBadge(order.status)
                        }
                        order.items.forEach { line ->
                            Text("• ${line.quantity}x ${line.itemName} (${Formatters.formatPkr(line.lineTotalPkr)})", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (order.deliveryInstructions.isNotBlank()) {
                            Text("Note: ${order.deliveryInstructions}", style = MaterialTheme.typography.labelSmall, color = SkarduAmber)
                        }
                        Text("Total: ${Formatters.formatPkr(order.totalPkr)} • ${order.paymentMethod}", style = MaterialTheme.typography.titleSmall, color = SkarduNavy)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (order.status) {
                                OrderStatus.PENDING -> {
                                    Button(onClick = { onUpdateStatus(order.id, OrderStatus.CONFIRMED, 25) }, modifier = Modifier.weight(1f).testTag("accept_order_${order.id}")) {
                                        Text("Accept (25m)")
                                    }
                                    OutlinedButton(onClick = { onUpdateStatus(order.id, OrderStatus.REJECTED, null) }, modifier = Modifier.weight(1f)) {
                                        Text("Reject")
                                    }
                                }
                                OrderStatus.CONFIRMED -> {
                                    Button(onClick = { onUpdateStatus(order.id, OrderStatus.PREPARING, null) }, modifier = Modifier.fillMaxWidth().testTag("prepare_order_${order.id}")) {
                                        Text("Mark Preparing")
                                    }
                                }
                                OrderStatus.PREPARING -> {
                                    Button(onClick = { onUpdateStatus(order.id, OrderStatus.READY_FOR_PICKUP, null) }, modifier = Modifier.fillMaxWidth().testTag("ready_order_${order.id}")) {
                                        Text("Ready for Pickup & Request Rider")
                                    }
                                }
                                OrderStatus.READY_FOR_PICKUP -> {
                                    StatusPill("Waiting for Rider Pickup", SkarduGoldContainer, SkarduText)
                                }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestaurantMenuTab(
    restaurant: Restaurant,
    menu: List<FoodItem>,
    onEdit: (FoodItem) -> Unit,
    onToggleAvailability: (FoodItem) -> Unit,
    onToggleOutOfStock: (FoodItem) -> Unit,
    onDelete: (FoodItem) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(menu, key = { it.id }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(FoodArtwork.drawableForKey(item.imageResKey)),
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text("${item.categoryName} • ${Formatters.formatPkr(item.effectivePricePkr)}", style = MaterialTheme.typography.bodySmall, color = SkarduCrimson)
                        }
                        IconButton(onClick = { onEdit(item) }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { onDelete(item) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = item.isAvailable, onCheckedChange = { onToggleAvailability(item) })
                            Spacer(Modifier.width(6.dp))
                            Text(if (item.isAvailable) "Available" else "Hidden", style = MaterialTheme.typography.labelMedium)
                        }
                        FilterChip(
                            selected = item.isOutOfStock,
                            onClick = { onToggleOutOfStock(item) },
                            label = { Text(if (item.isOutOfStock) "Out of Stock" else "In Stock") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RestaurantReportsTab(
    restaurant: Restaurant,
    orders: List<Order>,
    payouts: List<RestaurantPayout>,
    onExportCsv: () -> Unit
) {
    val grossSales = orders.filter { it.status == OrderStatus.DELIVERED }.sumOf { it.subtotalPkr }
    val commission = ((grossSales * restaurant.commissionPercent) / 100.0).toInt()
    val netEarnings = grossSales - commission

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sales & Commission", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = onExportCsv) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                    }
                    RevenueBarChart(
                        bars = listOf("Mon" to 4200, "Tue" to 5800, "Wed" to 4900, "Thu" to 7200, "Fri" to 9600, "Sat" to (grossSales.coerceAtLeast(3500)), "Sun" to 8100),
                        barColor = SkarduNavy
                    )
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Delivered Gross", color = SkarduTextSecondary)
                        Text(Formatters.formatPkr(grossSales), fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Platform Commission (${restaurant.commissionPercent}%)", color = SkarduTextSecondary)
                        Text("-${Formatters.formatPkr(commission)}", color = SkarduCrimson)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Restaurant Revenue", style = MaterialTheme.typography.titleMedium)
                        Text(Formatters.formatPkr(netEarnings), style = MaterialTheme.typography.titleMedium, color = SkarduEmerald)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Payout History", style = MaterialTheme.typography.titleLarge)
                    if (payouts.isEmpty()) {
                        Text("No payouts settled yet.", color = SkarduTextSecondary)
                    } else {
                        payouts.forEach { p ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(p.referenceNo, style = MaterialTheme.typography.titleSmall)
                                    Text(Formatters.formatKarachiDate(p.createdAt), style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Formatters.formatPkr(p.amountPkr), style = MaterialTheme.typography.titleSmall, color = SkarduEmerald)
                                    Text(p.status.uppercase(), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestaurantProfileTab(
    restaurant: Restaurant,
    members: List<RestaurantMember>,
    reviews: List<Review>,
    state: AppUiState,
    vm: MainViewModel,
    onOpenLanguage: () -> Unit,
    onOpenSupport: () -> Unit
) {
    var name by remember(restaurant.id) { mutableStateOf(restaurant.name) }
    var desc by remember(restaurant.id) { mutableStateOf(restaurant.description) }
    var hours by remember(restaurant.id) { mutableStateOf(restaurant.openingHours) }
    var minOrder by remember(restaurant.id) { mutableStateOf(restaurant.minimumOrderPkr.toString()) }
    var prepMins by remember(restaurant.id) { mutableStateOf(restaurant.deliveryTimeMins.toString()) }
    var isOpen by remember(restaurant.id) { mutableStateOf(restaurant.isOpen) }
    var isDelivery by remember(restaurant.id) { mutableStateOf(restaurant.isDeliveryAvailable) }
    var showAddStaff by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Business Settings", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Restaurant Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Opening Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = minOrder, onValueChange = { minOrder = it }, label = { Text("Min Order (PKR)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prepMins, onValueChange = { prepMins = it }, label = { Text("Prep Mins") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Accepting Orders (Open)")
                        Switch(checked = isOpen, onCheckedChange = { isOpen = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Delivery Available")
                        Switch(checked = isDelivery, onCheckedChange = { isDelivery = it })
                    }
                    Button(
                        onClick = {
                            vm.updateRestaurantSettings(
                                restaurant.id, name, desc, hours,
                                minOrder.toIntOrNull() ?: 350, prepMins.toIntOrNull() ?: 25,
                                isOpen, isDelivery
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Restaurant Profile") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Staff Management (${members.size})", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { showAddStaff = true }) { Text("+ Add Staff") }
                    }
                    members.forEach { m ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.staffName} (${m.staffRole})", style = MaterialTheme.typography.titleSmall)
                                Text(m.staffEmail, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                            if (m.staffRole != "owner") {
                                IconButton(onClick = { vm.removeStaff(m.id) }) {
                                    Icon(Icons.Outlined.PersonRemove, contentDescription = "Remove staff")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    ListTileRow(Icons.Outlined.Translate, "${state.strings.language}: ${state.language.displayName}", onOpenLanguage)
                    ListTileRow(Icons.Outlined.SupportAgent, "Partner Support", onOpenSupport)
                    ListTileRow(Icons.Outlined.Logout, state.strings.logout, { vm.logout() }, tint = SkarduCrimsonDark)
                }
            }
        }
    }

    if (showAddStaff) {
        var sName by remember { mutableStateOf("") }
        var sEmail by remember { mutableStateOf("") }
        var sRole by remember { mutableStateOf("kitchen") }
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Add Staff Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Staff Name") }, singleLine = true)
                    OutlinedTextField(value = sEmail, onValueChange = { sEmail = it }, label = { Text("Staff Email") }, singleLine = true)
                    OutlinedTextField(value = sRole, onValueChange = { sRole = it }, label = { Text("Role (manager / kitchen / cashier)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sName.isNotBlank() && sEmail.isNotBlank()) {
                        vm.addStaff(restaurant.id, sName, sEmail, sRole, sRole != "cashier", true, sRole == "manager")
                        showAddStaff = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddStaff = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FoodEditorDialog(
    restaurantId: String,
    existing: FoodItem?,
    onSave: (FoodItem) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(existing?.categoryName ?: "Pakistani Food") }
    var price by remember { mutableStateOf(existing?.pricePkr?.toString() ?: "650") }
    var imageKey by remember { mutableStateOf(existing?.imageResKey ?: "karahi") }
    var variantLabel by remember { mutableStateOf(existing?.variants?.firstOrNull()?.name ?: "Regular") }
    var addonLabel by remember { mutableStateOf(existing?.addons?.firstOrNull()?.name ?: "Extra Naan") }
    var addonPrice by remember { mutableStateOf(existing?.addons?.firstOrNull()?.pricePkr?.toString() ?: "80") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { _ -> }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Menu Item" else "Edit ${existing.name}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dish Name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Pizza, Biryani, BBQ...)") }, singleLine = true)
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (PKR)") }, singleLine = true)
                OutlinedTextField(value = variantLabel, onValueChange = { variantLabel = it }, label = { Text("Default Portion / Variant") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = addonLabel, onValueChange = { addonLabel = it }, label = { Text("Add-on Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = addonPrice, onValueChange = { addonPrice = it }, label = { Text("PKR") }, singleLine = true, modifier = Modifier.width(85.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("karahi", "burger", "momos").forEach { key ->
                        FilterChip(selected = imageKey == key, onClick = { imageKey = key }, label = { Text(key) })
                    }
                }
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pick Custom Dish Photo") }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    val p = price.toIntOrNull() ?: 500
                    onSave(
                        FoodItem(
                            id = existing?.id ?: "food_${UUID.randomUUID().toString().take(8)}",
                            restaurantId = restaurantId,
                            categoryName = category.ifBlank { "Pakistani Food" },
                            name = name.trim(),
                            description = desc.ifBlank { "Freshly prepared on order." },
                            pricePkr = p,
                            discountPricePkr = existing?.discountPricePkr,
                            isAvailable = existing?.isAvailable ?: true,
                            isOutOfStock = existing?.isOutOfStock ?: false,
                            isBestSeller = existing?.isBestSeller ?: false,
                            isRecommended = existing?.isRecommended ?: true,
                            prepTimeMins = existing?.prepTimeMins ?: 20,
                            imageResKey = imageKey,
                            variants = listOf(FoodVariant("v_${UUID.randomUUID().toString().take(4)}", variantLabel, 0)),
                            addons = if (addonLabel.isNotBlank()) listOf(FoodAddon("a_${UUID.randomUUID().toString().take(4)}", addonLabel, addonPrice.toIntOrNull() ?: 0)) else emptyList()
                        )
                    )
                }
            }) { Text("Save Dish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = SkarduTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
