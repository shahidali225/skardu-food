package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.AppLanguage
import com.example.core.Formatters
import com.example.data.model.*
import com.example.ui.theme.*

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> SkarduGoldContainer to SkarduText
        OrderStatus.CONFIRMED, OrderStatus.PREPARING -> SkarduNavyContainer to SkarduNavy
        OrderStatus.READY_FOR_PICKUP, OrderStatus.RIDER_ASSIGNED -> SkarduAmberContainer to SkarduAmber
        OrderStatus.PICKED_UP, OrderStatus.ON_THE_WAY -> SkarduCrimsonContainer to SkarduCrimson
        OrderStatus.DELIVERED -> SkarduEmeraldContainer to SkarduEmerald
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> Color(0xFFFDE8E8) to SkarduCrimsonDark
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun ApprovalBadge(status: ApprovalStatus) {
    val (bg, fg) = when (status) {
        ApprovalStatus.APPROVED -> SkarduEmeraldContainer to SkarduEmerald
        ApprovalStatus.PENDING -> SkarduGoldContainer to SkarduText
        ApprovalStatus.REJECTED, ApprovalStatus.SUSPENDED -> SkarduCrimsonContainer to SkarduCrimsonDark
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun OrderTimelineStepper(currentStatus: OrderStatus, history: List<OrderStatusEvent>) {
    val stages = listOf(
        OrderStatus.PENDING to "Order Placed",
        OrderStatus.CONFIRMED to "Confirmed by Kitchen",
        OrderStatus.PREPARING to "Preparing Food",
        OrderStatus.READY_FOR_PICKUP to "Ready for Pickup",
        OrderStatus.RIDER_ASSIGNED to "Rider Assigned",
        OrderStatus.PICKED_UP to "Picked Up",
        OrderStatus.ON_THE_WAY to "On the Way",
        OrderStatus.DELIVERED to "Delivered"
    )

    if (currentStatus == OrderStatus.CANCELLED || currentStatus == OrderStatus.REJECTED) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SkarduCrimsonContainer),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Cancel, contentDescription = "Cancelled", tint = SkarduCrimsonDark)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Order ${currentStatus.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SkarduCrimsonDark
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        stages.forEach { (stage, label) ->
            val reached = currentStatus.stepIndex >= stage.stepIndex
            val isCurrent = currentStatus == stage
            val matchingEvent = history.lastOrNull { it.status == stage }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (reached) SkarduCrimson else SkarduSurfaceVariant)
                ) {
                    Icon(
                        imageVector = if (reached) Icons.Filled.Check else Icons.Outlined.Circle,
                        contentDescription = label,
                        tint = if (reached) SkarduWhite else SkarduTextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else if (reached) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (reached) SkarduText else SkarduTextSecondary
                    )
                    if (matchingEvent != null) {
                        Text(
                            text = "${Formatters.formatKarachiTime(matchingEvent.timestamp)} • ${matchingEvent.note}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkarduTextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive OpenStreetMap + Leaflet map rendered via WebView with a native Compose
 * fallback backdrop so it stays useful both online and offline.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OpenStreetMapCard(
    centerLat: Double,
    centerLng: Double,
    markerTitle: String,
    secondaryLat: Double? = null,
    secondaryLng: Double? = null,
    secondaryTitle: String? = null,
    interactivePinPick: Boolean = false,
    onPinPicked: ((Double, Double) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var pickedCoords by remember(centerLat, centerLng) { mutableStateOf(centerLat to centerLng) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, SkarduOutline, RoundedCornerShape(16.dp))
            .background(Color(0xFFEAF2F8))
    ) {
        // Offline-friendly vector mountain grid behind WebView
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36f
            for (x in 0..size.width.toInt() step step.toInt()) {
                drawLine(Color(0xFFD5E3EE), Offset(x.toFloat(), 0f), Offset(x.toFloat(), size.height), 1f)
            }
            for (y in 0..size.height.toInt() step step.toInt()) {
                drawLine(Color(0xFFD5E3EE), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), 1f)
            }
            val river = Path().apply {
                moveTo(0f, size.height * 0.65f)
                cubicTo(size.width * 0.3f, size.height * 0.45f, size.width * 0.7f, size.height * 0.75f, size.width, size.height * 0.5f)
            }
            drawPath(river, Color(0xFF9ECAE1), style = Stroke(width = 10f))
        }

        val leafletHtml = remember(centerLat, centerLng, secondaryLat, secondaryLng, markerTitle) {
            val secondJs = if (secondaryLat != null && secondaryLng != null) {
                """
                var m2 = L.marker([$secondaryLat, $secondaryLng]).addTo(map).bindPopup('${(secondaryTitle ?: "Destination").replace("'", "")}');
                L.polyline([[$centerLat, $centerLng], [$secondaryLat, $secondaryLng]], {color: '#E63946', weight: 4, dashArray: '6,6'}).addTo(map);
                map.fitBounds([[$centerLat, $centerLng], [$secondaryLat, $secondaryLng]], {padding: [28, 28]});
                """.trimIndent()
            } else ""
            val pickJs = if (interactivePinPick) {
                """
                map.on('click', function(e) {
                  m1.setLatLng(e.latlng);
                  if (window.AndroidMapBridge) {
                    window.AndroidMapBridge.onPinSelected(e.latlng.lat, e.latlng.lng);
                  }
                });
                """.trimIndent()
            } else ""

            """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
              <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
              <style>html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#EAF2F8; }</style>
            </head>
            <body>
              <div id="map"></div>
              <script>
                var map = L.map('map', { zoomControl: true }).setView([$centerLat, $centerLng], 14);
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                  maxZoom: 19,
                  attribution: '© OpenStreetMap'
                }).addTo(map);
                var m1 = L.marker([$centerLat, $centerLng]).addTo(map).bindPopup('${markerTitle.replace("'", "")}').openPopup();
                $secondJs
                $pickJs
              </script>
            </body>
            </html>
            """.trimIndent()
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onPinSelected(lat: Double, lng: Double) {
                            pickedCoords = lat to lng
                            onPinPicked?.invoke(lat, lng)
                        }
                    }, "AndroidMapBridge")
                    loadDataWithBaseURL("https://openstreetmap.org", leafletHtml, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                webView.loadDataWithBaseURL("https://openstreetmap.org", leafletHtml, "text/html", "UTF-8", null)
            },
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            color = SkarduWhite.copy(alpha = 0.92f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SkarduCrimson, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (interactivePinPick) {
                        "Tap map pin: ${"%.4f".format(pickedCoords.first)}, ${"%.4f".format(pickedCoords.second)}"
                    } else {
                        "$markerTitle (${"%.4f".format(centerLat)}, ${"%.4f".format(centerLng)})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SkarduText
                )
            }
        }
    }
}

@Composable
fun RevenueBarChart(
    bars: List<Pair<String, Int>>,
    barColor: Color = SkarduCrimson,
    modifier: Modifier = Modifier
) {
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            if (bars.isEmpty()) return@Canvas
            val slotWidth = size.width / bars.size
            val barWidth = (slotWidth * 0.55f).coerceAtMost(48f)
            bars.forEachIndexed { idx, (_, value) ->
                val ratio = value.toFloat() / maxVal.toFloat()
                val barHeight = (size.height - 16f) * ratio.coerceIn(0.05f, 1f)
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            bars.forEach { (label, value) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                    Text(
                        if (value >= 1000) "${value / 1000}k" else value.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SkarduText
                    )
                }
            }
        }
    }
}

@Composable
fun LanguagePickerDialog(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Language / زبان") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppLanguage.entries.forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(lang); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = lang == current, onClick = { onSelect(lang); onDismiss() })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(lang.displayName, style = MaterialTheme.typography.titleMedium)
                            if (lang.isRtl) {
                                Text("RTL Layout Enabled", style = MaterialTheme.typography.labelSmall, color = SkarduCrimson)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
            }
        },
        text = {
            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No notifications yet.", color = SkarduTextSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.isRead) SkarduBackground else SkarduCrimsonContainer.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMarkRead(notif.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    if (!notif.isRead) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SkarduCrimson))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = SkarduTextSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text(Formatters.formatKarachiTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = SkarduTextSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_notifications_btn")) { Text("Done") }
        }
    )
}

@Composable
fun SupportTicketDialog(
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Skardu Food Support") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Describe your issue") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subject.isNotBlank() && message.isNotBlank()) {
                        onSubmit(subject, message)
                        onDismiss()
                    }
                }
            ) { Text("Send Ticket") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
