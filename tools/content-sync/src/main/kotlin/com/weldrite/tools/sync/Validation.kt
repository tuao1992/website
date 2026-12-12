package com.weldrite.tools.sync

import com.weldrite.content.model.Category
import com.weldrite.content.model.Product

/** Problems found while combining curated content with the live catalogue. */
data class Findings(val errors: List<String>, val warnings: List<String>)

/** Cross-checks curated.json against the live catalogue so broken references never ship. */
fun validate(curated: CuratedFile, products: List<Product>, categories: List<Category>): Findings {
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()
    val categorySlugs = categories.map { it.slug }.toSet()
    val groupSlugs = curated.groups.map { it.slug }.toSet()
    val bundledAssets = curated.images.map { it.asset }.toSet()

    for (category in categories) {
        val owners = curated.groups.filter { category.slug in it.categorySlugs }
        when {
            owners.isEmpty() -> warnings += "Category '${category.name}' is in no group: add '${category.slug}' to a group in curated.json"
            owners.size > 1 -> errors += "Category '${category.slug}' is in several groups: ${owners.joinToString { it.slug }}"
        }
    }
    for (group in curated.groups) {
        group.categorySlugs.filter { it !in categorySlugs }
            .forEach { warnings += "Group '${group.slug}' lists '$it', which has no products on the site" }
        if (group.image !in bundledAssets) errors += "Group '${group.slug}' image ${group.image} is not in images[]"
    }
    for (slide in curated.heroSlides) {
        if (slide.image !in bundledAssets) errors += "Hero slide image ${slide.image} is not in images[]"
        slide.groupSlug?.let { if (it !in groupSlugs) errors += "Hero slide '${slide.title}' links unknown group '$it'" }
        slide.categorySlug?.let { if (it !in categorySlugs) errors += "Hero slide '${slide.title}' links unknown category '$it'" }
    }
    curated.applications.keys.filter { it !in categorySlugs }
        .forEach { warnings += "applications lists '$it', which has no products on the site" }
    categories.filter { it.slug !in curated.applications }
        .forEach { warnings += "Category '${it.name}' has no applications in curated.json" }
    if (curated.brochures.count { it.current } != 1) errors += "Exactly one brochure must be marked current"

    for (p in products) {
        if (p.name.isBlank() || p.slug.isBlank()) errors += "Product ${p.id} has no name or slug"
        if (p.imageUrl.isBlank()) warnings += "Product '${p.name}' has no image"
        if (p.benefits.isEmpty() && p.usage.isEmpty()) warnings += "Product '${p.name}' has no description lines"
    }
    products.groupBy { it.slug }.filterValues { it.size > 1 }
        .forEach { (slug, dupes) -> errors += "Duplicate product slug '$slug': ${dupes.map { it.id }}" }
    return Findings(errors, warnings)
}
