package com.weldrite.app.data.repository

import com.weldrite.app.data.seed.SeedSource
import com.weldrite.content.model.Brochure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.sink
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

sealed interface DownloadState {
    data object NotDownloaded : DownloadState
    data class Downloading(val bytesRead: Long, val totalBytes: Long) : DownloadState {
        val fraction: Float? get() = if (totalBytes > 0) (bytesRead.toFloat() / totalBytes).coerceIn(0f, 1f) else null
    }
    data class Downloaded(val file: File) : DownloadState
    data class Failed(val message: String) : DownloadState
}

data class BrochureItem(val brochure: Brochure, val state: DownloadState)

/**
 * Downloads brochures into app storage for offline reading. Downloads run in the application
 * scope, so they continue while the user leaves the Downloads screen.
 */
class BrochureRepository(
    private val seed: SeedSource,
    private val client: OkHttpClient,
    private val directory: File,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val inProgress = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    private val filesVersion = MutableStateFlow(0)
    private val jobs = ConcurrentHashMap<String, Job>()

    val brochures: List<Brochure> get() = seed.content.brochures

    fun observe(): Flow<List<BrochureItem>> = combine(inProgress, filesVersion) { active, _ ->
        brochures.map { brochure ->
            val file = fileFor(brochure)
            BrochureItem(brochure, active[brochure.id] ?: if (file.exists()) DownloadState.Downloaded(file) else DownloadState.NotDownloaded)
        }
    }.flowOn(io)

    fun downloadedFile(id: String): File? = brochures.firstOrNull { it.id == id }?.let(::fileFor)?.takeIf { it.exists() }

    fun download(id: String) {
        val brochure = brochures.firstOrNull { it.id == id } ?: return
        if (jobs[id]?.isActive == true) return
        jobs[id] = scope.launch(io) {
            val target = fileFor(brochure)
            val partial = File(target.path + ".part")
            setState(id, DownloadState.Downloading(0, brochure.sizeBytes))
            try {
                fetch(brochure, partial)
                check(isPdf(partial)) { "The file is not a PDF" }
                directory.mkdirs()
                check(partial.renameTo(target)) { "Could not save the brochure" }
                setState(id, null)
                filesVersion.update { it + 1 }
            } catch (e: CancellationException) {
                partial.delete()
                setState(id, null)
                throw e
            } catch (e: Exception) {
                partial.delete()
                setState(id, DownloadState.Failed(e.message ?: "Download failed"))
            } finally {
                jobs.remove(id)
            }
        }
    }

    fun cancel(id: String) {
        jobs.remove(id)?.cancel()
    }

    fun delete(id: String) {
        brochures.firstOrNull { it.id == id }?.let { fileFor(it).delete() }
        setState(id, null)
        filesVersion.update { it + 1 }
    }

    private suspend fun fetch(brochure: Brochure, partial: File) {
        directory.mkdirs()
        val call = client.newCall(Request.Builder().url(brochure.url).build())
        // A blocked read cannot see coroutine cancellation, so cancel the call itself.
        coroutineContext[Job]?.invokeOnCompletion { cause -> if (cause != null) call.cancel() }
        call.execute().use { response ->
            check(response.isSuccessful) { "The server answered ${response.code}" }
            val body = response.body
            val total = body.contentLength().takeIf { it > 0 } ?: brochure.sizeBytes
            body.source().use { source ->
                partial.sink().buffer().use { sink ->
                    var read = 0L
                    var reported = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = source.read(sink.buffer, CHUNK)
                        if (n == -1L) break
                        sink.emitCompleteSegments()
                        read += n
                        if (read - reported >= REPORT_EVERY) {
                            setState(brochure.id, DownloadState.Downloading(read, total))
                            reported = read
                        }
                    }
                }
            }
        }
    }

    private fun setState(id: String, state: DownloadState?) = inProgress.update { current ->
        if (state == null) current - id else current + (id to state)
    }

    private fun fileFor(brochure: Brochure) = File(directory, "${brochure.id}.pdf")

    private fun isPdf(file: File): Boolean =
        file.length() > 4 && file.inputStream().use { input -> ByteArray(4).also(input::read).contentEquals("%PDF".toByteArray()) }

    private companion object {
        const val CHUNK = 64L * 1024
        const val REPORT_EVERY = 128L * 1024
    }
}
