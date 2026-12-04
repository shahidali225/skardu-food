package com.example

import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.Formatters
import com.example.core.GbRegions
import com.example.core.GeoPoint
import com.example.data.model.CartEntry
import com.example.data.model.FoodAddon
import com.example.data.model.FoodItem
import com.example.data.model.FoodVariant
import com.example.data.model.OrderStatus
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun pkr_and_pakistan_phone_formatting_work() {
        assertEquals("PKR 1,850", Formatters.formatPkr(1850))
        assertEquals("+92 345 5123456", Formatters.formatPakPhone("03455123456"))
        assertTrue(Formatters.isValidPakPhone("03455123456"))
        assertTrue(Formatters.isValidPakPhone("+92 345 5123456"))
        assertFalse(Formatters.isValidPakPhone("12345"))
    }

    @Test
    fun urdu_rtl_and_all_five_languages_supported() {
        assertTrue(AppLanguage.UR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertEquals("سکردو فوڈ", AppStrings.forLanguage(AppLanguage.UR).appName)
        assertEquals("Skardu Food", AppStrings.forLanguage(AppLanguage.EN).appName)
        assertEquals("斯卡杜美食", AppStrings.forLanguage(AppLanguage.ZH).appName)
        assertEquals("스카르두 푸드", AppStrings.forLanguage(AppLanguage.KO).appName)
        assertEquals("Skardu Food", AppStrings.forLanguage(AppLanguage.FIL).appName)
    }

    @Test
    fun cart_line_total_and_haversine_distance_work() {
        val item = FoodItem(
            id = "f1", restaurantId = "r1", categoryName = "Pakistani Food",
            name = "Mutton Karahi", description = "Test", pricePkr = 1850, discountPricePkr = 1690
        )
        val cartEntry = CartEntry(
            id = "c1", restaurantId = "r1", restaurantName = "K2 Kitchen",
            foodItem = item,
            selectedVariant = FoodVariant("v2", "Full", 1450),
            selectedAddons = listOf(FoodAddon("a1", "Raita", 90)),
            quantity = 2,
            specialNote = ""
        )
        assertEquals(3230, cartEntry.unitPricePkr)
        assertEquals(6460, cartEntry.lineTotalPkr)

        val skardu = GbRegions.cityCenters.getValue("Skardu")
        val gilgit = GbRegions.cityCenters.getValue("Gilgit")
        val dist = GbRegions.haversineKm(skardu, gilgit)
        assertTrue(dist > 100.0 && dist < 200.0)
        assertEquals(0, OrderStatus.PENDING.stepIndex)
        assertEquals(7, OrderStatus.DELIVERED.stepIndex)
    }
}
