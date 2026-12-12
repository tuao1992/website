package com.weldrite.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.room.withTransaction
import com.weldrite.app.core.Config
import com.weldrite.app.core.SearchText
import com.weldrite.app.data.local.CategoryEntity
import com.weldrite.app.data.local.ProductEntity
import com.weldrite.app.data.local.WeldriteDatabase
import com.weldrite.app.data.local.toCategory
import com.weldrite.app.data.local.toProduct
import com.weldrite.app.data.preferences.CatalogFreshness
import com.weldrite.app.data.preferences.UserPreferences
import com.weldrite.app.data.remote.StoreService
import com.weldrite.app.data.seed.SeedSource
import com.weldrite.content.model.Category
import com.weldrite.content.model.Product
import com.weldrite.content.model.ProductGroup
import com.weldrite.content.store.StoreApi
import com.weldrite.content.store.toCategory
import com.weldrite.content.store.toProduct
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.concurrent.TimeUnit

enum class SortOrder { RECOMMENDED, NAME_ASC, NAME_DESC, NEWEST }

data class CatalogFilter(
    val groupSlug: String? = null,
    val categorySlug: String? = null,
    val query: String = "",
    val sort: SortOrder = SortOrder.RECOMMENDED,
)

/** A product group with the number of products currently in it. */
data class GroupSummary(val group: ProductGroup, val productCount: Int)

sealed interface RefreshResult {
    data object Updated : RefreshResult
    data object AlreadyFresh : RefreshResult
    data class Failed(val error: Throwable) : RefreshResult
}

/**
 * Single source of truth for the catalogue, offline first: Room is seeded from the bundled
 * snapshot, the UI observes Room, and refreshes from the live Store API update it in place.
 */
class CatalogRepository(
    private val db: WeldriteDatabase,
    private val service: StoreService,
    private val seed: SeedSource,
    private val preferences: UserPreferences,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val products = db.productDao()
    private val categories = db.categoryDao()
    private val refreshLock = Mutex()

    val groups: List<ProductGroup> get() = seed.content.groups

    val catalogFreshness: Flow<CatalogFreshness?> = preferences.catalogFreshness

    fun group(slug: String): ProductGroup? = groups.firstOrNull { it.slug == slug }

    fun groupForCategory(categorySlug: String): ProductGroup? = groups.firstOrNull { categorySlug in it.categorySlugs }

    fun pagedProducts(filter: CatalogFilter): Flow<PagingData<Product>> {
        val tokens = SearchText.tokens(filter.query)
        return Pager(PagingConfig(pageSize = Config.PAGE_SIZE, enablePlaceholders = false)) {
            products.pagingSource(
                groupSlug = filter.groupSlug,
                categorySlug = filter.categorySlug,
                t1 = tokens.getOrElse(0) { "" },
                t2 = tokens.getOrElse(1) { "" },
                t3 = tokens.getOrElse(2) { "" },
                t4 = tokens.getOrElse(3) { "" },
                sort = filter.sort.name,
            )
        }.flow.map { page -> page.map(ProductEntity::toProduct) }
    }

    fun observeProduct(slug: String): Flow<Product?> = products.observeBySlug(slug).map { it?.toProduct() }

    suspend fun related(product: Product, limit: Int = 8): List<Product> {
        val groupSlug = groupForCategory(product.categorySlug)?.slug ?: OTHER_GROUP
        return products.related(product.slug, product.categorySlug, groupSlug, limit).map { it.toProduct() }
    }

    fun observeNewest(limit: Int): Flow<List<Product>> = products.observeNewest(limit).map { list -> list.map { it.toProduct() } }

    fun observeCategories(): Flow<List<Category>> = categories.observeAll().map { list -> list.map { it.toCategory() } }

    fun observeGroupSummaries(): Flow<List<GroupSummary>> = products.observeGroupCounts().map { counts ->
        val bySlug = counts.associate { it.groupSlug to it.total }
        groups.map { GroupSummary(it, bySlug[it.slug] ?: 0) }
    }

    /**
     * Loads the bundled snapshot when the cache is empty or older than the snapshot shipped in
     * this version of the app (e.g. right after an update).
     */
    suspend fun ensureSeeded(): Unit = withContext(io) {
        refreshLock.withLock {
            val content = seed.content
            val bundledAt = runCatching { Instant.parse(content.syncedAt).toEpochMilli() }.getOrDefault(0L)
            val current = preferences.catalogFreshnessNow()
            if (products.count() > 0 && current != null && current.updatedAtMillis >= bundledAt) return@withLock
            replaceCatalog(content.products, content.categories)
            preferences.setCatalogFreshness(CatalogFreshness(bundledAt, fromLiveSite = false))
        }
    }

    /** Refreshes from weldrite.in unless the cache is younger than [Config.CATALOG_MAX_AGE_HOURS]. */
    suspend fun refresh(force: Boolean = false): RefreshResult = withContext(io) {
        refreshLock.withLock {
            val freshness = preferences.catalogFreshnessNow()
            val maxAge = TimeUnit.HOURS.toMillis(Config.CATALOG_MAX_AGE_HOURS)
            if (!force && freshness != null && freshness.fromLiveSite && clock() - freshness.updatedAtMillis < maxAge) {
                return@withLock RefreshResult.AlreadyFresh
            }
            runCatching {
                val live = fetchAllProducts()
                val liveCategories = service.categories().map { it.toCategory() }.filter { it.productCount > 0 }
                // Never replace a working catalogue with an empty response.
                check(live.isNotEmpty()) { "The website returned no products" }
                replaceCatalog(live, liveCategories)
                preferences.setCatalogFreshness(CatalogFreshness(clock(), fromLiveSite = true))
            }.fold(onSuccess = { RefreshResult.Updated }, onFailure = { RefreshResult.Failed(it) })
        }
    }

    private suspend fun fetchAllProducts(): List<Product> {
        val all = mutableListOf<Product>()
        for (page in 1..MAX_PAGES) {
            val batch = service.products(page = page)
            all += batch.map { it.toProduct() }
            if (batch.size < StoreApi.PAGE_SIZE) break
        }
        return all
    }

    private suspend fun replaceCatalog(items: List<Product>, cats: List<Category>) {
        val groupNames = groups.associate { it.slug to it.name }
        val productEntities = items.mapIndexed { index, product ->
            val groupSlug = groupForCategory(product.categorySlug)?.slug ?: OTHER_GROUP
            product.toEntity(groupSlug, SearchText.index(product, groupNames[groupSlug].orEmpty()), index)
        }
        val categoryEntities = cats.mapIndexed { index, c ->
            CategoryEntity(c.id, c.slug, c.name, c.productCount, groupForCategory(c.slug)?.slug ?: OTHER_GROUP, index)
        }
        db.withTransaction {
            products.upsertAll(productEntities)
            products.deleteNotIn(productEntities.map { it.id })
            if (categoryEntities.isNotEmpty()) {
                categories.upsertAll(categoryEntities)
                categories.deleteNotIn(categoryEntities.map { it.id })
            }
        }
    }

    private fun Product.toEntity(groupSlug: String, searchText: String, position: Int) = ProductEntity(
        id = id, slug = slug, name = name, sku = sku, categorySlug = categorySlug, categoryName = categoryName,
        groupSlug = groupSlug, imageUrl = imageUrl, thumbnailUrl = thumbnailUrl, permalink = permalink,
        summary = summary, benefits = benefits, usage = usage, packaging = packaging, description = description,
        searchText = " $searchText ", sortName = name.lowercase(), position = position,
    )

    companion object {
        /** Group for products whose category is not in any website menu group yet. */
        const val OTHER_GROUP = "other"
        private const val MAX_PAGES = 20
    }
}
