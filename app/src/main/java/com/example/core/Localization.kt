package com.example.core

import androidx.compose.ui.unit.LayoutDirection
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val isRtl: Boolean = false
) {
    EN("en", "English", false),
    UR("ur", "اردو (Urdu)", true),
    ZH("zh", "中文 (Chinese)", false),
    KO("ko", "한국어 (Korean)", false),
    FIL("fil", "Filipino", false);

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

object Formatters {
    private val karachiTz: TimeZone = TimeZone.getTimeZone("Asia/Karachi")

    fun formatPkr(amount: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "PKR ${formatter.format(amount)}"
    }

    fun formatKarachiTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        sdf.timeZone = karachiTz
        return "${sdf.format(Date(epochMillis))} PKT"
    }

    fun formatKarachiDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        sdf.timeZone = karachiTz
        return sdf.format(Date(epochMillis))
    }

    fun formatPakPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("92") && digits.length == 12 ->
                "+92 ${digits.substring(2, 5)} ${digits.substring(5)}"
            digits.startsWith("03") && digits.length == 11 ->
                "+92 ${digits.substring(1, 4)} ${digits.substring(4)}"
            else -> raw
        }
    }

    fun isValidPakPhone(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        return (digits.startsWith("03") && digits.length == 11) ||
            (digits.startsWith("923") && digits.length == 12)
    }
}

data class LocalizedStrings(
    val appName: String,
    val tagline: String,
    val home: String,
    val search: String,
    val orders: String,
    val favorites: String,
    val profile: String,
    val dashboard: String,
    val menu: String,
    val reports: String,
    val requests: String,
    val deliveries: String,
    val earnings: String,
    val overview: String,
    val restaurants: String,
    val riders: String,
    val customers: String,
    val finance: String,
    val settings: String,
    val searchPlaceholder: String,
    val popularRestaurants: String,
    val nearbyRestaurants: String,
    val recommendedDishes: String,
    val bestSellers: String,
    val specialOffers: String,
    val addToCart: String,
    val checkout: String,
    val placeOrder: String,
    val cashOnDelivery: String,
    val onlinePaymentReady: String,
    val subtotal: String,
    val deliveryFee: String,
    val discount: String,
    val total: String,
    val logout: String,
    val language: String,
    val deliveryArea: String
)

object AppStrings {
    fun forLanguage(language: AppLanguage): LocalizedStrings = when (language) {
        AppLanguage.EN -> LocalizedStrings(
            appName = "Skardu Food",
            tagline = "Taste of the Karakoram, delivered fast",
            home = "Home",
            search = "Search",
            orders = "Orders",
            favorites = "Favorites",
            profile = "Profile",
            dashboard = "Dashboard",
            menu = "Menu",
            reports = "Reports",
            requests = "Requests",
            deliveries = "Deliveries",
            earnings = "Earnings",
            overview = "Overview",
            restaurants = "Restaurants",
            riders = "Riders",
            customers = "Customers",
            finance = "Finance",
            settings = "Settings",
            searchPlaceholder = "Search Karahi, Biryani, Mamtu, Pizza...",
            popularRestaurants = "Popular in Gilgit-Baltistan",
            nearbyRestaurants = "Nearby Restaurants",
            recommendedDishes = "Recommended Food",
            bestSellers = "Best-Selling Dishes",
            specialOffers = "Special Offers",
            addToCart = "Add to Cart",
            checkout = "Checkout",
            placeOrder = "Place Order",
            cashOnDelivery = "Cash on Delivery",
            onlinePaymentReady = "Online Pay (Ready)",
            subtotal = "Subtotal",
            deliveryFee = "Delivery Fee",
            discount = "Discount",
            total = "Total",
            logout = "Log Out",
            language = "Language",
            deliveryArea = "Delivery Area"
        )
        AppLanguage.UR -> LocalizedStrings(
            appName = "سکردو فوڈ",
            tagline = "قراقرم کا ذائقہ، تیز تر ترسیل",
            home = "ہوم",
            search = "تلاش",
            orders = "آرڈرز",
            favorites = "پسندیدہ",
            profile = "پروفائل",
            dashboard = "ڈیش بورڈ",
            menu = "مینو",
            reports = "رپورٹس",
            requests = "درخواستیں",
            deliveries = "ڈیلیوریز",
            earnings = "کمائی",
            overview = "جائزہ",
            restaurants = "ریستوران",
            riders = "رائیڈرز",
            customers = "صارفین",
            finance = "مالیات",
            settings = "ترتیبات",
            searchPlaceholder = "بریانی، کڑاہی، ممتو، پیزا تلاش کریں...",
            popularRestaurants = "گلگت بلتستان میں مقبول",
            nearbyRestaurants = "قریبی ریستوران",
            recommendedDishes = "تجویز کردہ کھانے",
            bestSellers = "زیادہ فروخت ہونے والے کھانے",
            specialOffers = "خصوصی آفرز",
            addToCart = "کارٹ میں شامل کریں",
            checkout = "چیک آؤٹ",
            placeOrder = "آرڈر دیں",
            cashOnDelivery = "کیش آن ڈیلیوری",
            onlinePaymentReady = "آن لائن ادائیگی",
            subtotal = "ذیلی کل",
            deliveryFee = "ڈیلیوری فیس",
            discount = "رعایت",
            total = "کل رقم",
            logout = "لاگ آؤٹ",
            language = "زبان",
            deliveryArea = "ڈیلیوری کا علاقہ"
        )
        AppLanguage.ZH -> LocalizedStrings(
            appName = "斯卡杜美食",
            tagline = "喀喇昆仑风味，极速送达",
            home = "首页",
            search = "搜索",
            orders = "订单",
            favorites = "收藏",
            profile = "我的",
            dashboard = "仪表盘",
            menu = "菜单",
            reports = "报表",
            requests = "接单",
            deliveries = "配送",
            earnings = "收益",
            overview = "概览",
            restaurants = "餐厅",
            riders = "骑手",
            customers = "客户",
            finance = "财务",
            settings = "设置",
            searchPlaceholder = "搜索卡拉希、比尔亚尼、饺子、披萨...",
            popularRestaurants = "吉尔吉特-巴尔蒂斯坦热门",
            nearbyRestaurants = "附近餐厅",
            recommendedDishes = "推荐美食",
            bestSellers = "热销菜品",
            specialOffers = "特惠活动",
            addToCart = "加入购物车",
            checkout = "去结算",
            placeOrder = "提交订单",
            cashOnDelivery = "货到付款",
            onlinePaymentReady = "在线支付",
            subtotal = "小计",
            deliveryFee = "配送费",
            discount = "优惠",
            total = "总计",
            logout = "退出登录",
            language = "语言",
            deliveryArea = "配送区域"
        )
        AppLanguage.KO -> LocalizedStrings(
            appName = "스카르두 푸드",
            tagline = "카라코람의 맛을 빠르게 배달",
            home = "홈",
            search = "검색",
            orders = "주문",
            favorites = "즐겨찾기",
            profile = "프로필",
            dashboard = "대시보드",
            menu = "메뉴",
            reports = "리포트",
            requests = "배달요청",
            deliveries = "배달",
            earnings = "수익",
            overview = "개요",
            restaurants = "식당",
            riders = "라이더",
            customers = "고객",
            finance = "정산",
            settings = "설정",
            searchPlaceholder = "카라히, 비리야니, 만두, 피자 검색...",
            popularRestaurants = "길기트-발티스탄 인기 식당",
            nearbyRestaurants = "주변 식당",
            recommendedDishes = "추천 메뉴",
            bestSellers = "베스트 메뉴",
            specialOffers = "특별 할인",
            addToCart = "장바구니 담기",
            checkout = "결제하기",
            placeOrder = "주문하기",
            cashOnDelivery = "현금 결제",
            onlinePaymentReady = "온라인 결제",
            subtotal = "소계",
            deliveryFee = "배달비",
            discount = "할인",
            total = "총액",
            logout = "로그아웃",
            language = "언어",
            deliveryArea = "배달 지역"
        )
        AppLanguage.FIL -> LocalizedStrings(
            appName = "Skardu Food",
            tagline = "Sarap ng Karakoram, mabilis na delivery",
            home = "Home",
            search = "Hanapin",
            orders = "Mga Order",
            favorites = "Paborito",
            profile = "Profile",
            dashboard = "Dashboard",
            menu = "Menu",
            reports = "Mga Ulat",
            requests = "Mga Kahilingan",
            deliveries = "Mga Delivery",
            earnings = "Kita",
            overview = "Buod",
            restaurants = "Mga Resto",
            riders = "Mga Rider",
            customers = "Mga Customer",
            finance = "Pananalapi",
            settings = "Settings",
            searchPlaceholder = "Maghanap ng Karahi, Biryani, Mamtu, Pizza...",
            popularRestaurants = "Sikat sa Gilgit-Baltistan",
            nearbyRestaurants = "Malapit na Resto",
            recommendedDishes = "Inirerekomendang Pagkain",
            bestSellers = "Pinakamabenta",
            specialOffers = "Mga Espesyal na Alok",
            addToCart = "Idagdag sa Cart",
            checkout = "Mag-checkout",
            placeOrder = "Ilagay ang Order",
            cashOnDelivery = "Cash on Delivery",
            onlinePaymentReady = "Online Pay (Handa)",
            subtotal = "Subtotal",
            deliveryFee = "Delivery Fee",
            discount = "Diskwento",
            total = "Kabuuan",
            logout = "Mag-log out",
            language = "Wika",
            deliveryArea = "Lugar ng Delivery"
        )
    }
}
