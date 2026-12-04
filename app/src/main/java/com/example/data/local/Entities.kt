package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val phone: String,
    val city: String,
    val roleKey: String,
    val isActive: Boolean = true,
    val preferredLanguage: String = "en",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_addresses")
data class SavedAddressEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val label: String,
    val streetAddress: String,
    val city: String,
    val landmark: String,
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean
)

@Entity(tableName = "restaurants")
data class RestaurantEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val category: String,
    val description: String,
    val phone: String,
    val email: String,
    val address: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val openingHours: String,
    val deliveryTimeMins: Int,
    val deliveryFeePkr: Int,
    val minimumOrderPkr: Int,
    val commissionPercent: Double,
    val rating: Double,
    val totalReviews: Int,
    val isOpen: Boolean,
    val isDeliveryAvailable: Boolean,
    val isFeatured: Boolean,
    val approvalStatusKey: String,
    val bankName: String,
    val bankIban: String,
    val documentRef: String,
    val imageResKey: String
)

@Entity(tableName = "restaurant_members")
data class RestaurantMemberEntity(
    @PrimaryKey val id: String,
    val restaurantId: String,
    val userId: String,
    val staffName: String,
    val staffEmail: String,
    val staffRole: String,
    val canManageMenu: Boolean,
    val canManageOrders: Boolean,
    val canViewReports: Boolean,
    val isActive: Boolean
)

@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val restaurantId: String,
    val categoryName: String,
    val name: String,
    val description: String,
    val pricePkr: Int,
    val discountPricePkr: Int?,
    val isAvailable: Boolean,
    val isOutOfStock: Boolean,
    val isBestSeller: Boolean,
    val isRecommended: Boolean,
    val prepTimeMins: Int,
    val imageResKey: String,
    val variantsSerialized: String, // "id|name|delta;..."
    val addonsSerialized: String // "id|name|price;..."
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val restaurantId: String,
    val restaurantName: String,
    val riderId: String?,
    val riderName: String?,
    val statusKey: String,
    val itemsSerialized: String, // JSON array via Moshi or simple pipe-safe encoding
    val subtotalPkr: Int,
    val deliveryFeePkr: Int,
    val discountPkr: Int,
    val taxPkr: Int,
    val totalPkr: Int,
    val couponCode: String?,
    val paymentMethod: String,
    val paymentStatus: String,
    val deliveryAddress: String,
    val deliveryCity: String,
    val deliveryLatitude: Double,
    val deliveryLongitude: Double,
    val deliveryInstructions: String,
    val deliveryPin: String,
    val prepTimeMins: Int,
    val placedAt: Long,
    val deliveredAt: Long?
)

@Entity(tableName = "order_status_history")
data class OrderStatusEventEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val statusKey: String,
    val note: String,
    val timestamp: Long
)

@Entity(tableName = "riders")
data class RiderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val cnicNumber: String,
    val vehicleType: String,
    val vehicleRegistration: String,
    val address: String,
    val city: String,
    val isOnline: Boolean,
    val approvalStatusKey: String,
    val totalDeliveries: Int,
    val rating: Double,
    val currentLat: Double,
    val currentLng: Double,
    val documentRef: String
)

@Entity(tableName = "coupons")
data class CouponEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val isPercentage: Boolean,
    val discountValue: Int,
    val minOrderPkr: Int,
    val maxDiscountPkr: Int,
    val expiresAt: Long,
    val isActive: Boolean
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val customerId: String,
    val customerName: String,
    val restaurantId: String,
    val rating: Int,
    val comment: String,
    val createdAt: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val restaurantId: String
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val targetRoleKey: String,
    val title: String,
    val body: String,
    val type: String,
    val referenceId: String?,
    val isRead: Boolean,
    val createdAt: Long
)

@Entity(tableName = "restaurant_payouts")
data class RestaurantPayoutEntity(
    @PrimaryKey val id: String,
    val restaurantId: String,
    val restaurantName: String,
    val amountPkr: Int,
    val status: String,
    val referenceNo: String,
    val createdAt: Long
)

@Entity(tableName = "rider_earnings")
data class RiderEarningEntity(
    @PrimaryKey val id: String,
    val riderId: String,
    val orderId: String,
    val orderNumber: String,
    val deliveryFeePkr: Int,
    val cashCollectedPkr: Int,
    val payoutStatus: String,
    val createdAt: Long
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val roleKey: String,
    val subject: String,
    val message: String,
    val status: String,
    val adminReply: String,
    val createdAt: Long
)

@Entity(tableName = "promo_banners")
data class PromoBannerEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val promoCode: String,
    val city: String,
    val isActive: Boolean
)

@Entity(tableName = "platform_settings")
data class PlatformSettingsEntity(
    @PrimaryKey val id: String = "singleton",
    val platformName: String,
    val supportPhone: String,
    val supportEmail: String,
    val defaultCommissionPercent: Double,
    val baseDeliveryFeePkr: Int,
    val taxPercent: Double,
    val serviceAreasCsv: String,
    val announcementBanner: String
)

@Entity(tableName = "admin_activity_logs")
data class AdminActivityLogEntity(
    @PrimaryKey val id: String,
    val adminName: String,
    val action: String,
    val targetInfo: String,
    val createdAt: Long
)
