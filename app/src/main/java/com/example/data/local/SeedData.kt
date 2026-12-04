package com.example.data.local

import com.example.data.model.ApprovalStatus
import com.example.data.model.OrderStatus
import com.example.data.model.UserRole
import java.security.MessageDigest

object SeedData {
    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun populateIfEmpty(db: SkarduFoodDatabase) {
        val existing = db.restaurantDao()
        if (db.userDao().getById("usr_cust_1") != null) return

        val now = System.currentTimeMillis()
        val demoPass = sha256("skardu2026")

        // Users (note: no public admin password is displayed in UI)
        db.userDao().upsertAll(
            listOf(
                UserEntity("usr_cust_1", "Amina Balti", "amina@skardufood.pk", demoPass, "03455123456", "Skardu", UserRole.CUSTOMER.key, true, "en", now - 86400_000L * 14),
                UserEntity("usr_cust_2", "Karim Hunzai", "karim@skardufood.pk", demoPass, "03125987654", "Hunza", UserRole.CUSTOMER.key, true, "en", now - 86400_000L * 10),
                UserEntity("usr_rest_1", "Tariq Hussain", "owner@k2kitchen.pk", demoPass, "03445221100", "Skardu", UserRole.RESTAURANT.key, true, "en", now - 86400_000L * 30),
                UserEntity("usr_rest_2", "Salman Gilgiti", "owner@silkroute.pk", demoPass, "03335443322", "Gilgit", UserRole.RESTAURANT.key, true, "en", now - 86400_000L * 25),
                UserEntity("usr_rider_1", "Zafar Ali", "rider@skardufood.pk", demoPass, "03465667788", "Skardu", UserRole.RIDER.key, true, "en", now - 86400_000L * 20),
                UserEntity("usr_rider_2", "Nadeem Khan", "nadeem.rider@skardufood.pk", demoPass, "03155889900", "Gilgit", UserRole.RIDER.key, true, "en", now - 86400_000L * 18),
                UserEntity("usr_admin_1", "Platform Operations", "ops-internal@skardufood.pk", sha256("internal-sandbox-only"), "03005000001", "Skardu", UserRole.ADMIN.key, true, "en", now - 86400_000L * 60)
            )
        )

        db.addressDao().upsertAll(
            listOf(
                SavedAddressEntity("addr_1", "usr_cust_1", "Home", "House 14, Alamdar Chowk, Skardu", "Skardu", "Near Yadgar Monument", 35.2982, 75.6358, true),
                SavedAddressEntity("addr_2", "usr_cust_1", "Office", "College Road, Satpara Bazaar, Skardu", "Skardu", "Opposite Baltistan Bakery", 35.2918, 75.6311, false)
            )
        )

        db.restaurantDao().upsertAll(
            listOf(
                RestaurantEntity(
                    id = "rest_1",
                    ownerId = "usr_rest_1",
                    name = "K2 Balti Kitchen",
                    category = "Pakistani Food",
                    description = "Signature Skardu Mutton Karahi, Balti Mamtu, and authentic copper-handi Biryani overlooking the Indus.",
                    phone = "03445221100",
                    email = "owner@k2kitchen.pk",
                    address = "Hussaini Chowk, Main Bazaar, Skardu",
                    city = "Skardu",
                    latitude = 35.2974,
                    longitude = 75.6335,
                    openingHours = "09:00 - 23:30",
                    deliveryTimeMins = 28,
                    deliveryFeePkr = 100,
                    minimumOrderPkr = 400,
                    commissionPercent = 15.0,
                    rating = 4.9,
                    totalReviews = 342,
                    isOpen = true,
                    isDeliveryAvailable = true,
                    isFeatured = true,
                    approvalStatusKey = ApprovalStatus.APPROVED.key,
                    bankName = "Bank Alfalah Skardu",
                    bankIban = "PK36ALFH0012001004521001",
                    documentRef = "GB-FBR-88210",
                    imageResKey = "karahi"
                ),
                RestaurantEntity(
                    id = "rest_2",
                    ownerId = "usr_rest_1",
                    name = "Shangrila Grill & Burgers",
                    category = "Burgers",
                    description = "Char-grilled mountain beef burgers, wood-fired pizzas, and crispy loaded fries in Skardu.",
                    phone = "03445221101",
                    email = "shangrila@k2kitchen.pk",
                    address = "Airport Road, Skardu",
                    city = "Skardu",
                    latitude = 35.3025,
                    longitude = 75.6215,
                    openingHours = "11:00 - 00:00",
                    deliveryTimeMins = 25,
                    deliveryFeePkr = 120,
                    minimumOrderPkr = 500,
                    commissionPercent = 15.0,
                    rating = 4.7,
                    totalReviews = 215,
                    isOpen = true,
                    isDeliveryAvailable = true,
                    isFeatured = true,
                    approvalStatusKey = ApprovalStatus.APPROVED.key,
                    bankName = "HBL Skardu",
                    bankIban = "PK18HABB0009123456789012",
                    documentRef = "GB-FBR-88211",
                    imageResKey = "burger"
                ),
                RestaurantEntity(
                    id = "rest_3",
                    ownerId = "usr_rest_2",
                    name = "Hunza Apricot & Mamtu House",
                    category = "Chinese Food",
                    description = "Hand-folded Himalayan Mamtu dumplings, apricot tarts, Chapshuro, and Kashmiri Pink Noon Chai.",
                    phone = "03335443322",
                    email = "owner@silkroute.pk",
                    address = "Karimabad Bazar, Hunza",
                    city = "Hunza",
                    latitude = 36.3167,
                    longitude = 74.6500,
                    openingHours = "08:00 - 22:00",
                    deliveryTimeMins = 32,
                    deliveryFeePkr = 90,
                    minimumOrderPkr = 350,
                    commissionPercent = 12.0,
                    rating = 4.9,
                    totalReviews = 189,
                    isOpen = true,
                    isDeliveryAvailable = true,
                    isFeatured = true,
                    approvalStatusKey = ApprovalStatus.APPROVED.key,
                    bankName = "Meezan Bank Gilgit",
                    bankIban = "PK44MEZN0004010012398765",
                    documentRef = "GB-FBR-91024",
                    imageResKey = "momos"
                ),
                RestaurantEntity(
                    id = "rest_4",
                    ownerId = "usr_rest_2",
                    name = "Nanga Parbat BBQ & Biryani",
                    category = "BBQ",
                    description = "Smoky Seekh Kebabs, Chicken Tikka, Sindhi Biryani, and fresh Roghni Naan in Gilgit.",
                    phone = "03335443399",
                    email = "gilgit@silkroute.pk",
                    address = "River View Road, Jutial, Gilgit",
                    city = "Gilgit",
                    latitude = 35.9189,
                    longitude = 74.3105,
                    openingHours = "12:00 - 23:30",
                    deliveryTimeMins = 30,
                    deliveryFeePkr = 110,
                    minimumOrderPkr = 450,
                    commissionPercent = 15.0,
                    rating = 4.6,
                    totalReviews = 164,
                    isOpen = true,
                    isDeliveryAvailable = true,
                    isFeatured = false,
                    approvalStatusKey = ApprovalStatus.APPROVED.key,
                    bankName = "Meezan Bank Gilgit",
                    bankIban = "PK44MEZN0004010012398766",
                    documentRef = "GB-FBR-91025",
                    imageResKey = "karahi"
                ),
                RestaurantEntity(
                    id = "rest_5",
                    ownerId = "usr_rest_2",
                    name = "Deosai Trout & Desi Corner",
                    category = "Desi Food",
                    description = "Fresh grilled trout, traditional Balti Prapu, and mountain herbal tea (pending admin review).",
                    phone = "03335443355",
                    email = "deosai@silkroute.pk",
                    address = "Satpara Road, Skardu",
                    city = "Skardu",
                    latitude = 35.2845,
                    longitude = 75.6360,
                    openingHours = "10:00 - 22:00",
                    deliveryTimeMins = 35,
                    deliveryFeePkr = 130,
                    minimumOrderPkr = 600,
                    commissionPercent = 15.0,
                    rating = 4.5,
                    totalReviews = 12,
                    isOpen = true,
                    isDeliveryAvailable = true,
                    isFeatured = false,
                    approvalStatusKey = ApprovalStatus.PENDING.key,
                    bankName = "NBP Skardu",
                    bankIban = "PK90NBPA0012000192837465",
                    documentRef = "GB-FBR-PENDING-09",
                    imageResKey = "hero"
                )
            )
        )

        db.restaurantMemberDao().upsertAll(
            listOf(
                RestaurantMemberEntity("rm_1", "rest_1", "usr_rest_1", "Tariq Hussain", "owner@k2kitchen.pk", "owner", true, true, true, true),
                RestaurantMemberEntity("rm_2", "rest_2", "usr_rest_1", "Tariq Hussain", "owner@k2kitchen.pk", "owner", true, true, true, true),
                RestaurantMemberEntity("rm_3", "rest_1", "usr_staff_1", "Bilal Balti", "bilal.kitchen@k2kitchen.pk", "kitchen", false, true, false, true),
                RestaurantMemberEntity("rm_4", "rest_3", "usr_rest_2", "Salman Gilgiti", "owner@silkroute.pk", "owner", true, true, true, true),
                RestaurantMemberEntity("rm_5", "rest_4", "usr_rest_2", "Salman Gilgiti", "owner@silkroute.pk", "owner", true, true, true, true)
            )
        )

        db.foodItemDao().upsertAll(
            listOf(
                FoodItemEntity(
                    "food_1", "rest_1", "Pakistani Food", "Skardu Special Mutton Karahi",
                    "Tender highland mutton wok-cooked with fresh tomatoes, ginger juliennes, green chilies, and desi ghee.",
                    1850, 1690, true, false, true, true, 25, "karahi",
                    "v1|Half (500g)|0;v2|Full (1kg)|1450",
                    "a1|2x Garlic Naan|140;a2|Mint Raita|90;a3|Fresh Salad|80"
                ),
                FoodItemEntity(
                    "food_2", "rest_1", "Biryani", "Royal Zafrani Chicken Biryani",
                    "Aromatic basmati rice layered with spiced chicken, caramelized onions, and Baltistan saffron.",
                    680, null, true, false, true, true, 18, "karahi",
                    "v3|Single Plate|0;v4|Family Handi|1100",
                    "a4|Extra Chicken Piece|220;a5|Raita & Shami Kebab|180"
                ),
                FoodItemEntity(
                    "food_3", "rest_1", "BBQ", "Karakoram Seekh Kebab Platter",
                    "Six charcoal-grilled beef & chicken seekh kebabs served with tamarind chutney and tandoori naan.",
                    950, 880, true, false, false, true, 20, "karahi",
                    "v5|Regular (6 pcs)|0;v6|Jumbo (12 pcs)|850",
                    "a6|Cheese Naan|190;a7|Extra Chutney|50"
                ),
                FoodItemEntity(
                    "food_4", "rest_2", "Burgers", "Double Smashed Brioche Burger",
                    "Two crispy-edged smashed beef patties with aged cheddar, caramelized onions, and fries.",
                    890, 790, true, false, true, true, 16, "burger",
                    "v7|Single Patty|-220;v8|Double Patty|0",
                    "a8|Extra Cheese Slice|110;a9|Jalapeno Dip|80;a10|Masala Fries|240"
                ),
                FoodItemEntity(
                    "food_5", "rest_2", "Pizza", "K2 Wood-Fired Fajita & Margherita",
                    "Hand-stretched sourdough crust baked in stone oven with smoky chicken, mozzarella, and fresh basil.",
                    1450, null, true, false, true, false, 22, "burger",
                    "v9|Medium (10\")|0;v10|Large (14\")|550",
                    "a11|Stuffed Cheese Crust|280;a12|Garlic Mayo Dip|70"
                ),
                FoodItemEntity(
                    "food_6", "rest_2", "Fast Food", "Crispy Zinger Wrap & Fries",
                    "Crunchy spiced chicken fillet wrapped in toasted tortilla with chipotle mayo and seasoned fries.",
                    650, null, true, false, false, true, 15, "burger",
                    "v11|Regular Wrap|0;v12|Meal with Drink|180",
                    "a13|Extra Cheese|100"
                ),
                FoodItemEntity(
                    "food_7", "rest_3", "Chinese Food", "Steamed Balti Mamtu (Momos)",
                    "8 handmade mountain dumplings filled with spiced minced beef and spring onions, served with fiery chili garlic oil.",
                    590, 520, true, false, true, true, 18, "momos",
                    "v13|8 Pieces|0;v14|16 Pieces Sharing|480",
                    "a14|Extra Chili Garlic Sauce|60;a15|Clear Yak Broth|150"
                ),
                FoodItemEntity(
                    "food_8", "rest_3", "Desserts", "Hunza Golden Apricot Tart",
                    "Flaky butter pastry baked with sun-dried Hunza apricots, toasted almonds, and organic honey glaze.",
                    480, null, true, false, false, true, 12, "momos",
                    "v15|2 Tarts|0;v16|Box of 4|420",
                    "a16|Vanilla Ice Cream Scoop|160"
                ),
                FoodItemEntity(
                    "food_9", "rest_3", "Beverages", "Kashmiri Pink Noon Chai",
                    "Slow-brewed salted pink mountain tea finished with cream, cardamom, and crushed pistachios.",
                    260, null, true, false, true, true, 8, "momos",
                    "v17|Kulhad Cup|0;v18|Thermos Pot (4 Cups)|620",
                    "a17|Extra Pistachios|80"
                ),
                FoodItemEntity(
                    "food_10", "rest_3", "Breakfast", "Traditional Chapshuro & Chai Combo",
                    "Crisp golden stuffed flatbread with spiced minced meat, herbs, and hot mountain chai.",
                    540, null, true, false, false, true, 16, "momos",
                    "v19|Beef Chapshuro|0;v20|Chicken Cheese Chapshuro|120",
                    "a18|Apricot Jam Side|90"
                ),
                FoodItemEntity(
                    "food_11", "rest_4", "Biryani", "Gilgit Dum Matka Biryani",
                    "Clay-pot slow-steamed spicy chicken biryani served with boiled egg, fried onions, and mint raita.",
                    720, 650, true, false, true, false, 20, "karahi",
                    "v21|Single Matka|0;v22|Double Matka|580",
                    "a19|Shami Kebab|120"
                ),
                FoodItemEntity(
                    "food_12", "rest_4", "Desi Food", "Peshawari Charsi Chicken Karahi",
                    "Classic street-style tomato & black pepper chicken karahi cooked fresh on order.",
                    1350, null, true, false, false, true, 22, "karahi",
                    "v23|Half|0;v24|Full|1150",
                    "a20|2x Roghni Naan|160"
                )
            )
        )

        db.riderDao().upsertAll(
            listOf(
                RiderEntity(
                    "rider_1", "usr_rider_1", "Zafar Ali", "03465667788", "rider@skardufood.pk",
                    "71101-8293012-3", "Motorcycle", "GB-SKD-4419", "Gamba Skardu", "Skardu",
                    true, ApprovalStatus.APPROVED.key, 148, 4.92, 35.2960, 75.6310, "CNIC-VERIFIED-71101"
                ),
                RiderEntity(
                    "rider_2", "usr_rider_2", "Nadeem Khan", "03155889900", "nadeem.rider@skardufood.pk",
                    "71501-4429102-1", "Motorcycle", "GB-GLT-2208", "Danyore, Gilgit", "Gilgit",
                    false, ApprovalStatus.APPROVED.key, 94, 4.85, 35.9220, 74.3310, "CNIC-VERIFIED-71501"
                ),
                RiderEntity(
                    "rider_3", "usr_rider_3", "Hassan Raza", "03475112299", "hassan.apply@skardufood.pk",
                    "71102-9918273-5", "Electric Bike", "GB-SKD-9081", "Sundus, Skardu", "Skardu",
                    false, ApprovalStatus.PENDING.key, 0, 5.0, 35.2900, 75.6400, "CNIC-PENDING-71102"
                )
            )
        )

        db.couponDao().upsertAll(
            listOf(
                CouponEntity("cpn_1", "KARAKORAM", "20% Off Mountain Feast", true, 20, 800, 500, now + 86400_000L * 90, true),
                CouponEntity("cpn_2", "SKARDU200", "PKR 200 Flat Discount", false, 200, 1000, 200, now + 86400_000L * 60, true),
                CouponEntity("cpn_3", "HUNZA15", "15% Off Hunza & Gilgit Orders", true, 15, 600, 350, now + 86400_000L * 45, true)
            )
        )

        db.platformDao().upsertAllBanners(
            listOf(
                PromoBannerEntity("ban_1", "Taste of Skardu & Karakoram", "Hot Balti Mamtu, Mutton Karahi & Chai in 30 mins", "KARAKORAM", "Skardu", true),
                PromoBannerEntity("ban_2", "Weekend Biryani & BBQ Fest", "Flat PKR 200 off orders above PKR 1,000 across GB", "SKARDU200", "All", true)
            )
        )

        db.platformDao().upsertSettings(
            PlatformSettingsEntity(
                id = "singleton",
                platformName = "Skardu Food",
                supportPhone = "+92 5815 450100",
                supportEmail = "support@skardufood.pk",
                defaultCommissionPercent = 15.0,
                baseDeliveryFeePkr = 100,
                taxPercent = 0.0,
                serviceAreasCsv = "Skardu,Gilgit,Hunza,Nagar,Ghizer,Astore,Diamer",
                announcementBanner = "Free delivery in Skardu Town on orders above PKR 1,500 with code KARAKORAM!"
            )
        )

        // Seed 2 realistic orders (1 active ready/on-the-way, 1 delivered)
        val order1Items = "food_1|Skardu Special Mutton Karahi|Half (500g)|Mint Raita|1780|1|1780|"
        val order2Items = "food_4|Double Smashed Brioche Burger|Double Patty|Masala Fries|1030|1|1030|"
        db.orderDao().upsertAll(
            listOf(
                OrderEntity(
                    id = "ord_1001",
                    orderNumber = "SKD-1001",
                    customerId = "usr_cust_1",
                    customerName = "Amina Balti",
                    customerPhone = "03455123456",
                    restaurantId = "rest_1",
                    restaurantName = "K2 Balti Kitchen",
                    riderId = "rider_1",
                    riderName = "Zafar Ali",
                    statusKey = OrderStatus.ON_THE_WAY.key,
                    itemsSerialized = order1Items,
                    subtotalPkr = 1780,
                    deliveryFeePkr = 100,
                    discountPkr = 0,
                    taxPkr = 0,
                    totalPkr = 1880,
                    couponCode = null,
                    paymentMethod = "Cash on Delivery",
                    paymentStatus = "Pending",
                    deliveryAddress = "House 14, Alamdar Chowk, Skardu",
                    deliveryCity = "Skardu",
                    deliveryLatitude = 35.2982,
                    deliveryLongitude = 75.6358,
                    deliveryInstructions = "Please call at gate",
                    deliveryPin = "4829",
                    prepTimeMins = 25,
                    placedAt = now - 1800_000L,
                    deliveredAt = null
                ),
                OrderEntity(
                    id = "ord_1000",
                    orderNumber = "SKD-1000",
                    customerId = "usr_cust_1",
                    customerName = "Amina Balti",
                    customerPhone = "03455123456",
                    restaurantId = "rest_2",
                    restaurantName = "Shangrila Grill & Burgers",
                    riderId = "rider_1",
                    riderName = "Zafar Ali",
                    statusKey = OrderStatus.DELIVERED.key,
                    itemsSerialized = order2Items,
                    subtotalPkr = 1030,
                    deliveryFeePkr = 120,
                    discountPkr = 200,
                    taxPkr = 0,
                    totalPkr = 950,
                    couponCode = "SKARDU200",
                    paymentMethod = "Cash on Delivery",
                    paymentStatus = "Paid",
                    deliveryAddress = "House 14, Alamdar Chowk, Skardu",
                    deliveryCity = "Skardu",
                    deliveryLatitude = 35.2982,
                    deliveryLongitude = 75.6358,
                    deliveryInstructions = "Ring doorbell",
                    deliveryPin = "3190",
                    prepTimeMins = 18,
                    placedAt = now - 86400_000L * 2,
                    deliveredAt = now - 86400_000L * 2 + 2100_000L
                ),
                OrderEntity(
                    id = "ord_1002",
                    orderNumber = "SKD-1002",
                    customerId = "usr_cust_2",
                    customerName = "Karim Hunzai",
                    customerPhone = "03125987654",
                    restaurantId = "rest_1",
                    restaurantName = "K2 Balti Kitchen",
                    riderId = null,
                    riderName = null,
                    statusKey = OrderStatus.READY_FOR_PICKUP.key,
                    itemsSerialized = "food_2|Royal Zafrani Chicken Biryani|Single Plate||680|2|1360|",
                    subtotalPkr = 1360,
                    deliveryFeePkr = 100,
                    discountPkr = 0,
                    taxPkr = 0,
                    totalPkr = 1460,
                    couponCode = null,
                    paymentMethod = "Cash on Delivery",
                    paymentStatus = "Pending",
                    deliveryAddress = "Yadgar Chowk, Skardu",
                    deliveryCity = "Skardu",
                    deliveryLatitude = 35.2995,
                    deliveryLongitude = 75.6380,
                    deliveryInstructions = "Extra napkins please",
                    deliveryPin = "7512",
                    prepTimeMins = 18,
                    placedAt = now - 900_000L,
                    deliveredAt = null
                )
            )
        )

        db.orderHistoryDao().insertAll(
            listOf(
                OrderStatusEventEntity("evt_1", "ord_1001", OrderStatus.PENDING.key, "Order placed by Amina Balti", now - 1800_000L),
                OrderStatusEventEntity("evt_2", "ord_1001", OrderStatus.CONFIRMED.key, "Confirmed by K2 Balti Kitchen", now - 1650_000L),
                OrderStatusEventEntity("evt_3", "ord_1001", OrderStatus.PREPARING.key, "Kitchen started preparing karahi", now - 1400_000L),
                OrderStatusEventEntity("evt_4", "ord_1001", OrderStatus.READY_FOR_PICKUP.key, "Packed and waiting at counter", now - 700_000L),
                OrderStatusEventEntity("evt_5", "ord_1001", OrderStatus.RIDER_ASSIGNED.key, "Assigned to rider Zafar Ali", now - 540_000L),
                OrderStatusEventEntity("evt_6", "ord_1001", OrderStatus.PICKED_UP.key, "Rider picked up order", now - 360_000L),
                OrderStatusEventEntity("evt_7", "ord_1001", OrderStatus.ON_THE_WAY.key, "Heading to Alamdar Chowk", now - 180_000L),
                OrderStatusEventEntity("evt_8", "ord_1002", OrderStatus.PENDING.key, "Order placed by Karim Hunzai", now - 900_000L),
                OrderStatusEventEntity("evt_9", "ord_1002", OrderStatus.CONFIRMED.key, "Confirmed by K2 Balti Kitchen", now - 820_000L),
                OrderStatusEventEntity("evt_10", "ord_1002", OrderStatus.PREPARING.key, "Preparing biryani", now - 600_000L),
                OrderStatusEventEntity("evt_11", "ord_1002", OrderStatus.READY_FOR_PICKUP.key, "Ready for rider pickup", now - 180_000L)
            )
        )

        db.reviewDao().insertAll(
            listOf(
                ReviewEntity("rev_1", "ord_1000", "usr_cust_1", "Amina Balti", "rest_2", 5, "Burger arrived piping hot in Skardu snow!", now - 86400_000L),
                ReviewEntity("rev_2", "ord_998", "usr_cust_2", "Karim Hunzai", "rest_1", 5, "Best mutton karahi in Gilgit-Baltistan!", now - 86400_000L * 4)
            )
        )

        db.favoriteDao().insert(FavoriteEntity("fav_1", "usr_cust_1", "rest_1"))

        db.financeDao().upsertAllPayouts(
            listOf(
                RestaurantPayoutEntity("pay_1", "rest_1", "K2 Balti Kitchen", 42500, "paid", "TXN-SKD-8812", now - 86400_000L * 5),
                RestaurantPayoutEntity("pay_2", "rest_2", "Shangrila Grill & Burgers", 18400, "pending", "REQ-SKD-9021", now - 86400_000L)
            )
        )

        db.financeDao().upsertAllRiderEarnings(
            listOf(
                RiderEarningEntity("re_1", "rider_1", "ord_1000", "SKD-1000", 120, 950, "settled", now - 86400_000L * 2),
                RiderEarningEntity("re_2", "rider_1", "ord_999", "SKD-0999", 100, 1400, "pending", now - 86400_000L)
            )
        )

        db.notificationDao().insertAll(
            listOf(
                NotificationEntity("notif_1", "usr_cust_1", UserRole.CUSTOMER.key, "Rider on the way!", "Zafar Ali is heading to Alamdar Chowk with order SKD-1001.", "order", "ord_1001", false, now - 180_000L),
                NotificationEntity("notif_2", "usr_rest_1", UserRole.RESTAURANT.key, "Order Ready for Rider", "Order SKD-1002 is ready for pickup at K2 Balti Kitchen.", "order", "ord_1002", false, now - 180_000L),
                NotificationEntity("notif_3", "usr_rider_1", UserRole.RIDER.key, "New Pickup Available", "SKD-1002 at K2 Balti Kitchen (Skardu) is ready for pickup.", "delivery", "ord_1002", false, now - 180_000L),
                NotificationEntity("notif_4", "usr_admin_1", UserRole.ADMIN.key, "Pending Approvals", "1 restaurant (Deosai Trout) and 1 rider (Hassan Raza) awaiting review.", "approval", null, false, now - 3600_000L)
            )
        )

        db.supportDao().upsertAll(
            listOf(
                SupportTicketEntity("sup_1", "usr_cust_1", "Amina Balti", UserRole.CUSTOMER.key, "Promo code question", "Can I use KARAKORAM twice?", "open", "", now - 7200_000L)
            )
        )
    }
}
