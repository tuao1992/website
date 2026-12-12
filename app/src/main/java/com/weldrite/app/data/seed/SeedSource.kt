package com.weldrite.app.data.seed

import android.content.Context
import com.weldrite.app.core.Config
import com.weldrite.content.ContentJson
import com.weldrite.content.model.SiteContent

/**
 * Reads the bundled assets/content.json: the curated company content plus a catalogue
 * snapshot, so the app is complete offline from its first launch. Parsed once, off the main
 * thread (the first caller is the start-up seeding on Dispatchers.IO).
 */
class SeedSource(private val context: Context) {

    @Volatile private var cached: SiteContent? = null

    val content: SiteContent
        get() = cached ?: synchronized(this) {
            cached ?: context.assets.open(Config.CONTENT_ASSET).bufferedReader().use { reader ->
                ContentJson.default.decodeFromString(SiteContent.serializer(), reader.readText())
            }.also { cached = it }
        }

    /** Ids of products with a thumbnail bundled under assets/images/products. */
    val bundledThumbnailIds: Set<Int> by lazy {
        context.assets.list(Config.PRODUCT_THUMBNAIL_DIR).orEmpty()
            .mapNotNull { it.substringBefore('.').toIntOrNull() }
            .toSet()
    }
}
