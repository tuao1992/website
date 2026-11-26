package com.weldrite.tools.sync

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

class HttpStatusException(val url: String, val status: Int) : IOException("HTTP $status for $url")

/** Minimal HTTP client for the sync tool: GET with retries, and HEAD for file sizes. */
class Http {
    private val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(30))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    fun get(url: String): ByteArray = withRetry {
        val response = client.send(request(url).GET().build(), HttpResponse.BodyHandlers.ofByteArray())
        if (response.statusCode() != 200) throw HttpStatusException(url, response.statusCode())
        response.body()
    }

    fun getText(url: String): String = get(url).toString(Charsets.UTF_8)

    /** Size of a remote file in bytes, or null when it cannot be fetched. */
    fun contentLength(url: String): Long? = runCatching {
        withRetry {
            val head = request(url).method("HEAD", HttpRequest.BodyPublishers.noBody()).build()
            val response = client.send(head, HttpResponse.BodyHandlers.discarding())
            if (response.statusCode() !in 200..299) throw HttpStatusException(url, response.statusCode())
            response.headers().firstValueAsLong("content-length").orElse(-1L).takeIf { it > 0 }
        }
    }.getOrNull()

    private fun request(url: String) = HttpRequest.newBuilder(URI(url))
        .timeout(Duration.ofSeconds(120))
        .header("User-Agent", USER_AGENT)

    /** Retries transient failures (network errors, 429, 5xx) with exponential backoff. */
    private fun <T> withRetry(block: () -> T): T {
        var delayMs = 1_000L
        repeat(ATTEMPTS) { attempt ->
            try {
                return block()
            } catch (e: IOException) {
                val permanent = e is HttpStatusException && e.status in 400..499 && e.status != 429
                if (permanent || attempt == ATTEMPTS - 1) throw e
                Thread.sleep(delayMs)
                delayMs *= 2
            }
        }
        error("unreachable")
    }

    private companion object {
        const val ATTEMPTS = 4
        const val USER_AGENT = "WeldriteContentSync/2.0 (+https://weldrite.in)"
    }
}
