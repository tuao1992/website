package com.weldrite.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.weldrite.app.core.SearchText
import com.weldrite.app.data.local.WeldriteDatabase
import com.weldrite.app.data.preferences.UserPreferences
import com.weldrite.app.data.remote.NetworkModule
import com.weldrite.app.data.repository.CatalogFilter
import com.weldrite.app.data.repository.CatalogRepository
import com.weldrite.app.data.repository.RefreshResult
import com.weldrite.app.data.repository.SortOrder
import com.weldrite.app.data.seed.SeedSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.TimeUnit

/** The offline-first catalogue against a fake weldrite.in. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class CatalogRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val server = MockWebServer()
    private val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seed by lazy { SeedSource(context) }
    private lateinit var db: WeldriteDatabase
    private lateinit var repo: CatalogRepository
    private var now = 1_800_000_000_000L

    @Before
    fun setUp() {
        server.start()
        db = Room.inMemoryDatabaseBuilder(context, WeldriteDatabase::class.java).build()
        val prefs = UserPreferences(PreferenceDataStoreFactory.create(scope = storeScope) { File(tmp.root, "test.preferences_pb") })
        val service = NetworkModule.storeService(OkHttpClient(), server.url("/").toString())
        repo = CatalogRepository(db, service, seed, prefs, clock = { now })
    }

    @After
    fun tearDown() {
        db.close()
        server.close()
        storeScope.cancel()
    }

    private suspend fun all(filter: CatalogFilter = CatalogFilter()) =
        repo.pagedProducts(filter).asSnapshot { appendScrollWhile { true } }

    private fun json(body: String) = MockResponse.Builder().addHeader("Content-Type", "application/json").body(body).build()

    private fun products(count: Int, startId: Int = 1) = (startId until startId + count).joinToString(",", "[", "]") { id ->
        """{"id":$id,"name":"Live product $id","slug":"live-$id","permalink":"https://weldrite.in/product/live-$id/",""" +
            """"short_description":"<p>Solvent Cement,<br/>For Potable Water</p>","description":"",""" +
            """"images":[{"src":"https://weldrite.in/$id.png","thumbnail":"https://weldrite.in/$id-300.png"}],""" +
            """"categories":[{"id":43,"name":"CPVC","slug":"cpvc"}]}"""
    }

    private val categories = """[{"id":43,"name":"CPVC","slug":"cpvc","count":5}]"""

    @Test
    fun `seeds the bundled catalogue once`() = runTest {
        repo.ensureSeeded()
        repo.ensureSeeded()
        assertEquals(seed.content.products.size, all().size)
    }

    @Test
    fun `filters by range, category and every search word, and sorts`() = runTest {
        repo.ensureSeeded()
        val teflon = all(CatalogFilter(groupSlug = "teflon-tape"))
        assertTrue(teflon.isNotEmpty() && teflon.all { it.categorySlug == "teflon-tape" })
        val cpvc = all(CatalogFilter(groupSlug = "solvent-cements", categorySlug = "cpvc"))
        assertTrue(cpvc.isNotEmpty() && cpvc.all { it.categorySlug == "cpvc" })
        val search = all(CatalogFilter(query = "Potable 12"))
        assertTrue(search.any { it.slug == "cpvc-hd-yellow-956" })
        assertTrue(search.all { p -> SearchText.index(p, "").let { "potable" in it && "12" in it } })
        val names = all(CatalogFilter(sort = SortOrder.NAME_ASC)).map { it.name.lowercase() }
        assertEquals(names.sorted(), names)
    }

    @Test
    fun `refresh replaces the catalogue and drops products the site removed`() = runTest {
        repo.ensureSeeded()
        server.enqueue(json(products(2)))
        server.enqueue(json(categories))
        assertEquals(RefreshResult.Updated, repo.refresh(force = true))
        assertEquals(listOf("Live product 1", "Live product 2"), all().map { it.name }.sorted())
        assertEquals(true, repo.catalogFreshness.first()?.fromLiveSite)
    }

    @Test
    fun `an empty response never wipes the cache`() = runTest {
        repo.ensureSeeded()
        server.enqueue(json("[]"))
        server.enqueue(json(categories))
        assertTrue(repo.refresh(force = true) is RefreshResult.Failed)
        assertEquals(seed.content.products.size, all().size)
    }

    @Test
    fun `a fresh catalogue is not fetched again`() = runTest {
        server.enqueue(json(products(1)))
        server.enqueue(json(categories))
        repo.refresh(force = true)
        now += TimeUnit.HOURS.toMillis(1)
        assertEquals(RefreshResult.AlreadyFresh, repo.refresh())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `pages through catalogues larger than one API page`() = runTest {
        server.enqueue(json(products(100, startId = 1)))
        server.enqueue(json(products(5, startId = 101)))
        server.enqueue(json(categories))
        assertEquals(RefreshResult.Updated, repo.refresh(force = true))
        assertEquals(105, all().size)
        server.takeRequest()
        assertTrue(server.takeRequest().url.toString().contains("page=2"))
    }
}
