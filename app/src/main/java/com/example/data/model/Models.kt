package com.example.data.model

import com.example.R

enum class UserRole(val key: String, val label: String) {
    CUSTOMER("customer", "Customer"),
    RESTAURANT("restaurant", "Restaurant"),
    RIDER("rider", "Delivery Rider"),
    ADMIN("admin", "Super Admin");

    companion object {
        fun fromKey(key: String): UserRole =
            entries.firstOrNull { it.key == key } ?: CUSTOMER
    }
}

enum class ApprovalStatus(val key: String, val label: String) {
    PENDING("pending", "Pending Approval"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected"),
    SUSPENDED("suspended", "Suspended");

    companion object {
        fun fromKey(key: String): ApprovalStatus =
            entries.firstOrNull { it.key == key } ?: PENDING
    }
}

enum class OrderStatus(val key: String, val label: String, val stepIndex: Int) {
    PENDING("pending", "Pending", 0),
    CONFIRMED("confirmed", "Confirmed", 1),
    PREPARING("preparing", "Preparing", 2),
    READY_FOR_PICKUP("ready_for_pickup", "Ready for Pickup", 3),
    RIDER_ASSIGNED("rider_assigned", "Rider Assigned", 4),
    PICKED_UP("picked_up", "Picked Up", 5),
    ON_THE_WAY("on_the_way", "On the Way", 6),
    DELIVERED("delivered", "Delivered", 7),
    REJECTED("rejected", "Rejected", -1),
    CANCELLED("cancelled", "Cancelled", -1);

    companion object {
        fun fromKey(key: String): OrderStatus =
            entries.firstOrNull { it.key == key } ?: PENDING
    }
}

enum class DeliveryStep(val key: String, val label: String) {
    ACCEPTED("accepted", "Accepted"),
    ARRIVED_RESTAURANT("arrived_restaurant", "Arrived at Restaurant"),
    PICKED_UP("picked_up", "Order Picked Up"),
    ON_THE_WAY("on_the_way", "On the Way"),
    ARRIVED_CUSTOMER("arrived_customer", "Arrived at Customer"),
    DELIVERED("delivered", "Delivered")
}

data class UserProfile(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val city: String,
    val role: UserRole,
    val isActive: Boolean = true,
    val preferredLanguage: String = "en",
    val createdAt: Long = System.currentTimeMillis()
)

data class SavedAddress(
    val id: String,
    val userId: String,
    val label: String,
    val streetAddress: String,
    val city: String,
    val landmark: String,
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean
)

data class Restaurant(
    val id: String,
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
    val approvalStatus: ApprovalStatus,
    val bankName: String = "",
    val bankIban: String = "",
    val documentRef: String = "",
    val imageResKey: String = "karahi"
)

data class RestaurantMember(
    val id: String,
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

data class FoodVariant(
    val id: String,
    val name: String,
    val priceDeltaPkr: Int
)

data class FoodAddon(
    val id: String,
    val name: String,
    val pricePkr: Int
)

data class FoodItem(
    val id: String,
    val restaurantId: String,
    val categoryName: String,
    val name: String,
    val description: String,
    val pricePkr: Int,
    val discountPricePkr: Int? = null,
    val isAvailable: Boolean = true,
    val isOutOfStock: Boolean = false,
    val isBestSeller: Boolean = false,
    val isRecommended: Boolean = false,
    val prepTimeMins: Int = 20,
    val imageResKey: String = "karahi",
    val variants: List<FoodVariant> = emptyList(),
    val addons: List<FoodAddon> = emptyList()
) {
    val effectivePricePkr: Int get() = discountPricePkr ?: pricePkr
}

data class CartEntry(
    val id: String,
    val restaurantId: String,
    val restaurantName: String,
    val foodItem: FoodItem,
    val selectedVariant: FoodVariant?,
    val selectedAddons: List<FoodAddon>,
    val quantity: Int,
    val specialNote: String
) {
    val unitPricePkr: Int
        get() = foodItem.effectivePricePkr + (selectedVariant?.priceDeltaPkr ?: 0) + selectedAddons.sumOf { it.pricePkr }
    val lineTotalPkr: Int get() = unitPricePkr * quantity
}

data class OrderItemLine(
    val id: String,
    val foodItemId: String,
    val itemName: String,
    val variantName: String?,
    val addonNames: List<String>,
    val unitPricePkr: Int,
    val quantity: Int,
    val lineTotalPkr: Int,
    val specialNote: String
)

data class OrderStatusEvent(
    val id: String,
    val orderId: String,
    val status: OrderStatus,
    val note: String,
    val timestamp: Long
)

data class Order(
    val id: String,
    val orderNumber: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val restaurantId: String,
    val restaurantName: String,
    val riderId: String? = null,
    val riderName: String? = null,
    val status: OrderStatus,
    val items: List<OrderItemLine>,
    val subtotalPkr: Int,
    val deliveryFeePkr: Int,
    val discountPkr: Int,
    val taxPkr: Int,
    val totalPkr: Int,
    val couponCode: String? = null,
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
    val deliveredAt: Long? = null
)

data class RiderProfile(
    val id: String,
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
    val approvalStatus: ApprovalStatus,
    val totalDeliveries: Int,
    val rating: Double,
    val currentLat: Double,
    val currentLng: Double,
    val documentRef: String = ""
)

data class Coupon(
    val id: String,
    val code: String,
    val title: String,
    val isPercentage: Boolean,
    val discountValue: Int,
    val minOrderPkr: Int,
    val maxDiscountPkr: Int,
    val expiresAt: Long,
    val isActive: Boolean
)

data class Review(
    val id: String,
    val orderId: String,
    val customerId: String,
    val customerName: String,
    val restaurantId: String,
    val rating: Int,
    val comment: String,
    val createdAt: Long
)

data class AppNotification(
    val id: String,
    val userId: String,
    val targetRole: UserRole,
    val title: String,
    val body: String,
    val type: String,
    val referenceId: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class RestaurantPayout(
    val id: String,
    val restaurantId: String,
    val restaurantName: String,
    val amountPkr: Int,
    val status: String,
    val referenceNo: String,
    val createdAt: Long
)

data class RiderEarning(
    val id: String,
    val riderId: String,
    val orderId: String,
    val orderNumber: String,
    val deliveryFeePkr: Int,
    val cashCollectedPkr: Int,
    val payoutStatus: String,
    val createdAt: Long
)

data class SupportTicket(
    val id: String,
    val userId: String,
    val userName: String,
    val role: UserRole,
    val subject: String,
    val message: String,
    val status: String,
    val adminReply: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class PromoBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val promoCode: String,
    val city: String,
    val isActive: Boolean
)

data class PlatformSettings(
    val platformName: String = "Skardu Food",
    val supportPhone: String = "+92 5815 450100",
    val supportEmail: String = "support@skardufood.pk",
    val defaultCommissionPercent: Double = 15.0,
    val baseDeliveryFeePkr: Int = 100,
    val taxPercent: Double = 0.0,
    val serviceAreas: List<String> = listOf("Skardu", "Gilgit", "Hunza", "Nagar", "Ghizer", "Astore", "Diamer"),
    val announcementBanner: String = "Free delivery in Skardu Town on orders above PKR 1,500 with code KARAKORAM!"
)

data class AdminActivityLog(
    val id: String,
    val adminName: String,
    val action: String,
    val targetInfo: String,
    val createdAt: Long = System.currentTimeMillis()
)

object FoodArtwork {
    val allCategories = listOf(
        "All", "Pizza", "Burgers", "Fast Food", "Pakistani Food", "Chinese Food",
        "BBQ", "Biryani", "Desi Food", "Breakfast", "Desserts", "Beverages", "Other"
    )

    fun drawableForKey(key: String): Int = when (key.lowercase()) {
        "hero" -> R.drawable.img_hero_skardu
        "burger", "pizza", "fast" -> R.drawable.img_food_burger_pizza
        "momos", "chai", "dessert", "breakfast", "chinese" -> R.drawable.img_food_momos_chai
        else -> R.drawable.img_food_karahi_biryani
    }
}
