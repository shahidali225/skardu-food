package com.example.ui.customer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.core.GbRegions
import com.example.data.model.*
import com.example.ui.components.OpenStreetMapCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderTimelineStepper
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.viewmodel.AppUiState
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun RestaurantDetailScreen(
    restaurant: Restaurant,
    foodItems: List<FoodItem>,
    reviews: List<Review>,
    isFavorite: Boolean,
    cartCount: Int,
    cartSubtotal: Int,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectFood: (FoodItem) -> Unit,
    onOpenCart: () -> Unit
) {
    val grouped = remember(foodItems) { foodItems.groupBy { it.categoryName } }

    Box(modifier = Modifier.fillMaxSize().background(SkarduBackground)) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    Image(
                        painter = painterResource(FoodArtwork.drawableForKey(restaurant.imageResKey)),
                        contentDescription = restaurant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilledTonalIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        FilledTonalIconButton(onClick = onToggleFavorite) {
                            Icon(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = SkarduCrimson
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(restaurant.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                            StatusPill(
                                text = "★ ${restaurant.rating} (${restaurant.totalReviews})",
                                containerColor = SkarduEmeraldContainer,
                                contentColor = SkarduEmerald
                            )
                        }
                        Text(restaurant.description, style = MaterialTheme.typography.bodyMedium, color = SkarduTextSecondary)
                        Text("${restaurant.address}, ${restaurant.city}", style = MaterialTheme.typography.labelMedium, color = SkarduNavy)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery: ${restaurant.deliveryTimeMins}m", style = MaterialTheme.typography.labelMedium)
                            Text("Fee: ${Formatters.formatPkr(restaurant.deliveryFeePkr)}", style = MaterialTheme.typography.labelMedium)
                            Text("Min: ${Formatters.formatPkr(restaurant.minimumOrderPkr)}", style = MaterialTheme.typography.labelMedium)
                        }
                        Text("Hours: ${restaurant.openingHours}", style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                    }
                }
            }

            grouped.forEach { (category, dishes) ->
                item {
                    Text(
                        category,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                items(dishes, key = { it.id }) { dish ->
                    val available = dish.isAvailable && !dish.isOutOfStock
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable(enabled = available) { onSelectFood(dish) }
                            .testTag("menu_item_${dish.id}")
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(FoodArtwork.drawableForKey(dish.imageResKey)),
                                contentDescription = dish.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(dish.name, style = MaterialTheme.typography.titleMedium)
                                Text(dish.description, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary, maxLines = 2)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(Formatters.formatPkr(dish.effectivePricePkr), style = MaterialTheme.typography.titleSmall, color = SkarduCrimson)
                                    if (!available) {
                                        StatusPill("Out of stock", SkarduCrimsonContainer, SkarduCrimsonDark)
                                    }
                                }
                            }
                            if (available) {
                                FilledIconButton(
                                    onClick = { onSelectFood(dish) },
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = SkarduCrimson)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add ${dish.name}", tint = SkarduWhite)
                                }
                            }
                        }
                    }
                }
            }

            if (reviews.isNotEmpty()) {
                item {
                    Text("Customer Reviews", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 16.dp))
                }
                items(reviews, key = { it.id }) { rev ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SkarduWhite),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(rev.customerName, style = MaterialTheme.typography.titleSmall)
                                Text("${rev.rating}★", color = SkarduGold, fontWeight = FontWeight.Bold)
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                        }
                    }
                }
            }
        }

        if (cartCount > 0) {
            Button(
                onClick = onOpenCart,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_open_cart_btn")
            ) {
                Text("View Cart ($cartCount) • ${Formatters.formatPkr(cartSubtotal)}")
            }
        }
    }
}

@Composable
fun FoodCustomizationDialog(
    foodItem: FoodItem,
    onDismiss: () -> Unit,
    onAddToCart: (FoodVariant?, List<FoodAddon>, Int, String) -> Unit
) {
    var selectedVariant by remember { mutableStateOf(foodItem.variants.firstOrNull()) }
    var selectedAddonIds by remember { mutableStateOf(setOf<String>()) }
    var quantity by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }

    val selectedAddons = foodItem.addons.filter { it.id in selectedAddonIds }
    val unitPrice = foodItem.effectivePricePkr + (selectedVariant?.priceDeltaPkr ?: 0) + selectedAddons.sumOf { it.pricePkr }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(foodItem.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(foodItem.description, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)

                if (foodItem.variants.isNotEmpty()) {
                    Text("Choose Portion / Size", style = MaterialTheme.typography.titleSmall)
                    foodItem.variants.forEach { variant ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selectedVariant = variant },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedVariant?.id == variant.id, onClick = { selectedVariant = variant })
                            Text(variant.name, modifier = Modifier.weight(1f))
                            Text(if (variant.priceDeltaPkr == 0) "Base" else "+${Formatters.formatPkr(variant.priceDeltaPkr)}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (foodItem.addons.isNotEmpty()) {
                    Text("Optional Add-ons", style = MaterialTheme.typography.titleSmall)
                    foodItem.addons.forEach { addon ->
                        val checked = addon.id in selectedAddonIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAddonIds = if (checked) selectedAddonIds - addon.id else selectedAddonIds + addon.id
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = {
                                selectedAddonIds = if (checked) selectedAddonIds - addon.id else selectedAddonIds + addon.id
                            })
                            Text(addon.name, modifier = Modifier.weight(1f))
                            Text("+${Formatters.formatPkr(addon.pricePkr)}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Special instructions (spice level, etc.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quantity", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                        }
                        Text("$quantity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp))
                        FilledTonalIconButton(onClick = { quantity++ }) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddToCart(selectedVariant, selectedAddons, quantity, note) },
                modifier = Modifier.testTag("confirm_add_to_cart_btn")
            ) {
                Text("Add • ${Formatters.formatPkr(unitPrice * quantity)}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CartAndCheckoutScreen(
    state: AppUiState,
    vm: MainViewModel,
    onBack: () -> Unit,
    onOrderPlaced: (Order) -> Unit
) {
    val restaurant = state.restaurants.firstOrNull { it.id == state.cartRestaurantId }
    val defaultAddr = state.addresses.firstOrNull { it.isDefault } ?: state.addresses.firstOrNull()
    val cityCenter = GbRegions.cityCenters[state.selectedCity] ?: GbRegions.cityCenters.getValue("Skardu")

    var deliveryAddress by remember(defaultAddr) {
        mutableStateOf(defaultAddr?.streetAddress ?: "Main Bazaar, ${state.selectedCity}")
    }
    var contactPhone by remember(state.currentUser) {
        mutableStateOf(state.currentUser?.phone ?: "")
    }
    var instructions by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Cash on Delivery") }
    var pinLat by remember { mutableDoubleStateOf(defaultAddr?.latitude ?: state.deviceGps?.latitude ?: cityCenter.latitude) }
    var pinLng by remember { mutableDoubleStateOf(defaultAddr?.longitude ?: state.deviceGps?.longitude ?: cityCenter.longitude) }

    var couponInput by remember { mutableStateOf("") }
    var appliedCouponCode by remember { mutableStateOf<String?>(null) }
    var discountPkr by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val subtotal = state.cartSubtotalPkr
    val deliveryFee = restaurant?.deliveryFeePkr ?: state.settings.baseDeliveryFeePkr
    val tax = ((subtotal * state.settings.taxPercent) / 100.0).toInt()
    val total = (subtotal + deliveryFee + tax - discountPkr).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize().background(SkarduBackground)) {
        Surface(color = SkarduWhite, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Text(state.strings.checkout, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (state.cart.isNotEmpty()) {
                    TextButton(onClick = { vm.clearCart() }) { Text("Clear") }
                }
            }
        }

        if (state.cart.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Your cart is empty.", color = SkarduTextSecondary)
            }
            return
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(restaurant?.name ?: "Order Items", style = MaterialTheme.typography.titleLarge)
                        state.cart.forEach { entry ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.foodItem.name, style = MaterialTheme.typography.titleSmall)
                                    val sub = listOfNotNull(entry.selectedVariant?.name, entry.selectedAddons.joinToString { it.name }.ifBlank { null }).joinToString(" • ")
                                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                                    Text(Formatters.formatPkr(entry.lineTotalPkr), style = MaterialTheme.typography.labelLarge, color = SkarduCrimson)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { vm.updateCartQuantity(entry.id, -1) }) {
                                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Decrease")
                                    }
                                    Text("${entry.quantity}", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { vm.updateCartQuantity(entry.id, +1) }) {
                                        Icon(Icons.Filled.AddCircleOutline, contentDescription = "Increase")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Delivery Location (OpenStreetMap Pin)", style = MaterialTheme.typography.titleMedium)
                        OpenStreetMapCard(
                            centerLat = pinLat,
                            centerLng = pinLng,
                            markerTitle = "Delivery Pin",
                            interactivePinPick = true,
                            onPinPicked = { la, ln -> pinLat = la; pinLng = ln }
                        )
                        OutlinedTextField(value = deliveryAddress, onValueChange = { deliveryAddress = it }, label = { Text("Delivery Street Address") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Contact Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Delivery Instructions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = SkarduWhite), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Promo Code & Payment", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = couponInput,
                                onValueChange = { couponInput = it },
                                label = { Text("Promo code (e.g. KARAKORAM)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                scope.launch {
                                    vm.previewCoupon(couponInput, subtotal)
                                        .onSuccess { (c, d) ->
                                            appliedCouponCode = c.code
                                            discountPkr = d
                                            vm.showToast("Applied ${c.code}: -${Formatters.formatPkr(d)}")
                                        }
                                        .onFailure {
                                            appliedCouponCode = null
                                            discountPkr = 0
                                            vm.showToast(it.message ?: "Invalid coupon")
                                        }
                                }
                            }) { Text("Apply") }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Cash on Delivery", "Online Pay (Ready)").forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider()
                        SummaryRow(state.strings.subtotal, Formatters.formatPkr(subtotal))
                        SummaryRow(state.strings.deliveryFee, Formatters.formatPkr(deliveryFee))
                        if (discountPkr > 0) SummaryRow(state.strings.discount, "-${Formatters.formatPkr(discountPkr)}", SkarduEmerald)
                        SummaryRow(state.strings.total, Formatters.formatPkr(total), SkarduCrimson, bold = true)
                    }
                }
            }
        }

        Surface(color = SkarduWhite, shadowElevation = 6.dp) {
            Button(
                onClick = {
                    vm.placeOrder(
                        address = deliveryAddress,
                        city = state.selectedCity,
                        lat = pinLat,
                        lng = pinLng,
                        phone = contactPhone,
                        instructions = instructions,
                        paymentMethod = paymentMethod,
                        couponCode = appliedCouponCode,
                        onSuccess = onOrderPlaced
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(54.dp)
                    .testTag("place_order_btn")
            ) {
                Text("${state.strings.placeOrder} • ${Formatters.formatPkr(total)}", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = SkarduText,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
fun OrderLiveTrackingDialog(
    order: Order,
    restaurant: Restaurant?,
    rider: RiderProfile?,
    history: List<OrderStatusEvent>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Order ${order.orderNumber}", style = MaterialTheme.typography.titleLarge)
                OrderStatusBadge(order.status)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val originLat = rider?.currentLat ?: restaurant?.latitude ?: 35.2971
                val originLng = rider?.currentLng ?: restaurant?.longitude ?: 75.6333
                OpenStreetMapCard(
                    centerLat = originLat,
                    centerLng = originLng,
                    markerTitle = rider?.fullName ?: order.restaurantName,
                    secondaryLat = order.deliveryLatitude,
                    secondaryLng = order.deliveryLongitude,
                    secondaryTitle = order.deliveryAddress
                )

                Surface(color = SkarduNavyContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rider: ${order.riderName ?: "Assigning soon"}", style = MaterialTheme.typography.labelLarge, color = SkarduNavy)
                        Text("PIN: ${order.deliveryPin}", style = MaterialTheme.typography.labelLarge, color = SkarduCrimson)
                    }
                }

                OrderTimelineStepper(currentStatus = order.status, history = history)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.testTag("close_tracking_btn")) { Text("Close") }
        }
    )
}
