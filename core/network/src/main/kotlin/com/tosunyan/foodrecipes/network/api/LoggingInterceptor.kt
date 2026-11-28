package com.tosunyan.foodrecipes.network.api

import com.tosunyan.foodrecipes.common.logging.Logger
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import kotlin.time.measureTimedValue

/**
 * Logs API calls at the given [level] without leaking secrets: the [secrets] (e.g. the API key)
 * and the values of sensitive query parameters and JSON fields are logged as `***` (see
 * [SecretMasker]).
 */
class LoggingInterceptor(
    private val logger: Logger,
    private val level: LogLevel,
    baseUrl: String,
    secrets: List<String> = emptyList(),
) : Interceptor {

    private val masker = SecretMasker(secrets)

    private val maskedBaseUrl = baseUrl.toHttpUrlOrNull()?.let(masker::maskUrl)?.toString()
        ?: masker.maskText(baseUrl)

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (level == LogLevel.None) return chain.proceed(request)

        val call = "${request.method} ${request.url.toLoggableEndpoint()}"

        logger.info(RequestTag, "→ $call")

        val (response, duration) = measureTimedValue {
            try {
                chain.proceed(request)
            } catch (e: Exception) {
                val reason = listOfNotNull(e::class.simpleName, e.message?.let(masker::maskText))
                    .joinToString(": ")
                logger.error(ResponseTag, "✕ $call failed: $reason")
                throw e
            }
        }

        // A peeked body is already read (and decompressed), so its length is always known.
        val body = if (level == LogLevel.Body) response.peekBody(Long.MAX_VALUE) else null
        val size = body?.contentLength() ?: response.transferredBodySize()
        val loggableBody = body?.string()?.takeIf(String::isNotEmpty)?.let(::maskBody)

        val message = buildString {
            append("← ${response.code} $call (${duration.inWholeMilliseconds}ms")
            size?.let { append(", $it-byte body") }
            append(")")
            loggableBody?.let { append("\n").append(it) }
        }
        logger.info(ResponseTag, message)

        return response
    }

    /**
     * Returns the part after `baseUrl` (e.g. `lookup.php?i=1`), which also drops the API key path
     * segment. URLs outside `baseUrl` (another host or path) fall back to their path and query.
     * Secrets and sensitive query values are masked in both cases.
     */
    private fun HttpUrl.toLoggableEndpoint(): String {
        val url = masker.maskUrl(this)
        val text = url.toString()
        if (text.startsWith(maskedBaseUrl)) return text.removePrefix(maskedBaseUrl)

        val query = url.encodedQuery?.let { "?$it" }.orEmpty()

        return url.encodedPath.removePrefix("/") + query
    }

    /**
     * Returns the body size as sent by the server, or `null` if unknown. When OkHttp decompresses a
     * gzip body itself, the body has no length, so this falls back to the network response's
     * `Content-Length` (the compressed size), which servers such as TheMealDB often omit too.
     */
    private fun Response.transferredBodySize(): Long? {
        return body.contentLength().takeIf { it >= 0 }
            ?: networkResponse?.header("Content-Length")?.toLongOrNull()?.takeIf { it >= 0 }
    }

    /** Masks secrets in [body], and if it's JSON, also sensitive fields at any depth. */
    private fun maskBody(body: String): String {
        val json = try {
            Json.parseToJsonElement(body)
        } catch (_: SerializationException) {
            null
        }

        return json?.let(masker::maskJson)?.toString() ?: masker.maskText(body)
    }

    private companion object {

        const val RequestTag = "ApiRequest"
        const val ResponseTag = "ApiResponse"
    }
}
