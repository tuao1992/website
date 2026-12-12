package com.weldrite.content.html

import com.weldrite.content.model.PackagingTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every case below is markup weldrite.in actually publishes. */
class ProductHtmlTest {

    private val header =
        """<tr><td style="background-color: #8d3132"><b style="color: #fff">Size</b></td>""" +
            """<td><b>Inner Carton</b></td><td><b>Master Carton</b></td></tr>"""

    private fun table(vararg rows: List<String>) = PackagingTable(ProductHtml.DEFAULT_HEADERS, rows.toList())

    @Test
    fun `decodes numeric and named entities and keeps unknown ones`() {
        assertEquals("1/2″ – Tap & Metal", HtmlText.decodeEntities("1/2&#8243; &#8211; Tap &amp; Metal"))
        assertEquals("&unknown; &#xZZ;", HtmlText.decodeEntities("&unknown; &#xZZ;"))
    }

    @Test
    fun `treats source newlines as spaces and marks list items`() {
        val lines = HtmlText.lines("<p>Solvent\nCement<br />Fast</p><ul><li>Taps</li></ul>")
        assertEquals(listOf("Solvent Cement", "Fast", "Taps"), lines.map { it.text })
        assertEquals(listOf(false, false, true), lines.map { it.listItem })
    }

    @Test
    fun `parses a regular packaging table`() {
        val html = """<table id="customers"><tbody>$header
            <tr><td><b>237 ml Tin</b></td><td><strong>24</strong></td><td><strong>96</strong></td></tr>
            </tbody></table>"""
        assertEquals(table(listOf("237 ml Tin", "24", "96")), ProductHtml.parseDescription(html).packaging)
    }

    @Test
    fun `keeps a row whose opening tr is missing`() {
        val html = """<table id="customers"><tbody>$header
            <td><b>12m x 12.5mm</b></td><td><b>250</b></td><td><b>1000</b></td></tr></tbody></table>"""
        assertEquals(table(listOf("12m x 12.5mm", "250", "1000")), ProductHtml.parseDescription(html).packaging)
    }

    @Test
    fun `parses a table published as escaped text with its own headers`() {
        val html = "<p>&lt;table id=&#8221;customers&#8221;&gt;<br />\n&lt;tr&gt;<br />\n" +
            "&lt;td&gt;&lt;b&gt;Size&lt;/b&gt;&lt;/td&gt;<br />\n&lt;td&gt;&lt;b&gt;PKG PCS&lt;/b&gt;&lt;/td&gt;<br />\n" +
            "&lt;/tr&gt;<br />\n&lt;tr&gt;<br />\n&lt;td&gt;&lt;b&gt;1/2&#8243;&lt;/b&gt;&lt;/td&gt;<br />\n" +
            "&lt;td&gt;&lt;b&gt;`100&lt;/b&gt;&lt;/td&gt;<br />\n&lt;/tr&gt;<br />\n&lt;/table&gt;</p>"
        val parsed = ProductHtml.parseDescription(html)
        assertEquals(PackagingTable(listOf("Size", "PKG PCS"), listOf(listOf("1/2″", "100"))), parsed.packaging)
        assertEquals("", parsed.prose)
    }

    @Test
    fun `recovers a first row stranded above the table`() {
        val html = """<p><b style="color: #333">118 ml Tin</b>24144</p><table>$header
            <tr><td>237 ml Tin</td><td>24</td><td>96</td></tr>
            <tr><td>946 ml Tin</td><td>12</td><td>24</td></tr></table>"""
        val parsed = ProductHtml.parseDescription(html)
        assertEquals(
            table(listOf("118 ml Tin", "24", "144"), listOf("237 ml Tin", "24", "96"), listOf("946 ml Tin", "12", "24")),
            parsed.packaging,
        )
        assertEquals("", parsed.prose)
    }

    @Test
    fun `does not guess when a stranded row splits more than one way`() {
        // "1224" could be 1|224 or 12|24 and both inner values exist, so it is left out.
        val html = """<p><b>250 ml</b>1224</p><table>$header
            <tr><td>500 ml</td><td>1</td><td>72</td></tr>
            <tr><td>1 L</td><td>12</td><td>24</td></tr></table>"""
        assertEquals(2, ProductHtml.parseDescription(html).packaging.rows.size)
    }

    @Test
    fun `drops stray fragments but keeps real prose around the table`() {
        val html = """<p>g+</p><table>$header<tr><td>20 gm</td><td>32</td><td>256</td></tr></table>
            <p>Store in a cool and dry place away from direct sunlight.</p>"""
        val parsed = ProductHtml.parseDescription(html)
        assertEquals("Store in a cool and dry place away from direct sunlight.", parsed.prose)
        assertEquals(1, parsed.packaging.rows.size)
    }

    @Test
    fun `folds line breaks inside cells and keeps blank cells as published`() {
        val html = """<table>$header<tr><td><b>90 gm (50R+40H) Tube<br />
            </b></td><td><b> </b></td><td>96</td></tr></table>"""
        assertEquals(table(listOf("90 gm (50R+40H) Tube", "", "96")), ProductHtml.parseDescription(html).packaging)
    }

    @Test
    fun `strips the description label and tidies each point`() {
        val html = "<p><strong>Description:<br />\n</strong>Solvent Cement,<br />\nMeets ASTM D-2564,<br />\n" +
            "Heavy Duty Clear , Fast Setting</p>"
        assertEquals(
            listOf("Solvent Cement", "Meets ASTM D-2564", "Heavy Duty Clear, Fast Setting"),
            ProductHtml.parseShortDescription(html).benefits,
        )
    }

    @Test
    fun `folds a label into the list that follows it`() {
        val html = "<p><strong>Description:<br />\n</strong>Tap &amp; Metal Cleaner Advanced Formula</p>\n" +
            "<p><strong>For:</strong></p>\n<ol>\n<li>Taps</li>\n<li>Brass &amp; Copper</li>\n</ol>\n" +
            "<p>Chrome Cleaner, CP Fittings, Appliances</p>\n<p>&nbsp;</p>"
        assertEquals(
            listOf("Tap & Metal Cleaner Advanced Formula", "For: Taps, Brass & Copper", "Chrome Cleaner, CP Fittings, Appliances"),
            ProductHtml.parseShortDescription(html).benefits,
        )
    }

    @Test
    fun `separates application steps from benefits`() {
        val html = "<p>Use for repairing any leak in plastic &amp; metal water tank.</p>\n" +
            "<p>HOW TO APPLY<br />\nEnsure the tank is empty.<br />\nDry the crack.</p>"
        val parsed = ProductHtml.parseShortDescription(html)
        assertEquals(listOf("Use for repairing any leak in plastic & metal water tank."), parsed.benefits)
        assertEquals(listOf("Ensure the tank is empty.", "Dry the crack."), parsed.usage)
        assertTrue(parsed.summary.endsWith("Dry the crack."))
    }

    @Test
    fun `corrects typos the printed labels contradict`() {
        val html = "<p>For Portable Water Up to 180 °F (82 °C)<br />Drairage Fitting</p>"
        assertEquals(
            listOf("For Potable Water Up to 180 °F (82 °C)", "Drainage Fitting"),
            ProductHtml.parseShortDescription(html).benefits,
        )
    }

    @Test
    fun `restores the space lost in mixed-fraction valve sizes`() {
        val html = """<table><tr><td>Size</td><td>PKG PCS</td></tr>
            <tr><td>1&#8243;</td><td>100</td></tr><tr><td>11/4&#8243;</td><td>100</td></tr>
            <tr><td>11/2&#8243;</td><td>48</td></tr><tr><td>2&#8243;</td><td>24</td></tr></table>"""
        assertEquals(
            listOf("1″", "1 1/4″", "1 1/2″", "2″"),
            ProductHtml.parseDescription(html).packaging.rows.map { it.first() },
        )
    }

    @Test
    fun `handles missing content`() {
        assertEquals(PackagingTable.EMPTY, ProductHtml.parseDescription(null).packaging)
        assertEquals(emptyList<String>(), ProductHtml.parseShortDescription("<p>&nbsp;</p>").benefits)
        assertEquals("WLS – WATERPROOFING", HtmlText.text("WLS &#8211; WATERPROOFING"))
    }
}
