package com.weldrite.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.weldrite.app.data.repository.BrochureRepository
import com.weldrite.app.data.repository.DownloadState
import com.weldrite.app.data.seed.SeedSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Brochure downloads, with every brochure URL served by a local fake server. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class BrochureRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repo: BrochureRepository
    private lateinit var id: String

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().url(server.url(chain.request().url.encodedPath)).build()) }
            .build()
        repo = BrochureRepository(SeedSource(context), client, tmp.newFolder("brochures"), scope)
        id = repo.brochures.first().id
    }

    @After
    fun tearDown() {
        scope.cancel()
        server.close()
    }

    private fun awaitState(predicate: (DownloadState) -> Boolean): DownloadState = runBlocking {
        withTimeout(10_000) {
            repo.observe().map { list -> list.first { it.brochure.id == id }.state }.first(predicate)
        }
    }

    @Test
    fun `downloads a brochure for offline reading`() {
        server.enqueue(MockResponse.Builder().body("%PDF-1.7\n" + "x".repeat(300_000)).build())
        repo.download(id)
        val state = awaitState { it is DownloadState.Downloaded } as DownloadState.Downloaded
        assertTrue(state.file.readText().startsWith("%PDF"))
        assertEquals(state.file, repo.downloadedFile(id))
    }

    @Test
    fun `rejects an HTML page served instead of the PDF`() {
        server.enqueue(MockResponse.Builder().body("<html>Not found</html>").build())
        repo.download(id)
        val state = awaitState { it is DownloadState.Failed } as DownloadState.Failed
        assertEquals("The file is not a PDF", state.message)
        assertNull(repo.downloadedFile(id))
    }

    @Test
    fun `reports server errors`() {
        server.enqueue(MockResponse.Builder().code(404).build())
        repo.download(id)
        assertTrue(awaitState { it is DownloadState.Failed } is DownloadState.Failed)
        assertNull(repo.downloadedFile(id))
    }

    @Test
    fun `delete removes the offline copy`() {
        server.enqueue(MockResponse.Builder().body("%PDF-1.7 small").build())
        repo.download(id)
        awaitState { it is DownloadState.Downloaded }
        repo.delete(id)
        awaitState { it is DownloadState.NotDownloaded }
        assertNull(repo.downloadedFile(id))
    }
}
