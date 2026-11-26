package com.weldrite.content.model

import kotlinx.serialization.Serializable

/** A Weldrite product as shown in the app, parsed from the weldrite.in catalogue. */
@Serializable
data class Product(
    val id: Int,
    val slug: String,
    val name: String,
    val sku: String = "",
    val categorySlug: String,
    val categoryName: String,
    /** Full-size product photo on weldrite.in. */
    val imageUrl: String = "",
    /** Smaller rendition from the site, used when no bundled thumbnail exists. */
    val thumbnailUrl: String = "",
    val permalink: String = "",
    /** All description lines, for search and sharing. */
    val summary: String = "",
    val benefits: List<String> = emptyList(),
    /** Application steps, e.g. TankSeal's "HOW TO APPLY"; empty for most products. */
    val usage: List<String> = emptyList(),
    val packaging: PackagingTable = PackagingTable.EMPTY,
    /** Prose from the long description; the site currently publishes none. */
    val description: String = "",
)

/** A WooCommerce product category, e.g. CPVC or Teflon Tape. */
@Serializable
data class Category(
    val id: Int,
    val slug: String,
    val name: String,
    val productCount: Int,
)

/**
 * One of the six product groups in weldrite.in's menu. Groups bundle related categories:
 * "Solvent Cements" covers CPVC, UPVC, PVC, ABS and Primer.
 */
@Serializable
data class ProductGroup(
    val slug: String,
    val name: String,
    val description: String,
    val categorySlugs: List<String>,
    /** Image path inside the app's assets. */
    val image: String,
    val webUrl: String,
)
