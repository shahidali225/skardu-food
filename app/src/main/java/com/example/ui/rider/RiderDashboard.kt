package com.example.ui.rider

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.core.GeoPoint
import com.example.core.GbRegions
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.customer.ListTileRow
import com.example.ui.restaurant.MetricTile
import com.example.ui.theme.*
import com.example.viewmodel.AppUiState
import com.example.viewmodel.MainViewModel

enum class RiderTab { HOME, REQUESTS, DELIVERIES, EARNINGS, PROFILE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiderDashboard(
    state: AppUiState,
    vm: MainViewModel
) {
    var activeTab by remember { mutableStateOf(RiderTab.HOME) }
    var showNotifications by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    if (activeTab != RiderTab.HOME) {
        BackHandler { activeTab = RiderTab.HOME }
    }

    val rider = state.currentRiderProfile
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            vm.toggleRiderOnline(true)
        } else {
            vm.showToast("Location permission is needed to share live rider location while online.")
            vm.toggleRiderOnline(true)
        }
    }

    val availableRequests = remember(state.orders, rider) {
        state.orders.filter { it.status == OrderStatus.READY_FOR_PICKUP && it.riderId == null }
    }
    val myActiveDeliveries = remember(state.orders, rider) {
        if (rider == null) emptyList()
        else state.orders.filter {
            it.riderId == rider.id && it.status in setOf(OrderStatus.RIDER_ASSIGNED, OrderStatus.PICKED_UP, OrderStatus.ON_THE_WAY)
        }
    }
    val myHistory = remember(state.orders, rider) {
        if (rider == null) emptyList()
        else state.orders.filter { it.riderId == rider.id && it.status == OrderStatus.DELIVERED }
    }
    val myEarnings = remember(state.riderEarnings, rider) {
        if (rider == null) emptyList() else state.riderEarnings.filter { it.riderId == rider.id }
    }

    Scaffold(
        containerColor = SkarduBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = SkarduWhite, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("RIDER COCKPIT", style = MaterialTheme.typography.labelSmall, color = SkarduEmerald, fontWeight = FontWeight.Bold)
                        Text(rider?.fullName ?: (state.currentUser?.fullName ?: "Rider"), style = MaterialTheme.typography.titleLarge)
                    }
                    if (rider != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (rider.isOnline) "ONLINE" else "OFFLINE",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (rider.isOnline) SkarduEmerald else SkarduTextSecondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = rider.isOnline,
                                onCheckedChange = { goOnline ->
                                    if (goOnline) {
                                        locationLauncher.launch(
                                            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                                        )
                                    } else {
                                        vm.toggleRiderOnline(false)
                                    }
                                },
                                modifier = Modifier.testTag("rider_online_switch")
                            )
                        }
                    }
                    BadgedBox(
                        badge = {
                            if (state.unreadNotificationsCount > 0) Badge { Text("${state.unreadNotificationsCount}") }
                        }
                    ) {
                        IconButton(onClick = { showNotifications = true }) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SkarduWhite) {
                val tabs = listOf(
                    Triple(RiderTab.HOME, state.strings.home, Icons.Filled.Home to Icons.Outlined.Home),
                    Triple(RiderTab.REQUESTS, state.strings.requests, Icons.Filled.NotificationsActive to Icons.Outlined.NotificationsActive),
                    Triple(RiderTab.DELIVERIES, state.strings.deliveries, Icons.Filled.DeliveryDining to Icons.Outlined.DeliveryDining),
                    Triple(RiderTab.EARNINGS, state.strings.earnings, Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
                    Triple(RiderTab.PROFILE, state.strings.profile, Icons.Filled.Person to Icons.Outlined.Person)
                )
                tabs.forEach { (tab, label, icons) ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = { Icon(if (selected) icons.first else icons.second, contentDescription = label) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("rider_nav_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { padding ->
        if (rider == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Button(onClick = { vm.logout() }) { Text(state.strings.logout) }
            }
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (rider.approvalStatus != ApprovalStatus.APPROVED) {
                Surface(color = SkarduGoldContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = SkarduAmber)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Rider Verification: ${rider.approvalStatus.label}. Admin must approve CNIC & vehicle docs before accepting rides.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            when (activeTab) {
                RiderTab.HOME -> RiderHomeTab(
                    rider = rider,
                    pendingCount = availableRequests.size,
                    activeCount = myActiveDeliveries.size,
                    earningsTotal = myEarnings.sumOf { it.deliveryFeePkr },
                    activeDelivery = myActiveDeliveries.firstOrNull(),
                    onOpenRequests = { activeTab = RiderTab.REQUESTS },
                    onOpenDeliveries = { activeTab = RiderTab.DELIVERIES }
                )
                RiderTab.REQUESTS -> RiderRequestsTab(
                    rider = rider,
                    requests = availableRequests,
                    restaurants = state.restaurants,
                    onAccept = {
                        vm.acceptDelivery(it.id)
                        activeTab = RiderTab.DELIVERIES
                    }
                )
                RiderTab.DELIVERIES -> RiderDeliveriesTab(
                    activeDeliveries = myActiveDeliveries,
                    history = myHistory,
                    restaurants = state.restaurants,
                    onAdvance = { ordId, status, pin -> vm.advanceDelivery(ordId, status, pin) }
                )
                RiderTab.EARNINGS -> RiderEarningsTab(myEarnings)
                RiderTab.PROFILE -> RiderProfileTab(
                    rider = rider,
                    state = state,
                    vm = vm,
                    onOpenLanguage = { showLanguageDialog = true },
                    onOpenSupport = { showSupportDialog = true }
                )
            }
        }
    }

    if (showNotifications) {
        val myNotifs = state.notifications.filter { it.userId == state.currentUser?.id }
        NotificationsDialog(myNotifs, { vm.markNotificationRead(it) }, { vm.markAllNotificationsRead() }, { showNotifications = false })
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(state.language, { vm.setLanguage(it) }, { showLanguageDialog = false })
    }
    if (showSupportDialog) {
        SupportTicketDialog({ s, m -> vm.submitSupportTicket(s, m) }, { showSupportDialog = false })
    }
}

@Composable
private fun RiderHomeTab(
    rider: RiderProfile,
    pendingCount: Int,
    activeCount: Int,
    earningsTotal: Int,
    activeDelivery: Order?,
    onOpenRequests: () -> Unit,
    onOpenDeliveries: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Total Deliveries", "${rider.totalDeliveries}", SkarduNavy, Modifier.weight(1f))
                MetricTile("Total Earnings", Formatters.formatPkr(earningsTotal), SkarduEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Open Requests", "$pendingCount", SkarduCrimson, Modifier.weight(1f))
                MetricTile("Active Runs", "$activeCount", SkarduAmber, Modifier.weight(1f))
            }
        }

        if (activeDelivery != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SkarduNavy), shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ACTIVE DELIVERY • ${activeDelivery.orderNumber}", style = MaterialTheme.typography.labelMedium, color = SkarduGold)
                        Text("${activeDelivery.restaurantName} -> ${activeDelivery.deliveryAddress}", style = MaterialTheme.typography.titleMedium, color = SkarduWhite)
                        Text("Customer: ${activeDelivery.customerName} (${activeDelivery.customerPhone})", style = MaterialTheme.typography.bodySmall, color = SkarduWhite.copy(alpha = 0.85f))
                        Button(
                            onClick = onOpenDeliveries,
                            colors = ButtonDefaults.buttonColors(containerColor = SkarduCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Continue Delivery Workflow") }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dispatch Status", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (rider.isOnline) "Sharing live GPS location while online in ${rider.city}."
                        else "You are currently offline. Toggle ONLINE in the header to accept delivery requests.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SkarduTextSecondary
                    )
                    Button(onClick = onOpenRequests, modifier = Modifier.fillMaxWidth()) {
                        Text("View $pendingCount Available Request(s)")
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderRequestsTab(
    rider: RiderProfile,
    requests: List<Order>,
    restaurants: List<Restaurant>,
    onAccept: (Order) -> Unit
) {
    if (requests.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No pickup requests right now. Restaurants mark orders Ready for Pickup to dispatch here.", color = SkarduTextSecondary, modifier = Modifier.padding(24.dp))
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(requests, key = { it.id }) { order ->
            val rest = restaurants.firstOrNull { it.id == order.restaurantId }
            val distKm = if (rest != null) {
                GbRegions.haversineKm(GeoPoint(rest.latitude, rest.longitude), GeoPoint(order.deliveryLatitude, order.deliveryLongitude))
            } else 1.5

            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.orderNumber} • ${order.deliveryCity}", style = MaterialTheme.typography.titleLarge)
                        StatusPill(Formatters.formatPkr(order.deliveryFeePkr), SkarduEmeraldContainer, SkarduEmerald)
                    }
                    Text("Pickup: ${order.restaurantName} (${rest?.address ?: ""})", style = MaterialTheme.typography.bodyMedium)
                    Text("Dropoff: ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium)
                    Text("Estimated Distance: ${"%.1f".format(distKm)} km • COD: ${Formatters.formatPkr(order.totalPkr)}", style = MaterialTheme.typography.labelMedium, color = SkarduNavy)
                    Button(
                        onClick = { onAccept(order) },
                        enabled = rider.isOnline && rider.approvalStatus == ApprovalStatus.APPROVED,
                        modifier = Modifier.fillMaxWidth().testTag("accept_delivery_${order.id}")
                    ) {
                        Text(if (rider.isOnline) "Accept Delivery" else "Go Online to Accept")
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderDeliveriesTab(
    activeDeliveries: List<Order>,
    history: List<Order>,
    restaurants: List<Restaurant>,
    onAdvance: (String, OrderStatus, String?) -> Unit
) {
    val context = LocalContext.current
    var pinDialogOrder by remember { mutableStateOf<Order?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (activeDeliveries.isNotEmpty()) {
            item { Text("Active Deliveries", style = MaterialTheme.typography.headlineSmall) }
            items(activeDeliveries, key = { it.id }) { order ->
                val rest = restaurants.firstOrNull { it.id == order.restaurantId }
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.orderNumber, style = MaterialTheme.typography.titleLarge)
                            OrderStatusBadge(order.status)
                        }
                        OpenStreetMapCard(
                            centerLat = rest?.latitude ?: 35.2971,
                            centerLng = rest?.longitude ?: 75.6333,
                            markerTitle = order.restaurantName,
                            secondaryLat = order.deliveryLatitude,
                            secondaryLng = order.deliveryLongitude,
                            secondaryTitle = order.deliveryAddress
                        )
                        Text("Pickup: ${order.restaurantName} • ${rest?.phone ?: ""}", style = MaterialTheme.typography.bodySmall)
                        Text("Customer: ${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        Text("Address: ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val geoUri = Uri.parse("geo:${order.deliveryLatitude},${order.deliveryLongitude}?q=${Uri.encode(order.deliveryAddress)}")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Navigate")
                            }
                            when (order.status) {
                                OrderStatus.RIDER_ASSIGNED -> Button(
                                    onClick = { onAdvance(order.id, OrderStatus.PICKED_UP, null) },
                                    modifier = Modifier.weight(1f).testTag("rider_pickup_${order.id}")
                                ) { Text("Picked Up") }
                                OrderStatus.PICKED_UP -> Button(
                                    onClick = { onAdvance(order.id, OrderStatus.ON_THE_WAY, null) },
                                    modifier = Modifier.weight(1f).testTag("rider_ontheway_${order.id}")
                                ) { Text("On the Way") }
                                OrderStatus.ON_THE_WAY -> Button(
                                    onClick = { pinDialogOrder = order },
                                    colors = ButtonDefaults.buttonColors(containerColor = SkarduEmerald),
                                    modifier = Modifier.weight(1f).testTag("rider_deliver_${order.id}")
                                ) { Text("Complete (PIN)") }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }

        item { Text("Completed Deliveries (${history.size})", style = MaterialTheme.typography.headlineSmall) }
        items(history, key = { it.id }) { ord ->
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ord.orderNumber} • ${ord.restaurantName}", style = MaterialTheme.typography.titleSmall)
                        Text(ord.deliveryAddress, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                    }
                    Text("+${Formatters.formatPkr(ord.deliveryFeePkr)}", style = MaterialTheme.typography.titleSmall, color = SkarduEmerald)
                }
            }
        }
    }

    pinDialogOrder?.let { ord ->
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinDialogOrder = null },
            title = { Text("Confirm Delivery • ${ord.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ask customer ${ord.customerName} for their 4-digit delivery PIN before marking Delivered. Collect ${Formatters.formatPkr(ord.totalPkr)} if COD.")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("4-Digit Customer PIN (hint: ${ord.deliveryPin})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rider_pin_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdvance(ord.id, OrderStatus.DELIVERED, pinInput)
                        pinDialogOrder = null
                    },
                    modifier = Modifier.testTag("confirm_pin_deliver_btn")
                ) { Text("Verify & Deliver") }
            },
            dismissButton = { TextButton(onClick = { pinDialogOrder = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun RiderEarningsTab(earnings: List<RiderEarning>) {
    val totalFee = earnings.sumOf { it.deliveryFeePkr }
    val totalCash = earnings.sumOf { it.cashCollectedPkr }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Delivery Fees", Formatters.formatPkr(totalFee), SkarduEmerald, Modifier.weight(1f))
                MetricTile("Cash Collected", Formatters.formatPkr(totalCash), SkarduNavy, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Weekly Earnings Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    RevenueBarChart(
                        bars = listOf("Mon" to 420, "Tue" to 580, "Wed" to 650, "Thu" to 510, "Fri" to 890, "Sat" to totalFee.coerceAtLeast(300), "Sun" to 720),
                        barColor = SkarduEmerald
                    )
                }
            }
        }
        items(earnings, key = { it.id }) { e ->
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Order ${e.orderNumber}", style = MaterialTheme.typography.titleSmall)
                        Text("${Formatters.formatKarachiTime(e.createdAt)} • Cash: ${Formatters.formatPkr(e.cashCollectedPkr)}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                    }
                    Text("+${Formatters.formatPkr(e.deliveryFeePkr)}", style = MaterialTheme.typography.titleSmall, color = SkarduEmerald)
                }
            }
        }
    }
}

@Composable
private fun RiderProfileTab(
    rider: RiderProfile,
    state: AppUiState,
    vm: MainViewModel,
    onOpenLanguage: () -> Unit,
    onOpenSupport: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(rider.fullName, style = MaterialTheme.typography.headlineSmall)
                        ApprovalBadge(rider.approvalStatus)
                    }
                    Text("CNIC: ${rider.cnicNumber}", style = MaterialTheme.typography.bodyMedium)
                    Text("Vehicle: ${rider.vehicleType} (${rider.vehicleRegistration})", style = MaterialTheme.typography.bodyMedium)
                    Text("City: ${rider.city} • Phone: ${Formatters.formatPakPhone(rider.phone)}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    ListTileRow(Icons.Outlined.Translate, "${state.strings.language}: ${state.language.displayName}", onOpenLanguage)
                    ListTileRow(Icons.Outlined.SupportAgent, "Rider Support", onOpenSupport)
                    ListTileRow(Icons.Outlined.Logout, state.strings.logout, { vm.logout() }, tint = SkarduCrimsonDark)
                }
            }
        }
    }
}
