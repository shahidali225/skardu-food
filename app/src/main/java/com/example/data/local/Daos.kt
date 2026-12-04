package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<UserEntity>)
}

@Dao
interface AddressDao {
    @Query("SELECT * FROM saved_addresses WHERE userId = :userId ORDER BY isDefault DESC")
    fun observeForUser(userId: String): Flow<List<SavedAddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(address: SavedAddressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(addresses: List<SavedAddressEntity>)

    @Query("DELETE FROM saved_addresses WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface RestaurantDao {
    @Query("SELECT * FROM restaurants ORDER BY isFeatured DESC, rating DESC")
    fun observeAll(): Flow<List<RestaurantEntity>>

    @Query("SELECT * FROM restaurants WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RestaurantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(restaurant: RestaurantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(restaurants: List<RestaurantEntity>)
}

@Dao
interface RestaurantMemberDao {
    @Query("SELECT * FROM restaurant_members")
    fun observeAll(): Flow<List<RestaurantMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(member: RestaurantMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(members: List<RestaurantMemberEntity>)

    @Query("DELETE FROM restaurant_members WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FoodItemDao {
    @Query("SELECT * FROM food_items ORDER BY isBestSeller DESC, name ASC")
    fun observeAll(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FoodItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FoodItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FoodItemEntity>)

    @Query("DELETE FROM food_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY placedAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(orders: List<OrderEntity>)
}

@Dao
interface OrderHistoryDao {
    @Query("SELECT * FROM order_status_history ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<OrderStatusEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: OrderStatusEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<OrderStatusEventEntity>)
}

@Dao
interface RiderDao {
    @Query("SELECT * FROM riders ORDER BY totalDeliveries DESC")
    fun observeAll(): Flow<List<RiderEntity>>

    @Query("SELECT * FROM riders WHERE userId = :userId LIMIT 1")
    suspend fun getByUserId(userId: String): RiderEntity?

    @Query("SELECT * FROM riders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RiderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rider: RiderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(riders: List<RiderEntity>)
}

@Dao
interface CouponDao {
    @Query("SELECT * FROM coupons ORDER BY expiresAt DESC")
    fun observeAll(): Flow<List<CouponEntity>>

    @Query("SELECT * FROM coupons WHERE UPPER(code) = UPPER(:code) AND isActive = 1 LIMIT 1")
    suspend fun getActiveByCode(code: String): CouponEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(coupon: CouponEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(coupons: List<CouponEntity>)

    @Query("DELETE FROM coupons WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(review: ReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<ReviewEntity>)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE userId = :userId AND restaurantId = :restaurantId")
    suspend fun delete(userId: String, restaurantId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId OR targetRoleKey = :roleKey")
    suspend fun markAllRead(userId: String, roleKey: String)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM restaurant_payouts ORDER BY createdAt DESC")
    fun observePayouts(): Flow<List<RestaurantPayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayout(payout: RestaurantPayoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllPayouts(payouts: List<RestaurantPayoutEntity>)

    @Query("SELECT * FROM rider_earnings ORDER BY createdAt DESC")
    fun observeRiderEarnings(): Flow<List<RiderEarningEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRiderEarning(earning: RiderEarningEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllRiderEarnings(earnings: List<RiderEarningEntity>)
}

@Dao
interface SupportDao {
    @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(ticket: SupportTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tickets: List<SupportTicketEntity>)
}

@Dao
interface PlatformDao {
    @Query("SELECT * FROM promo_banners")
    fun observeBanners(): Flow<List<PromoBannerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBanner(banner: PromoBannerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllBanners(banners: List<PromoBannerEntity>)

    @Query("DELETE FROM promo_banners WHERE id = :id")
    suspend fun deleteBanner(id: String)

    @Query("SELECT * FROM platform_settings WHERE id = 'singleton' LIMIT 1")
    fun observeSettings(): Flow<PlatformSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: PlatformSettingsEntity)

    @Query("SELECT * FROM admin_activity_logs ORDER BY createdAt DESC")
    fun observeAdminLogs(): Flow<List<AdminActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminLog(log: AdminActivityLogEntity)
}
