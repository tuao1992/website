package com.weldrite.app.core

import com.weldrite.content.model.Product
import java.text.Normalizer
import java.util.Locale

/** Normalisation shared by the search index and search queries. */
object SearchText {
    private val MARKS = Regex("""\p{Mn}+""")
    private val NON_WORD = Regex("""[^\p{L}\p{N}]+""")

    /** Lower-case, accent-free words separated by single spaces. */
    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(MARKS, "")
            .lowercase(Locale.ROOT)
            .replace(NON_WORD, " ")
            .trim()

    /** Up to [max] distinct search tokens; every token must match for a product to be found. */
    fun tokens(query: String, max: Int = 4): List<String> =
        normalize(query).split(' ').filter { it.isNotEmpty() }.distinct().take(max)

    /** Everything a buyer might type to find [product]: name, category, group, claims, sizes. */
    fun index(product: Product, groupName: String): String = normalize(
        buildList {
            add(product.name)
            add(product.categoryName)
            add(groupName)
            add(product.sku)
            addAll(product.benefits)
            addAll(product.usage)
            addAll(product.packaging.rows.mapNotNull { it.firstOrNull() })
        }.joinToString(" "),
    )
}
