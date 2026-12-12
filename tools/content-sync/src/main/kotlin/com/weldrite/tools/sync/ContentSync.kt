package com.weldrite.tools.sync

import com.weldrite.content.ContentJson
import com.weldrite.content.model.Brochure
import com.weldrite.content.model.Product
import com.weldrite.content.model.SiteContent
import com.weldrite.content.store.StoreApi
import com.weldrite.content.store.StoreCategory
import com.weldrite.content.store.StoreProduct
import com.weldrite.content.store.toCategory
import com.weldrite.content.store.toProduct
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit

data class Options(
    /** Report what would change and exit 1 if the bundled content is stale; write nothing. */
    val check: Boolean = false,
    /** Rebuild from the saved API snapshot instead of the network (e.g. after editing curated.json). */
    val offline: Boolean = false,
    val skipImages: Boolean = false,
    /** Re-download every curated image even when the asset already exists. */
    val refreshImages: Boolean = false,
)

/**
 * Rebuilds app/src/main/assets/content.json from curated.json plus the live WooCommerce
 * catalogue, bundles product thumbnails and site images, and saves the API responses as test
 * fixtures for the parser's regression tests.
 */
class ContentSync(private val root: File, private val http: Http, private val log: (String) -> Unit) {

    private val curatedFile = root.resolve("tools/content-sync/curated.json")
    private val assetsDir = root.resolve("app/src/main/assets")
    private val contentFile = assetsDir.resolve("content.json")
    private val fixturesDir = root.resolve("content/src/test/resources/store")
    private val json = ContentJson.default

    /** Runs the sync and returns the process exit code. */
    fun run(options: Options): Int {
        val curated = json.decodeFromString(CuratedFile.serializer(), curatedFile.readText())
        val (rawProducts, rawCategories) = if (options.offline) readSnapshot() else fetchCatalogue()
        if (rawProducts.isEmpty()) {
            log("error: the Store API returned no products; refusing to replace the bundled catalogue")
            return EXIT_ERROR
        }
        val products = rawProducts.map { it.toProduct() }
        val categories = rawCategories.map { it.toCategory() }.filter { it.productCount > 0 }
        log("Catalogue: ${products.size} products in ${categories.size} categories")

        val findings = validate(curated, products, categories)
        findings.warnings.forEach { log("warning: $it") }
        findings.errors.forEach { log("error: $it") }

        val previous = contentFile.takeIf { it.exists() }
            ?.let { runCatching { json.decodeFromString(SiteContent.serializer(), it.readText()) }.getOrNull() }
        val brochures = if (options.offline) keepKnownSizes(curated.brochures, previous) else checkBrochures(curated.brochures)
        val sameCatalogue = previous != null && previous.products == products && previous.categories == categories
        val next = SiteContent(
            syncedAt = if (sameCatalogue) previous!!.syncedAt else Instant.now().truncatedTo(ChronoUnit.SECONDS).toString(),
            company = curated.company,
            contact = curated.contact,
            heroSlides = curated.heroSlides,
            groups = curated.groups,
            applications = curated.applications,
            categories = categories,
            products = products,
            brochures = brochures,
            certifications = curated.certifications,
            dealers = curated.dealers,
        )

        val changes = describeChanges(previous, next)
        log(if (changes.isEmpty()) "Bundled content is up to date." else "Changes:\n  " + changes.joinToString("\n  "))
        if (options.check) return if (changes.isEmpty() && findings.errors.isEmpty()) EXIT_OK else EXIT_STALE
        if (findings.errors.isNotEmpty()) return EXIT_ERROR

        contentFile.parentFile.mkdirs()
        contentFile.writeText(ContentJson.pretty.encodeToString(SiteContent.serializer(), next) + "\n")
        if (!options.offline) writeSnapshot(rawProducts, rawCategories)
        if (!options.skipImages && !options.offline) {
            bundleProductThumbnails(products, previous?.products.orEmpty())
            bundleCuratedImages(curated.images, options.refreshImages)
        }
        log("Wrote ${contentFile.relativeTo(root)}")
        return EXIT_OK
    }

    private fun fetchCatalogue(): Pair<List<StoreProduct>, List<StoreCategory>> {
        val products = mutableListOf<StoreProduct>()
        for (page in 1..MAX_PAGES) {
            val url = "${StoreApi.BASE_URL}${StoreApi.PRODUCTS_PATH}?per_page=${StoreApi.PAGE_SIZE}&page=$page"
            val batch = json.decodeFromString(ListSerializer(StoreProduct.serializer()), http.getText(url))
            products += batch
            if (batch.size < StoreApi.PAGE_SIZE) break
        }
        val categoriesUrl = "${StoreApi.BASE_URL}${StoreApi.CATEGORIES_PATH}?per_page=${StoreApi.PAGE_SIZE}"
        val categories = json.decodeFromString(ListSerializer(StoreCategory.serializer()), http.getText(categoriesUrl))
        return products to categories
    }

    private fun readSnapshot(): Pair<List<StoreProduct>, List<StoreCategory>> {
        val products = json.decodeFromString(ListSerializer(StoreProduct.serializer()), fixturesDir.resolve("products.json").readText())
        val categories = json.decodeFromString(ListSerializer(StoreCategory.serializer()), fixturesDir.resolve("categories.json").readText())
        return products to categories
    }

    /** Saves the API responses (only the modelled fields) for the parser regression tests. */
    private fun writeSnapshot(products: List<StoreProduct>, categories: List<StoreCategory>) {
        fixturesDir.mkdirs()
        fixturesDir.resolve("products.json")
            .writeText(ContentJson.pretty.encodeToString(ListSerializer(StoreProduct.serializer()), products) + "\n")
        fixturesDir.resolve("categories.json")
            .writeText(ContentJson.pretty.encodeToString(ListSerializer(StoreCategory.serializer()), categories) + "\n")
    }

    /** Fills in each brochure's size and reports dead links and PDFs missing from curated.json. */
    private fun checkBrochures(brochures: List<Brochure>): List<Brochure> {
        val checked = brochures.map { brochure ->
            val size = http.contentLength(brochure.url)
            if (size == null) log("warning: brochure '${brochure.title}' is unreachable: ${brochure.url}")
            brochure.copy(sizeBytes = size ?: brochure.sizeBytes)
        }
        runCatching {
            val media = json.decodeFromString(
                ListSerializer(MediaItem.serializer()),
                http.getText("${StoreApi.BASE_URL}wp-json/wp/v2/media?mime_type=application/pdf&per_page=100&_fields=source_url,date"),
            )
            val known = brochures.map { it.url }.toSet()
            media.filter { it.sourceUrl !in known }
                .forEach { log("warning: PDF on the site but not in curated.json brochures: ${it.sourceUrl} (${it.date.take(10)})") }
        }.onFailure { log("warning: could not list the site's PDFs: ${it.message}") }
        return checked
    }

    private fun keepKnownSizes(brochures: List<Brochure>, previous: SiteContent?): List<Brochure> {
        val sizes = previous?.brochures.orEmpty().associate { it.url to it.sizeBytes }
        return brochures.map { it.copy(sizeBytes = sizes[it.url] ?: it.sizeBytes) }
    }

    /** Bundles a small thumbnail per product so the catalogue has images offline. */
    private fun bundleProductThumbnails(products: List<Product>, previous: List<Product>) {
        val dir = assetsDir.resolve(PRODUCT_THUMBNAILS)
        val oldImages = previous.associate { it.id to it.imageUrl }
        var written = 0
        for (product in products) {
            val file = dir.resolve("${product.id}.jpg")
            if (product.imageUrl.isBlank() || (file.exists() && oldImages[product.id] == product.imageUrl)) continue
            runCatching {
                Images.write(Images.scaleToWidth(Images.decode(http.get(product.imageUrl)), THUMBNAIL_WIDTH), file)
                written++
            }.onFailure { log("warning: thumbnail for '${product.name}' failed: ${it.message}") }
        }
        val keep = products.map { "${it.id}.jpg" }.toSet()
        dir.listFiles().orEmpty().filter { it.name !in keep }.forEach {
            it.delete()
            log("Removed thumbnail ${it.name} (product no longer listed)")
        }
        log("Product thumbnails: $written updated, ${products.size} total")
    }

    private fun bundleCuratedImages(images: List<ImageSource>, refresh: Boolean) {
        var written = 0
        for (image in images) {
            val file = assetsDir.resolve(image.asset)
            if (file.exists() && !refresh) continue
            runCatching {
                Images.write(Images.scaleToWidth(Images.decode(http.get(image.url)), image.maxWidth), file)
                written++
            }.onFailure { log("error: could not bundle ${image.asset} from ${image.url}: ${it.message}") }
        }
        log("Site images: $written updated, ${images.size} total")
    }

    @Serializable
    private data class MediaItem(
        @SerialName("source_url") val sourceUrl: String,
        val date: String = "",
    )

    companion object {
        const val EXIT_OK = 0
        const val EXIT_STALE = 1
        const val EXIT_ERROR = 2
        const val PRODUCT_THUMBNAILS = "images/products"
        private const val THUMBNAIL_WIDTH = 480
        private const val MAX_PAGES = 20
    }
}
