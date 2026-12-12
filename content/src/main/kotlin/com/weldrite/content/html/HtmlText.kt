package com.weldrite.content.html

/** Turns WordPress-rendered HTML into plain text the way a browser would lay it out. */
object HtmlText {

    /** A line of visible text; [listItem] is true when it came from an `<li>`. */
    data class Line(val text: String, val listItem: Boolean)

    private val SCRIPT_STYLE = Regex("""(?is)<(script|style)\b[^>]*>.*?</\1\s*>""")
    private val LIST_ITEM = Regex("""(?i)<li\b[^>]*>""")
    private val LINE_BREAK =
        Regex("""(?i)<br\b[^>]*>|</?(?:p|div|ul|ol|li|h[1-6]|tr|table|tbody|thead|tfoot|blockquote)\b[^>]*>""")
    private val TAG = Regex("""(?s)<[^>]*>""")
    private val ENTITY = Regex("""&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]*);""")
    private val SPACES = Regex("""[\s \u0085 -     　]+""")
    private const val ITEM_MARK = '\u0001'

    private val NAMED_ENTITIES = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
        "ndash" to "–", "mdash" to "—", "lsquo" to "‘", "rsquo" to "’", "sbquo" to "‚",
        "ldquo" to "“", "rdquo" to "”", "bdquo" to "„", "hellip" to "…", "bull" to "•", "middot" to "·",
        "deg" to "°", "prime" to "′", "Prime" to "″", "times" to "×", "divide" to "÷", "plusmn" to "±",
        "frac12" to "½", "frac14" to "¼", "frac34" to "¾", "sup2" to "²", "sup3" to "³", "micro" to "µ",
        "reg" to "®", "trade" to "™", "copy" to "©", "laquo" to "«", "raquo" to "»",
    )

    /** Decodes numeric and common named entities; unknown entities are kept verbatim. */
    fun decodeEntities(s: String): String = ENTITY.replace(s) { m ->
        val e = m.groupValues[1]
        if (e[0] != '#') return@replace NAMED_ENTITIES[e] ?: m.value
        val cp = if (e[1] == 'x' || e[1] == 'X') e.substring(2).toIntOrNull(16) else e.substring(1).toIntOrNull()
        if (cp != null && cp in 1..0x10FFFF && cp !in 0xD800..0xDFFF) String(Character.toChars(cp)) else m.value
    }

    /** Collapses every run of whitespace (including non-breaking spaces) to one space. */
    fun normalizeSpace(s: String): String = SPACES.replace(s, " ").trim()

    /** Visible lines of an HTML fragment. Source newlines are spaces, as in a browser. */
    fun lines(html: String?): List<Line> {
        if (html.isNullOrBlank()) return emptyList()
        var s = SCRIPT_STYLE.replace(html, "").replace('\n', ' ')
        s = LIST_ITEM.replace(s, "\n$ITEM_MARK")
        s = LINE_BREAK.replace(s, "\n")
        s = decodeEntities(TAG.replace(s, ""))
        return s.split('\n').mapNotNull { raw ->
            val text = normalizeSpace(raw.replace(ITEM_MARK.toString(), ""))
            if (text.isEmpty()) null else Line(text, ITEM_MARK in raw)
        }
    }

    /** Visible text of an HTML fragment on one line, e.g. a product name. */
    fun text(html: String?): String = lines(html).joinToString(" ") { it.text }

    /** Splits HTML into inline fragments at every block or line-break boundary. */
    fun chunks(html: String): List<String> =
        LINE_BREAK.split(SCRIPT_STYLE.replace(html, "").replace('\n', ' '))

    /** Visible text of an inline fragment; [tagSeparator] replaces each tag. */
    fun inlineText(html: String, tagSeparator: String = ""): String =
        normalizeSpace(decodeEntities(TAG.replace(html, tagSeparator)))

    /** Text nodes of an inline fragment: `<b>118 ml Tin</b>24144` gives ["118 ml Tin", "24144"]. */
    fun textNodes(html: String): List<String> =
        TAG.split(html).map { normalizeSpace(decodeEntities(it)) }.filter { it.isNotEmpty() }
}
