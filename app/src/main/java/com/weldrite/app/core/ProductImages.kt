package com.weldrite.app.core

import com.weldrite.app.data.seed.SeedSource
import com.weldrite.content.model.Product

/**
 * Chooses image sources: a bundled thumbnail while it still matches the product's live photo
 * (instant and offline), otherwise the site's own thumbnail, cached by Coil after first use.
 */
class ProductImages(private val seed: SeedSource) {

    private val bundledPhotos: Map<Int, String> by lazy {
        val ids = seed.bundledThumbnailIds
        seed.content.products.filter { it.id in ids }.associate { it.id to it.imageUrl }
    }

    fun thumbnail(product: Product): String =
        if (bundledPhotos[product.id] == product.imageUrl) asset("${Config.PRODUCT_THUMBNAIL_DIR}/${product.id}.jpg")
        else product.thumbnailUrl.ifBlank { product.imageUrl }

    /** The bundled thumbnail, if any: a placeholder while the full photo loads or when offline. */
    fun placeholder(product: Product): String? =
        if (product.id in seed.bundledThumbnailIds) asset("${Config.PRODUCT_THUMBNAIL_DIR}/${product.id}.jpg") else null

    fun full(product: Product): String = product.imageUrl.ifBlank { thumbnail(product) }

    companion object {
        fun asset(path: String) = "file:///android_asset/$path"
    }
}
