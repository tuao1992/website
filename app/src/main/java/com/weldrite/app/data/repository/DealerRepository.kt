package com.weldrite.app.data.repository

import com.weldrite.app.core.Config
import com.weldrite.app.data.seed.SeedSource
import com.weldrite.content.ContentJson
import com.weldrite.content.model.Dealer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * Where to buy Weldrite. weldrite.in publishes no dealer list, so the app ships the head office
 * and can merge a remote directory once [Config.DEALERS_FEED_URL] points at one.
 */
class DealerRepository(
    private val seed: SeedSource,
    private val client: OkHttpClient,
    private val cacheFile: File,
    private val feedUrl: String = Config.DEALERS_FEED_URL,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val serializer = ListSerializer(Dealer.serializer())
    private val remote = MutableStateFlow<List<Dealer>?>(null)

    fun observe(): Flow<List<Dealer>> = remote.map { fetched ->
        val cached = fetched ?: readCache()
        (seed.content.dealers + cached).distinctBy { it.id }
    }

    /** Fetches the remote directory when one is configured; keeps the last good copy on failure. */
    suspend fun refresh(): Result<Unit> = withContext(io) {
        if (feedUrl.isBlank()) return@withContext Result.success(Unit)
        runCatching {
            client.newCall(Request.Builder().url(feedUrl).build()).execute().use { response ->
                check(response.isSuccessful) { "Dealer feed answered ${response.code}" }
                val dealers = ContentJson.default.decodeFromString(serializer, response.body.string())
                cacheFile.parentFile?.mkdirs()
                cacheFile.writeText(ContentJson.default.encodeToString(serializer, dealers))
                remote.value = dealers
            }
        }
    }

    private fun readCache(): List<Dealer> =
        runCatching { ContentJson.default.decodeFromString(serializer, cacheFile.readText()) }.getOrDefault(emptyList())
}
