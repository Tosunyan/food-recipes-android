package com.tosunyan.foodrecipes.network.api

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private const val Mask = "***"

/**
 * Normalized names (see [isSensitiveName]) of query parameters, JSON fields and `name=value` pairs
 * whose values are never logged, besides names ending with one of [SensitiveNameSuffixes].
 */
private val SensitiveNames = setOf("key", "auth", "authorization", "passwd")

/** Suffixes that make a normalized name sensitive, e.g. `x-api-key`, `accessToken`. */
private val SensitiveNameSuffixes = listOf("token", "secret", "password", "apikey")

private val UrlSchemes = listOf("https://", "http://")

/** Characters that usually end a sentence or close brackets/quotes around a value in text. */
private const val TrailingPunctuation = ".,;:!?)]}>'\""

/** A run of non-whitespace characters, i.e. a word of free text. */
private val WordRegex = Regex("""\S+""")

/**
 * Returns whether the value named by this string must not be logged. The name is compared
 * lowercase and without `-` and `_`, so `api-key`, `api_key` and `apiKey` are all matched.
 */
private fun String.isSensitiveName(): Boolean {
    val normalized = lowercase().filterNot { it == '-' || it == '_' }

    return normalized in SensitiveNames || SensitiveNameSuffixes.any(normalized::endsWith)
}

private fun isNameChar(char: Char): Boolean = char.isLetterOrDigit() || char == '_' || char == '-'

/**
 * Replaces the [secrets] (e.g. the API key) and the values of sensitive names with `***` in logs.
 *
 * A secret is masked only where it stands alone, so a short key such as `1` doesn't mangle ids
 * like `52771`: as a whole URL path segment or query parameter value, as a whole JSON value, or in
 * free text (including JSON strings) as a token not adjacent to letters or digits.
 */
internal class SecretMasker(secrets: List<String>) {

    private val secrets = secrets.filter(String::isNotBlank).toSet()

    fun maskUrl(url: HttpUrl): HttpUrl {
        val builder = url.newBuilder()
        url.pathSegments.forEachIndexed { index, segment ->
            if (segment in secrets) builder.setPathSegment(index, Mask)
        }

        val queryValues = (0 until url.querySize).map { index ->
            val name = url.queryParameterName(index)
            val value = url.queryParameterValue(index)
            name to if (name.isSensitiveName() || value in secrets) Mask else value
        }
        if (queryValues.any { (_, value) -> value == Mask }) {
            builder.query(null)
            queryValues.forEach { (name, value) -> builder.addQueryParameter(name, value) }
        }

        return builder.build()
    }

    /** Masks sensitive fields at any depth and values that equal a secret. */
    fun maskJson(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> JsonObject(
            element.mapValues { (name, value) ->
                if (name.isSensitiveName()) JsonPrimitive(Mask) else maskJson(value)
            },
        )
        is JsonArray -> JsonArray(element.map(::maskJson))
        JsonNull -> element
        is JsonPrimitive -> when {
            element.content in secrets -> JsonPrimitive(Mask)
            element.isString -> JsonPrimitive(maskText(element.content))
            else -> element
        }
    }

    /**
     * Masks free text such as exception messages word by word: URLs structurally (see [maskUrl]),
     * the values of sensitive `name=value` pairs, and standalone secrets.
     */
    fun maskText(text: String): String {
        return WordRegex.replace(text) { maskWord(it.value) }
    }

    private fun maskWord(word: String): String {
        val urlStart = UrlSchemes.map { word.indexOf(it) }.filter { it >= 0 }.minOrNull()
        if (urlStart != null) {
            val candidate = word.substring(urlStart).trimEnd { it in TrailingPunctuation }
            val url = candidate.toHttpUrlOrNull()
            if (url != null) {
                val prefix = word.substring(0, urlStart)
                val suffix = word.substring(urlStart + candidate.length)

                // The URL is the value of a sensitive pair (`token=https://…`), so mask it whole.
                if (prefix.endsWithSensitiveAssignment()) {
                    return maskPairs(prefix) + word.takeLastWhile { it in TrailingPunctuation }
                }

                val maskedUrl = maskUrl(url).takeIf { it != url }?.toString() ?: candidate

                return maskPairs(prefix) + maskStandaloneSecrets(maskedUrl) + maskPairs(suffix)
            }
        }

        return maskPairs(word)
    }

    private fun String.endsWithSensitiveAssignment(): Boolean {
        if (!endsWith('=')) return false

        return dropLast(1).takeLastWhile(::isNameChar).isSensitiveName()
    }

    /** Masks `name=value` pairs separated by `&`, as in `token=abc&page=2`. */
    private fun maskPairs(text: String): String {
        return text.split('&').joinToString("&") { pair ->
            val name = pair.substringBefore('=', missingDelimiterValue = "")
                .takeLastWhile(::isNameChar)

            if (name.isSensitiveName()) {
                val trailing = pair.substringAfter('=').takeLastWhile { it in TrailingPunctuation }

                maskStandaloneSecrets(pair.substringBefore('=')) + "=" + Mask + trailing
            } else {
                maskStandaloneSecrets(pair)
            }
        }
    }

    private fun maskStandaloneSecrets(text: String): String {
        return secrets.fold(text) { result, secret -> result.maskStandalone(secret) }
    }

    /** Masks occurrences of [secret] that aren't next to a letter or digit. */
    private fun String.maskStandalone(secret: String): String = buildString {
        val text = this@maskStandalone
        var start = 0
        var index = text.indexOf(secret)

        while (index >= 0) {
            val end = index + secret.length
            val isStandalone = text.getOrNull(index - 1)?.isLetterOrDigit() != true &&
                text.getOrNull(end)?.isLetterOrDigit() != true

            append(text, start, index)
            append(if (isStandalone) Mask else secret)
            start = end
            index = text.indexOf(secret, start)
        }

        append(text, start, text.length)
    }
}
