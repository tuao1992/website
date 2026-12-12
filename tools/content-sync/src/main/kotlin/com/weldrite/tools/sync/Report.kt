package com.weldrite.tools.sync

import com.weldrite.content.model.Product
import com.weldrite.content.model.SiteContent

/** Human-readable differences between the bundled content and a freshly built one. */
fun describeChanges(previous: SiteContent?, next: SiteContent): List<String> {
    if (previous == null) return listOf("No bundled content yet: creating it (${next.products.size} products)")
    val changes = mutableListOf<String>()
    val before = previous.products.associateBy { it.id }
    val after = next.products.associateBy { it.id }
    for ((id, product) in after) {
        val old = before[id]
        when {
            old == null -> changes += "+ added    ${product.name} (#$id)"
            old != product -> changes += "~ changed  ${product.name} (#$id): ${changedFields(old, product).joinToString()}"
        }
    }
    for ((id, product) in before) if (id !in after) changes += "- removed  ${product.name} (#$id)"
    if (previous.categories != next.categories) changes += "~ categories updated"
    if (previous.brochures != next.brochures) changes += "~ brochures updated"
    val curatedBefore = listOf(previous.company, previous.contact, previous.heroSlides, previous.groups, previous.applications, previous.certifications, previous.dealers)
    val curatedAfter = listOf(next.company, next.contact, next.heroSlides, next.groups, next.applications, next.certifications, next.dealers)
    if (curatedBefore != curatedAfter) changes += "~ curated content updated"
    return changes
}

private fun changedFields(old: Product, new: Product): List<String> = buildList {
    if (old.name != new.name) add("name")
    if (old.categorySlug != new.categorySlug) add("category")
    if (old.imageUrl != new.imageUrl || old.thumbnailUrl != new.thumbnailUrl) add("image")
    if (old.benefits != new.benefits || old.summary != new.summary) add("description")
    if (old.usage != new.usage) add("usage")
    if (old.packaging != new.packaging) add("packaging")
    if (old.description != new.description) add("prose")
    if (old.slug != new.slug || old.permalink != new.permalink || old.sku != new.sku) add("link/sku")
}
