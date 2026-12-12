package com.weldrite.content.store

import com.weldrite.content.html.HtmlText
import com.weldrite.content.html.ProductHtml
import com.weldrite.content.model.Category
import com.weldrite.content.model.Product
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The public, read-only WooCommerce Store API on weldrite.in. Responses carry many more
 * fields; only those the app uses are modelled (unknown keys are ignored when decoding).
 */
object StoreApi {
    const val BASE_URL = "https://weldrite.in/"
    const val PRODUCTS_PATH = "wp-json/wc/store/v1/products"
    const val CATEGORIES_PATH = "wp-json/wc/store/v1/products/categories"

    /** The Store API caps per_page at 100. */
    const val PAGE_SIZE = 100
}

@Serializable
data class StoreProduct(
    val id: Int,
    val name: String? = null,
    val slug: String? = null,
    val sku: String? = null,
    val permalink: String? = null,
    @SerialName("short_description") val shortDescription: String? = null,
    val description: String? = null,
    val images: List<StoreImage> = emptyList(),
    val categories: List<StoreTerm> = emptyList(),
)

@Serializable
data class StoreImage(
    val src: String? = null,
    val thumbnail: String? = null,
)

@Serializable
data class StoreTerm(
    val id: Int,
    val name: String? = null,
    val slug: String? = null,
)

@Serializable
data class StoreCategory(
    val id: Int,
    val name: String? = null,
    val slug: String? = null,
    val count: Int = 0,
)

/** The one mapping from a Store API product to an app [Product], shared by app and tooling. */
fun StoreProduct.toProduct(): Product {
    val category = categories.firstOrNull()
    val image = images.firstOrNull()
    val short = ProductHtml.parseShortDescription(shortDescription)
    val long = ProductHtml.parseDescription(description)
    return Product(
        id = id,
        slug = slug.orEmpty(),
        name = HtmlText.text(name),
        sku = sku.orEmpty(),
        categorySlug = category?.slug.orEmpty().ifEmpty { "other" },
        categoryName = HtmlText.text(category?.name).ifEmpty { "Other" },
        imageUrl = image?.src.orEmpty(),
        thumbnailUrl = image?.thumbnail.orEmpty().ifEmpty { image?.src.orEmpty() },
        permalink = permalink.orEmpty(),
        summary = short.summary,
        benefits = short.benefits,
        usage = short.usage,
        packaging = long.packaging,
        description = long.prose,
    )
}

fun StoreCategory.toCategory(): Category =
    Category(id = id, slug = slug.orEmpty(), name = HtmlText.text(name), productCount = count)
