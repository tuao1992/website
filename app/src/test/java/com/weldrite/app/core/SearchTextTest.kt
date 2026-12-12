package com.weldrite.app.core

import com.weldrite.content.model.PackagingTable
import com.weldrite.content.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {

    @Test
    fun `normalises case, accents and punctuation`() {
        assertEquals("upvc hd clear 542", SearchText.normalize("UPVC  HD-Clear (542)"))
        assertEquals("creme", SearchText.normalize("Crème"))
    }

    @Test
    fun `splits queries into at most four distinct tokens`() {
        assertEquals(listOf("cpvc", "118"), SearchText.tokens("CPVC 118 cpvc"))
        assertEquals(4, SearchText.tokens("a b c d e f").size)
    }

    @Test
    fun `indexes names, categories, claims and pack sizes`() {
        val product = Product(
            id = 1, slug = "x", name = "CPVC Heavy Duty Yellow 956", categorySlug = "cpvc", categoryName = "CPVC",
            benefits = listOf("For Potable Water Up to 180°F"),
            packaging = PackagingTable(listOf("Size", "Inner Carton", "Master Carton"), listOf(listOf("118 ml Tin", "24", "144"))),
        )
        val index = SearchText.index(product, "Solvent Cements")
        listOf("cpvc", "956", "solvent cements", "potable", "118 ml tin").forEach { assertTrue(it, it in index) }
    }
}
