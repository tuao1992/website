package com.weldrite.content.store

import com.weldrite.content.ContentJson
import com.weldrite.content.model.Product
import com.weldrite.content.model.SiteContent
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Runs the parser over the saved weldrite.in Store API snapshot (written by content-sync),
 * so every real product page is a regression case.
 */
class StoreMappingTest {

    private fun resource(name: String): String =
        requireNotNull(javaClass.classLoader.getResource("store/$name")) { "missing fixture store/$name" }.readText()

    private val products: List<Product> = ContentJson.default
        .decodeFromString(ListSerializer(StoreProduct.serializer()), resource("products.json"))
        .map { it.toProduct() }

    private val categories = ContentJson.default
        .decodeFromString(ListSerializer(StoreCategory.serializer()), resource("categories.json"))
        .map { it.toCategory() }
        .filter { it.productCount > 0 }

    private fun product(slug: String) = products.single { it.slug == slug }

    @Test
    fun `every product maps to clean, complete text`() {
        assertTrue(products.isNotEmpty())
        val markup = Regex("""<|>|&[#a-zA-Z0-9]+;|\n""")
        for (p in products) {
            val label = "${p.slug}:"
            assertTrue("$label name", p.name.isNotBlank() && !markup.containsMatchIn(p.name))
            assertTrue("$label image", p.imageUrl.startsWith("https://weldrite.in/"))
            assertTrue("$label category", p.categorySlug in categories.map { it.slug })
            assertTrue("$label has text", p.benefits.isNotEmpty() || p.usage.isNotEmpty())
            for (line in p.benefits + p.usage) {
                assertFalse("$label markup in '$line'", markup.containsMatchIn(line))
                assertFalse("$label label left in '$line'", line.startsWith("Description", ignoreCase = true))
                assertFalse("$label dangling label '$line'", line.endsWith(":"))
            }
            for (row in p.packaging.rows) {
                assertEquals("$label ragged row $row", p.packaging.headers.size, row.size)
                assertFalse("$label markup in $row", row.any { markup.containsMatchIn(it) })
            }
        }
    }

    @Test
    fun `known problem pages parse correctly`() {
        // Teflon tape rows have no opening <tr>.
        products.filter { it.categorySlug == "teflon-tape" }
            .forEach { assertEquals("${it.slug} rows", 1, it.packaging.rows.size) }
        // Ball valves use Size | PKG PCS; one table is published as escaped text.
        products.filter { it.categorySlug == "ball-valve" }
            .forEach { assertEquals(listOf("Size", "PKG PCS"), it.packaging.headers) }
        // The 118 ml row is stranded above these tables.
        listOf("upvc-hd-clear-542", "upvc-heavy-duty-grey").forEach {
            assertEquals(listOf("118 ml Tin", "24", "144"), product(it).packaging.rows.first())
        }
        // TankSeal's HOW TO APPLY steps are usage, not benefits.
        assertEquals(8, product("tankseal").usage.size)
        // Typo corrected to match the printed labels.
        assertTrue(product("cpvc-hd-yellow-956").benefits.any { it.startsWith("For Potable Water") })
    }

    @Test
    fun `bundled content matches what the parser produces today`() {
        val bundled = File("../app/src/main/assets/content.json")
        val content = ContentJson.default.decodeFromString(SiteContent.serializer(), bundled.readText())
        assertEquals(
            "app/src/main/assets/content.json is stale: run ./gradlew :tools:content-sync:run --args=--offline",
            products, content.products,
        )
        assertEquals(categories, content.categories)
        val groupCategories = content.groups.flatMap { it.categorySlugs }
        assertTrue(content.categories.all { it.slug in groupCategories })
    }
}
