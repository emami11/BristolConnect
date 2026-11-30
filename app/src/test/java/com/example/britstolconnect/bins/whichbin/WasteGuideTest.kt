package com.example.britstolconnect.bins.whichbin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WasteGuideTest {

    @Test
    fun blankSearchShowsTheWholeGuideInAlphabeticalOrder() {
        val all = WasteGuide.search("   ")
        assertEquals(WasteGuide.items.size, all.size)
        assertEquals(all.map { it.name.lowercase() }.sorted(), all.map { it.name.lowercase() })
    }

    @Test
    fun searchIsCaseInsensitiveAndChecksAliases() {
        // "Tetra Pak" isn't in any name – only in the cartons item's aliases.
        val results = WasteGuide.search("TETRA PAK")
        assertEquals(listOf("Food and drink cartons"), results.map { it.name })
        assertEquals(Disposal.BLUE_BAG, results.single().disposal)
    }

    @Test
    fun bottlesGoToDifferentPlacesDependingOnMaterial() {
        val results = WasteGuide.search("bottle").associate { it.name to it.disposal }
        assertEquals(Disposal.BLACK_BOX, results["Glass bottles"])
        assertEquals(Disposal.RED_BAG, results["Plastic bottles"])
    }

    @Test
    fun unknownItemsReturnNothing() {
        assertTrue(WasteGuide.search("spaceship").isEmpty())
    }
}
