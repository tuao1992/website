package com.weldrite.content.html

import com.weldrite.content.model.PackagingTable

/**
 * Parses the product HTML published on weldrite.in. The site's markup has real defects that
 * this handles: table rows missing their `<tr>`, a table published as escaped text, a first
 * row stranded above its table, stray fragments such as "g+", and "Description:" labels.
 */
object ProductHtml {

    /** Short description split into benefit bullets and application steps. */
    data class ShortDescription(val summary: String, val benefits: List<String>, val usage: List<String>)

    /** Long description: the packaging table plus any genuine prose around it. */
    data class Description(val packaging: PackagingTable, val prose: String)

    /** Headers assumed when a packaging table has no header row. */
    val DEFAULT_HEADERS = listOf("Size", "Inner Carton", "Master Carton")

    private const val MAX_POINTS = 12

    private val DESCRIPTION_LABEL = Regex("""(?i)^description\s*(?::|$)\s*""")
    private val USAGE_HEADING = Regex(
        """(?i)^(?:how to (?:apply|use)|directions(?: for use)?|method of (?:application|use)|application method)[\s:.\-]*$""",
    )
    private val LABEL = Regex("""^.{1,40}:$""")
    private val BULLET = Regex("""^(?:[•·▪●]+\s*|[*\-]\s+)""")
    private val SPACE_BEFORE_PUNCT = Regex("""\s+([,;:])""")
    private val TRAILING = Regex("""[\s,;]+$""")

    private val ESCAPED_TABLE = Regex("""(?i)&lt;table\b""")
    private val TABLE = Regex("""(?is)<table\b[^>]*>(.*?)(?:</table\s*>|$)""")
    private val ROW_BOUNDARY = Regex("""(?i)</?tr\b[^>]*>""")
    private val CELL = Regex("""(?is)<t[dh]\b[^>]*>(.*?)(?=</t[dh]\s*>|<t[dh]\b|$)""")

    /**
     * Drops the leading "Description:" label, folds a "For:" style label into the list that
     * follows it, and moves everything after a "HOW TO APPLY" style heading into usage steps.
     */
    fun parseShortDescription(html: String?): ShortDescription {
        val benefits = mutableListOf<String>()
        val usage = mutableListOf<String>()
        var inUsage = false
        var label: String? = null
        val items = mutableListOf<String>()

        fun flushLabel() {
            val pending = label ?: return
            if (items.isNotEmpty()) benefits += "$pending: ${items.joinToString(", ")}"
            label = null
            items.clear()
        }

        for (line in HtmlText.lines(html)) {
            val point = cleanPoint(DESCRIPTION_LABEL.replace(line.text, ""))
            when {
                point.isEmpty() -> Unit
                USAGE_HEADING.matches(point) -> {
                    flushLabel()
                    inUsage = true
                }
                inUsage -> usage += point
                !line.listItem && LABEL.matches(point) -> {
                    flushLabel()
                    label = point.dropLast(1).trim()
                }
                label != null && line.listItem -> items += point
                label != null && items.isEmpty() -> {
                    items += point
                    flushLabel()
                }
                else -> {
                    flushLabel()
                    benefits += point
                }
            }
        }
        flushLabel()
        val b = benefits.distinct().take(MAX_POINTS)
        val u = usage.distinct().take(MAX_POINTS)
        return ShortDescription((b + u).joinToString("\n"), b, u)
    }

    /** Extracts the packaging table and any real prose from a product's long description. */
    fun parseDescription(html: String?): Description {
        if (html.isNullOrBlank()) return Description(PackagingTable.EMPTY, "")
        // The ball-valve page publishes its whole table as escaped text (&lt;table…).
        val source = if (ESCAPED_TABLE.containsMatchIn(html)) HtmlText.decodeEntities(html) else html
        val match = TABLE.find(source) ?: return Description(PackagingTable.EMPTY, prose(HtmlText.chunks(source)))
        val table = parseTable(match.groupValues[1])
        val recovered = mutableListOf<List<String>>()
        val leftover = mutableListOf<String>()
        for (chunk in HtmlText.chunks(source.substring(0, match.range.first))) {
            val row = strandedRow(chunk, table)
            if (row != null) recovered += row else leftover += chunk
        }
        leftover += HtmlText.chunks(source.substring(match.range.last + 1))
        val packaging = if (recovered.isEmpty()) table else table.copy(rows = recovered + table.rows)
        return Description(packaging, prose(leftover))
    }

    private fun parseTable(inner: String): PackagingTable {
        // Split on row boundaries instead of matching <tr>…</tr> pairs: the Teflon tape
        // tables close their data row without ever opening it.
        val rows = ROW_BOUNDARY.split(inner).mapNotNull { chunk ->
            CELL.findAll(chunk).map { cellText(it.groupValues[1]) }.toList()
                .takeIf { cells -> cells.any { it.isNotEmpty() } }
        }
        if (rows.isEmpty()) return PackagingTable.EMPTY
        val hasHeader = rows[0].any { it.equals("size", ignoreCase = true) }
        val headers = if (hasHeader) rows[0] else DEFAULT_HEADERS.take(rows[0].size)
        val body = (if (hasHeader) rows.drop(1) else rows)
            .filter { it != headers }
            .map { row -> List(headers.size) { i -> row.getOrElse(i) { "" } } }
        return if (body.isEmpty()) PackagingTable.EMPTY else PackagingTable(headers, body)
    }

    /**
     * Recovers a first row published as a paragraph above its table, e.g.
     * `<p><b>118 ml Tin</b>24144</p>`: the size, then Inner and Master Carton run together.
     * Accepted only when exactly one split uses an Inner Carton value from the same table and
     * divides the Master Carton evenly; anything ambiguous is left out rather than guessed.
     */
    private fun strandedRow(chunk: String, table: PackagingTable): List<String>? {
        if (table.headers.size != 3) return null
        val nodes = HtmlText.textNodes(chunk)
        if (nodes.size != 2) return null
        val (size, digits) = nodes
        if (size[0] !in '0'..'9' || digits.length > 12 || digits.any { it !in '0'..'9' }) return null
        val innerValues = table.rows.map { it[1] }.toSet()
        val candidates = (1 until digits.length).mapNotNull { i ->
            val inner = digits.substring(0, i)
            val master = digits.substring(i)
            if (inner !in innerValues || master[0] == '0') return@mapNotNull null
            val a = inner.toLong()
            val b = master.toLong()
            if (a > 0 && b >= a && b % a == 0L) listOf(size, inner, master) else null
        }
        return candidates.singleOrNull()
    }

    /** Keeps genuine sentences; drops fragments such as "g+" left beside a table. */
    private fun prose(chunks: List<String>): String = chunks
        .map { TextFixes.apply(HtmlText.inlineText(it)) }
        .filter { t -> t.split(' ').count { it.isNotEmpty() } >= 4 && t.count { it.isLetter() } >= 15 }
        .joinToString("\n")

    private fun cellText(html: String): String = TextFixes.cell(HtmlText.inlineText(html, tagSeparator = " ").trim('`', ' '))

    private fun cleanPoint(s: String): String =
        TextFixes.apply(TRAILING.replace(SPACE_BEFORE_PUNCT.replace(BULLET.replace(s, ""), "$1"), "")).trim()
}
