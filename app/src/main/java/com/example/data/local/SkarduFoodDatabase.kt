package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        SavedAddressEntity::class,
        RestaurantEntity::class,
        RestaurantMemberEntity::class,
        FoodItemEntity::class,
        OrderEntity::class,
        OrderStatusEventEntity::class,
        RiderEntity::class,
        CouponEntity::class,
        ReviewEntity::class,
        FavoriteEntity::class,
        NotificationEntity::class,
        RestaurantPayoutEntity::class,
        RiderEarningEntity::class,
        SupportTicketEntity::class,
        PromoBannerEntity::class,
        PlatformSettingsEntity::class,
        AdminActivityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SkarduFoodDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun addressDao(): AddressDao
    abstract fun restaurantDao(): RestaurantDao
    abstract fun restaurantMemberDao(): RestaurantMemberDao
    abstract fun foodItemDao(): FoodItemDao
    abstract fun orderDao(): OrderDao
    abstract fun orderHistoryDao(): OrderHistoryDao
    abstract fun riderDao(): RiderDao
    abstract fun couponDao(): CouponDao
    abstract fun reviewDao(): ReviewDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun notificationDao(): NotificationDao
    abstract fun financeDao(): FinanceDao
    abstract fun supportDao(): SupportDao
    abstract fun platformDao(): PlatformDao

    companion object {
        @Volatile
        private var INSTANCE: SkarduFoodDatabase? = null

        fun getInstance(context: Context): SkarduFoodDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SkarduFoodDatabase::class.java,
                    "skardu_food_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
