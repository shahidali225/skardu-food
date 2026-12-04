package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.customer.ListTileRow
import com.example.ui.restaurant.MetricTile
import com.example.ui.theme.*
import com.example.viewmodel.AppUiState
import com.example.viewmodel.MainViewModel

enum class AdminSection(val label: String) {
    OVERVIEW("Overview"),
    ORDERS("Orders"),
    RESTAURANTS("Restaurants"),
    RIDERS("Riders"),
    CUSTOMERS("Customers"),
    FINANCE("Finance"),
    REPORTS("Reports"),
    SETTINGS("Settings")
}

@Composable
fun AdminDashboard(
    state: AppUiState,
    vm: MainViewModel
) {
    var activeSection by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var showNotifications by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (activeSection != AdminSection.OVERVIEW) {
        BackHandler { activeSection = AdminSection.OVERVIEW }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Scaffold(
            containerColor = SkarduBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Surface(color = SkarduNavy, contentColor = SkarduWhite, shadowElevation = 3.dp) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SUPER ADMIN CONSOLE", style = MaterialTheme.typography.labelSmall, color = SkarduGold)
                                Text("${state.settings.platformName} • ${activeSection.label}", style = MaterialTheme.typography.titleLarge, color = SkarduWhite)
                            }
                            BadgedBox(
                                badge = {
                                    if (state.unreadNotificationsCount > 0) Badge { Text("${state.unreadNotificationsCount}") }
                                }
                            ) {
                                IconButton(onClick = { showNotifications = true }) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Admin Alerts", tint = SkarduWhite)
                                }
                            }
                            IconButton(onClick = { vm.logout() }, modifier = Modifier.testTag("admin_logout_btn")) {
                                Icon(Icons.Outlined.Logout, contentDescription = "Logout", tint = SkarduWhite)
                            }
                        }

                        if (!isWide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdminSection.entries.forEach { sec ->
                                    FilterChip(
                                        selected = activeSection == sec,
                                        onClick = { activeSection = sec },
                                        label = { Text(sec.label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SkarduCrimson,
                                            selectedLabelColor = SkarduWhite,
                                            containerColor = SkarduNavyDark,
                                            labelColor = SkarduWhite.copy(alpha = 0.85f)
                                        ),
                                        modifier = Modifier.testTag("admin_tab_${sec.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (isWide) {
                    NavigationRail(containerColor = SkarduWhite) {
                        AdminSection.entries.forEach { sec ->
                            NavigationRailItem(
                                selected = activeSection == sec,
                                onClick = { activeSection = sec },
                                icon = { Icon(iconForAdminSection(sec), contentDescription = sec.label) },
                                label = { Text(sec.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeSection) {
                        AdminSection.OVERVIEW -> AdminOverviewSection(state, vm, onJumpSection = { activeSection = it })
                        AdminSection.ORDERS -> AdminOrdersSection(state, vm)
                        AdminSection.RESTAURANTS -> AdminRestaurantsSection(state, vm)
                        AdminSection.RIDERS -> AdminRidersSection(state, vm)
                        AdminSection.CUSTOMERS -> AdminCustomersSection(state, vm)
                        AdminSection.FINANCE -> AdminFinanceSection(state, vm)
                        AdminSection.REPORTS -> AdminReportsSection(state, vm)
                        AdminSection.SETTINGS -> AdminSettingsSection(state, vm, onOpenLanguage = { showLanguageDialog = true })
                    }
                }
            }
        }
    }

    if (showNotifications) {
        val adminNotifs = state.notifications.filter { it.targetRole == UserRole.ADMIN || it.userId == state.currentUser?.id }
        NotificationsDialog(adminNotifs, { vm.markNotificationRead(it) }, { vm.markAllNotificationsRead() }, { showNotifications = false })
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(state.language, { vm.setLanguage(it) }, { showLanguageDialog = false })
    }
}

private fun iconForAdminSection(sec: AdminSection) = when (sec) {
    AdminSection.OVERVIEW -> Icons.Outlined.Dashboard
    AdminSection.ORDERS -> Icons.Outlined.ReceiptLong
    AdminSection.RESTAURANTS -> Icons.Outlined.Storefront
    AdminSection.RIDERS -> Icons.Outlined.TwoWheeler
    AdminSection.CUSTOMERS -> Icons.Outlined.People
    AdminSection.FINANCE -> Icons.Outlined.Payments
    AdminSection.REPORTS -> Icons.Outlined.Assessment
    AdminSection.SETTINGS -> Icons.Outlined.Settings
}

@Composable
private fun AdminOverviewSection(state: AppUiState, vm: MainViewModel, onJumpSection: (AdminSection) -> Unit) {
    val customersCount = state.users.count { it.role == UserRole.CUSTOMER }
    val pendingRests = state.restaurants.filter { it.approvalStatus == ApprovalStatus.PENDING }
    val pendingRiders = state.riders.filter { it.approvalStatus == ApprovalStatus.PENDING }
    val totalGmv = state.orders.filter { it.status != OrderStatus.CANCELLED && it.status != OrderStatus.REJECTED }.sumOf { it.totalPkr }
    val commissionRev = state.orders.filter { it.status == OrderStatus.DELIVERED }.sumOf { ord ->
        val rate = state.restaurants.firstOrNull { it.id == ord.restaurantId }?.commissionPercent ?: state.settings.defaultCommissionPercent
        ((ord.subtotalPkr * rate) / 100.0).toInt()
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Platform GMV", Formatters.formatPkr(totalGmv), SkarduCrimson, Modifier.weight(1f))
                MetricTile("Commission Rev.", Formatters.formatPkr(commissionRev), SkarduEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Orders", "${state.orders.size}", SkarduNavy, Modifier.weight(1f))
                MetricTile("Restaurants", "${state.restaurants.size}", SkarduText, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Riders", "${state.riders.size}", SkarduAmber, Modifier.weight(1f))
                MetricTile("Customers", "$customersCount", SkarduNavy, Modifier.weight(1f))
            }
        }

        if (pendingRests.isNotEmpty() || pendingRiders.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SkarduGoldContainer), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Action Required: Pending Approvals", style = MaterialTheme.typography.titleMedium)
                        if (pendingRests.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${pendingRests.size} restaurant(s) awaiting review")
                                TextButton(onClick = { onJumpSection(AdminSection.RESTAURANTS) }) { Text("Review") }
                            }
                        }
                        if (pendingRiders.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${pendingRiders.size} rider application(s) awaiting review")
                                TextButton(onClick = { onJumpSection(AdminSection.RIDERS) }) { Text("Review") }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Marketplace Order Volume (GB Cities)", style = MaterialTheme.typography.titleLarge)
                    val cityCounts = state.settings.serviceAreas.map { city ->
                        city.take(4) to state.orders.count { it.deliveryCity.equals(city, true) }.coerceAtLeast(1) * 1200
                    }
                    RevenueBarChart(bars = cityCounts, barColor = SkarduCrimson)
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersSection(state: AppUiState, vm: MainViewModel) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var disputeOrder by remember { mutableStateOf<Order?>(null) }

    val filtered = state.orders.filter { ord ->
        (search.isBlank() || ord.orderNumber.contains(search, true) || ord.restaurantName.contains(search, true) || ord.customerName.contains(search, true)) &&
            (statusFilter == "All" || ord.status.label == statusFilter)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search order #, customer, restaurant") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("All") + OrderStatus.entries.map { it.label }).forEach { st ->
                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { ord ->
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ord.orderNumber} • ${ord.deliveryCity}", style = MaterialTheme.typography.titleMedium)
                            OrderStatusBadge(ord.status)
                        }
                        Text("${ord.restaurantName} -> ${ord.customerName} (${ord.riderName ?: "No rider"})", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(Formatters.formatPkr(ord.totalPkr), style = MaterialTheme.typography.titleSmall, color = SkarduCrimson)
                            TextButton(onClick = { disputeOrder = ord }) { Text("Manage / Dispute") }
                        }
                    }
                }
            }
        }
    }

    disputeOrder?.let { ord ->
        var reason by remember { mutableStateOf("Admin dispute resolution") }
        AlertDialog(
            onDismissRequest = { disputeOrder = null },
            title = { Text("Resolve ${ord.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Resolution Note") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.adminResolveOrderDispute(ord.id, OrderStatus.CANCELLED, reason); disputeOrder = null }, modifier = Modifier.weight(1f)) {
                            Text("Force Cancel")
                        }
                        Button(onClick = { vm.adminResolveOrderDispute(ord.id, OrderStatus.DELIVERED, reason); disputeOrder = null }, modifier = Modifier.weight(1f)) {
                            Text("Mark Delivered")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { disputeOrder = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun AdminRestaurantsSection(state: AppUiState, vm: MainViewModel) {
    var editingCommissionFor by remember { mutableStateOf<Restaurant?>(null) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.restaurants, key = { it.id }) { rest ->
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rest.name, style = MaterialTheme.typography.titleLarge)
                            Text("${rest.city} • ${rest.category} • Comm: ${rest.commissionPercent}%", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                        }
                        ApprovalBadge(rest.approvalStatus)
                    }
                    Text("Doc Ref: ${rest.documentRef} • IBAN: ${rest.bankIban.ifBlank { "N/A" }}", style = MaterialTheme.typography.labelSmall, color = SkarduNavy)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (rest.approvalStatus != ApprovalStatus.APPROVED) {
                            Button(
                                onClick = { vm.adminSetRestaurantStatus(rest.id, ApprovalStatus.APPROVED) },
                                colors = ButtonDefaults.buttonColors(containerColor = SkarduEmerald),
                                modifier = Modifier.weight(1f).testTag("approve_rest_${rest.id}")
                            ) { Text("Approve") }
                        }
                        if (rest.approvalStatus == ApprovalStatus.PENDING) {
                            OutlinedButton(
                                onClick = { vm.adminSetRestaurantStatus(rest.id, ApprovalStatus.REJECTED) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject") }
                        }
                        if (rest.approvalStatus == ApprovalStatus.APPROVED) {
                            OutlinedButton(
                                onClick = { vm.adminSetRestaurantStatus(rest.id, ApprovalStatus.SUSPENDED) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Suspend") }
                        }
                        FilledTonalButton(onClick = { editingCommissionFor = rest }) {
                            Text("Comm %")
                        }
                    }
                }
            }
        }
    }

    editingCommissionFor?.let { rest ->
        var pct by remember { mutableStateOf(rest.commissionPercent.toString()) }
        AlertDialog(
            onDismissRequest = { editingCommissionFor = null },
            title = { Text("Commission for ${rest.name}") },
            text = { OutlinedTextField(value = pct, onValueChange = { pct = it }, label = { Text("Commission %") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    vm.adminUpdateCommission(rest.id, pct.toDoubleOrNull() ?: 15.0)
                    editingCommissionFor = null
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { editingCommissionFor = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminRidersSection(state: AppUiState, vm: MainViewModel) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.riders, key = { it.id }) { rider ->
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rider.fullName, style = MaterialTheme.typography.titleLarge)
                            Text("${rider.city} • ${rider.vehicleType} (${rider.vehicleRegistration})", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                        }
                        ApprovalBadge(rider.approvalStatus)
                    }
                    Text("CNIC: ${rider.cnicNumber} • Deliveries: ${rider.totalDeliveries} • ★ ${rider.rating}", style = MaterialTheme.typography.labelMedium, color = SkarduNavy)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (rider.approvalStatus != ApprovalStatus.APPROVED) {
                            Button(
                                onClick = { vm.adminSetRiderStatus(rider.id, ApprovalStatus.APPROVED) },
                                colors = ButtonDefaults.buttonColors(containerColor = SkarduEmerald),
                                modifier = Modifier.weight(1f).testTag("approve_rider_${rider.id}")
                            ) { Text("Approve") }
                        }
                        if (rider.approvalStatus == ApprovalStatus.PENDING) {
                            OutlinedButton(onClick = { vm.adminSetRiderStatus(rider.id, ApprovalStatus.REJECTED) }, modifier = Modifier.weight(1f)) {
                                Text("Reject")
                            }
                        }
                        if (rider.approvalStatus == ApprovalStatus.APPROVED) {
                            OutlinedButton(onClick = { vm.adminSetRiderStatus(rider.id, ApprovalStatus.SUSPENDED) }, modifier = Modifier.weight(1f)) {
                                Text("Suspend")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCustomersSection(state: AppUiState, vm: MainViewModel) {
    var query by remember { mutableStateOf("") }
    val customers = state.users.filter {
        it.role == UserRole.CUSTOMER && (query.isBlank() || it.fullName.contains(query, true) || it.email.contains(query, true))
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search customers") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(customers, key = { it.id }) { cust ->
                val count = state.orders.count { it.customerId == cust.id }
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(16.dp)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("${cust.email} • ${cust.city} • $count orders", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                        }
                        Switch(checked = cust.isActive, onCheckedChange = { vm.adminToggleUserActive(cust.id, it) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFinanceSection(state: AppUiState, vm: MainViewModel) {
    var showNewCoupon by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Coupons & Promotions (${state.coupons.size})", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { showNewCoupon = true }) { Text("+ Coupon") }
                    }
                    state.coupons.forEach { c ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${c.code} — ${c.title}", style = MaterialTheme.typography.titleSmall)
                                Text("Min: ${Formatters.formatPkr(c.minOrderPkr)} • Value: ${c.discountValue}${if (c.isPercentage) "%" else " PKR"}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                            IconButton(onClick = { vm.adminDeleteCoupon(c.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete coupon")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Restaurant Payouts", style = MaterialTheme.typography.titleLarge)
                    state.restaurants.filter { it.approvalStatus == ApprovalStatus.APPROVED }.forEach { rest ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rest.name, style = MaterialTheme.typography.titleSmall)
                                Text("Commission: ${rest.commissionPercent}% • ${rest.bankName}", style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            }
                            OutlinedButton(onClick = { vm.adminProcessPayout(rest.id, rest.name, 10000) }) {
                                Text("Pay 10k")
                            }
                        }
                    }
                    HorizontalDivider()
                    state.payouts.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${p.restaurantName} (${p.referenceNo})", style = MaterialTheme.typography.bodySmall)
                            Text("${Formatters.formatPkr(p.amountPkr)} • ${p.status}", style = MaterialTheme.typography.labelMedium, color = SkarduEmerald)
                        }
                    }
                }
            }
        }
    }

    if (showNewCoupon) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("15") }
        var minOrd by remember { mutableStateOf("500") }
        AlertDialog(
            onDismissRequest = { showNewCoupon = false },
            title = { Text("Create Promo Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. BALTISTAN15)") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") }, singleLine = true)
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Discount %") }, singleLine = true)
                    OutlinedTextField(value = minOrd, onValueChange = { minOrd = it }, label = { Text("Minimum Order (PKR)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (code.isNotBlank()) {
                        vm.adminSaveCoupon(code, title.ifBlank { "Special Offer" }, true, value.toIntOrNull() ?: 10, minOrd.toIntOrNull() ?: 500, 500)
                        showNewCoupon = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewCoupon = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminReportsSection(state: AppUiState, vm: MainViewModel) {
    var exportedPreview by remember { mutableStateOf<String?>(null) }
    val delivered = state.orders.filter { it.status == OrderStatus.DELIVERED }
    val cancelled = state.orders.filter { it.status == OrderStatus.CANCELLED || it.status == OrderStatus.REJECTED }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Platform Analytics", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { vm.exportCsvReport { exportedPreview = it } }, modifier = Modifier.testTag("admin_export_csv_btn")) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                    }
                    Text("Delivered Orders: ${delivered.size} • Cancelled/Rejected: ${cancelled.size}", style = MaterialTheme.typography.bodyMedium)
                    Text("Active Support Tickets: ${state.supportTickets.count { it.status == "open" }}", style = MaterialTheme.typography.bodyMedium)
                    if (exportedPreview != null) {
                        Surface(color = SkarduSurfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(exportedPreview!!.lines().take(5).joinToString("\n"), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Admin Activity Audit Logs", style = MaterialTheme.typography.titleLarge)
                    if (state.adminLogs.isEmpty()) {
                        Text("No admin actions recorded in this session yet.", color = SkarduTextSecondary)
                    } else {
                        state.adminLogs.take(12).forEach { log ->
                            Column {
                                Text("${log.action} • ${log.targetInfo}", style = MaterialTheme.typography.titleSmall)
                                Text("${log.adminName} • ${Formatters.formatKarachiTime(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsSection(state: AppUiState, vm: MainViewModel, onOpenLanguage: () -> Unit) {
    var platformName by remember(state.settings) { mutableStateOf(state.settings.platformName) }
    var supportPhone by remember(state.settings) { mutableStateOf(state.settings.supportPhone) }
    var defaultComm by remember(state.settings) { mutableStateOf(state.settings.defaultCommissionPercent.toString()) }
    var baseFee by remember(state.settings) { mutableStateOf(state.settings.baseDeliveryFeePkr.toString()) }
    var serviceAreas by remember(state.settings) { mutableStateOf(state.settings.serviceAreas.joinToString(", ")) }
    var announcement by remember(state.settings) { mutableStateOf(state.settings.announcementBanner) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Platform Configuration", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = platformName, onValueChange = { platformName = it }, label = { Text("Platform Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = defaultComm, onValueChange = { defaultComm = it }, label = { Text("Default Comm %") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = baseFee, onValueChange = { baseFee = it }, label = { Text("Base Delivery Fee") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = serviceAreas, onValueChange = { serviceAreas = it }, label = { Text("Service Areas (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("App Announcement Banner") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.adminSavePlatformSettings(
                                state.settings.copy(
                                    platformName = platformName,
                                    supportPhone = supportPhone,
                                    defaultCommissionPercent = defaultComm.toDoubleOrNull() ?: 15.0,
                                    baseDeliveryFeePkr = baseFee.toIntOrNull() ?: 100,
                                    serviceAreas = serviceAreas.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                    announcementBanner = announcement
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Settings") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Support Tickets (${state.supportTickets.size})", style = MaterialTheme.typography.titleLarge)
                    state.supportTickets.forEach { ticket ->
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text("${ticket.subject} (${ticket.userName} • ${ticket.status})", style = MaterialTheme.typography.titleSmall)
                            Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                            if (ticket.status != "resolved") {
                                TextButton(onClick = { vm.adminReplyTicket(ticket.id, "Resolved by Skardu Food Operations", "resolved") }) {
                                    Text("Mark Resolved")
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
                    ListTileRow(Icons.Outlined.Logout, state.strings.logout, { vm.logout() }, tint = SkarduCrimsonDark)
                }
            }
        }
    }
}
