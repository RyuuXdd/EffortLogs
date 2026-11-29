package com.nguyenbaolong.myapplication.feature.shop.domain

import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotCatalogTest {

    @Test
    fun allCatalogItemIdsAreUniqueAndNonBlank() {
        val ids = MascotCatalog.allItems.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.isNotBlank() })
        assertTrue(MascotCatalog.allItems.size >= 28)
    }

    @Test
    fun everySlotHasAFreeDefaultAndAllPaidItemsHavePositivePrices() {
        CosmeticSlot.entries.forEach { slot ->
            val defaults = MascotCatalog.allItems.filter { it.slot == slot && it.isDefaultFree }
            assertEquals("Slot $slot should have exactly 1 free default", 1, defaults.size)
            assertEquals(0, defaults.first().priceCoins)
        }

        val paidItems = MascotCatalog.allItems.filter { !it.isDefaultFree }
        assertTrue(paidItems.isNotEmpty())
        assertTrue(paidItems.all { it.priceCoins > 0 })
    }

    @Test
    fun allHabitatThemesAreRegisteredInMascotCatalog() {
        HabitatTheme.entries.forEach { theme ->
            val item = MascotCatalog.findById(theme.id)
            assertNotNull("Missing catalog entry for habitat ${theme.id}", item)
            assertEquals(CosmeticSlot.HABITAT, item?.slot)
        }
    }
}
