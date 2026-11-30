package com.example.britstolconnect.bins.whichbin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.britstolconnect.bins.data.remote.OffPackaging

class PackagingAdvisorTest {

    @Test
    fun glassGoesInTheBlackBox() {
        assertEquals(Disposal.BLACK_BOX, disposalFor("en:glass", "en:jar"))
    }

    @Test
    fun rigidPlasticAndMetalGoInTheRedBag() {
        assertEquals(Disposal.RED_BAG, disposalFor("en:pet-1-polyethylene-terephthalate", "en:bottle"))
        assertEquals(Disposal.RED_BAG, disposalFor("en:pp-5-polypropylene", "en:lid"))
        assertEquals(Disposal.RED_BAG, disposalFor("en:aluminium", "en:can"))
    }

    @Test
    fun cardPaperAndCartonsGoInTheBlueBag() {
        assertEquals(Disposal.BLUE_BAG, disposalFor("en:cardboard", "en:box"))
        assertEquals(Disposal.BLUE_BAG, disposalFor(null, "en:brick")) // drinks cartons
    }

    @Test
    fun softPlasticAndPolystyreneGoInTheBlackBin() {
        assertEquals(Disposal.BLACK_BIN, disposalFor("en:plastic", "en:film"))
        assertEquals(Disposal.BLACK_BIN, disposalFor("en:ldpe-4-low-density-polyethylene", "en:bag"))
        assertEquals(Disposal.BLACK_BIN, disposalFor("en:polystyrene", "en:tray"))
    }

    @Test
    fun unknownMaterialsGiveNoAdvice() {
        assertNull(disposalFor("en:wood", "en:stick"))
        assertNull(disposalFor(null, null))
    }

    @Test
    fun aJarOfNutellaSplitsIntoBlackBoxAndRedBag() {
        val advice = adviseFor(
            packagings = listOf(
                OffPackaging("en:glass", "en:jar"),
                OffPackaging("en:plastic", "en:lid"),
                OffPackaging("en:plastic", "en:lid") // duplicate parts are merged
            ),
            materialTags = emptyList()
        )
        assertEquals(
            listOf(
                PackagingAdvice("Jar (glass)", Disposal.BLACK_BOX),
                PackagingAdvice("Lid (plastic)", Disposal.RED_BAG)
            ),
            advice
        )
    }

    @Test
    fun fallsBackToMaterialTagsWhenNoDetailedPackaging() {
        assertEquals(
            listOf(PackagingAdvice("Packaging (plastic)", Disposal.RED_BAG)),
            adviseFor(emptyList(), listOf("en:plastic"))
        )
        assertTrue(adviseFor(emptyList(), emptyList()).isEmpty())
    }

    @Test
    fun barcodesAreTidiedAndValidated() {
        assertEquals("3017620422003", normaliseBarcode(" 3017 6204 22003 "))
        assertNull(normaliseBarcode("12345"))
        assertNull(normaliseBarcode("abcdefgh"))
    }
}
