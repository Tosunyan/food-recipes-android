package com.tosunyan.foodrecipes.network.api

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Base64

private const val Mask = "***"

private const val AuthorizationName = "authorization"

/**
 * Normalized names (see [isSensitiveName]) of query parameters, JSON fields and `name=value` pairs
 * whose values are never logged, besides names ending with one of [SensitiveNameSuffixes].
 */
private val SensitiveNames = setOf("key", "auth", AuthorizationName, "passwd")

/** Suffixes that make a normalized name sensitive, e.g. `x-api-key`, `accessToken`. */
private val SensitiveNameSuffixes = listOf("token", "secret", "password", "apikey")

private val UrlSchemes = listOf("https://", "http://")

/** Characters that usually open brackets or quotes around a value in text. */
private const val LeadingPunctuation = "([{<'\""

/** Characters that usually end a sentence or close brackets/quotes around a value in text. */
private const val TrailingPunctuation = ".,;:!?)]}>'\""

/** A run of non-whitespace characters, i.e. a word of free text. */
private val WordRegex = Regex("""\S+""")

/**
 * An authorization label and its separator, as in `Authorization: `, `x-authorization=` or
 * `"authorization" : `: the label, an optional closing quote, then `:` or `=` (group 1) with
 * optional spaces or tabs around it. The label must not follow a letter or digit, so
 * `preauthorization` isn't matched while `Proxy-Authorization` and `x_authorization` are.
 */
private val AuthorizationLabelRegex = Regex(
    """(?<![\p{L}\p{N}])$AuthorizationName["']?[ \t]*([:=])[ \t]*""",
    RegexOption.IGNORE_CASE,
)

/** Authorization scheme followed by a token credential in free text, as in `Bearer abc`. */
private const val BearerScheme = "bearer"

/** Authorization scheme followed by a Base64 `user:password` credential, as in `Basic dXM6cA==`. */
private const val BasicScheme = "basic"

/**
 * Lowercase authorization schemes. After `authorization=` one of them followed by a space starts a
 * header-like value that runs to the end of the line, as in `Authorization=Bearer abc`.
 */
private val AuthorizationSchemes = setOf(
    BearerScheme,
    BasicScheme,
    "digest",
    "token",
    "oauth",
    "apikey",
    "negotiate",
)

/** The leading Base64 run of a word, as in `dXNlcjpwYXNz` of `dXNlcjpwYXNz",`. */
private val Base64PrefixRegex = Regex("""^[A-Za-z0-9+/]+={0,2}""")

/**
 * The leading token68 run of a word (RFC 7235 Bearer token characters), as in `a.b-c` of
 * `a.b-c",`. A trailing `.` is dropped separately since it usually ends a sentence.
 */
private val Token68PrefixRegex = Regex("""^[A-Za-z0-9._~+/-]+=*""")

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
 * Returns whether this Base64 text is a Basic credential: it decodes to printable `user:password`
 * text as UTF-8 or as ISO-8859-1 (the OkHttp `Credentials.basic()` default). Ordinary words such
 * as `recipe` or `plan` don't decode to such text.
 */
private fun String.isBasicCredential(): Boolean {
    val bytes = runCatching { Base64.getDecoder().decode(this) }.getOrNull() ?: return false

    return listOf(Charsets.UTF_8, Charsets.ISO_8859_1).any { charset ->
        val decoded = bytes.toString(charset)
        ':' in decoded && decoded.none { it.isISOControl() || it == '\uFFFD' }
    }
}

/**
 * Returns the range of the authorization value that starts at [start] after a [separator]:
 * - a quoted value up to its closing quote (or the end of the line if it's missing);
 * - after `:` (a header) or a scheme (see [AuthorizationSchemes]) the rest of the line;
 * - otherwise, as in a query `authorization=abc&page=2`, up to whitespace or `&`.
 *
 * Trailing whitespace isn't part of the value.
 */
private fun String.authorizationValueRange(start: Int, separator: Char): IntRange {
    val lineEnd = indexOfAny(charArrayOf('\r', '\n'), start).takeIf { it >= 0 } ?: length
    val quote = getOrNull(start)?.takeIf { it == '"' || it == '\'' }
    if (quote != null) {
        val closing = indexOf(quote, start + 1).takeIf { it in 0 until lineEnd } ?: lineEnd
        return start + 1 until closing
    }

    val wordEnd = (start until lineEnd).firstOrNull { this[it].isWhitespace() || this[it] == '&' }
        ?: lineEnd
    val isSchemeFirst = substring(start, wordEnd).lowercase() in AuthorizationSchemes &&
        getOrNull(wordEnd).let { it == ' ' || it == '\t' }
    var end = if (separator == ':' || isSchemeFirst) lineEnd else wordEnd
    while (end > start && this[end - 1].isWhitespace()) end--

    return start until end
}

/** Masks the values after authorization labels (see [AuthorizationLabelRegex]). */
private fun maskAuthorizationValues(text: String): String = buildString {
    var end = 0
    AuthorizationLabelRegex.findAll(text).forEach { label ->
        if (label.range.first < end) return@forEach

        val separator = label.groupValues[1].single()
        val value = text.authorizationValueRange(label.range.last + 1, separator)
        if (!value.isEmpty()) {
            append(text, end, value.first)
            append(Mask)
            end = value.last + 1
        }
    }
    append(text, end, text.length)
}

/**
 * Returns the range of the credential in [word] if [previous] ends with a `Bearer` or `Basic`
 * scheme, or `null` if there is none. The scheme is matched on the trailing letters of the
 * previous word, so it may follow a quote or separator, as in `"Bearer abc"`. The range excludes
 * surrounding quotes and punctuation. After `Basic`, which is also an ordinary word, only a Basic
 * credential (see [isBasicCredential]) counts.
 */
private fun schemeCredentialRange(previous: String?, word: String): IntRange? {
    val scheme = previous?.takeLastWhile(Char::isLetter)?.lowercase() ?: return null
    val start = word.indexOfFirst { it !in LeadingPunctuation }.takeIf { it >= 0 } ?: return null
    val rest = word.substring(start)
    val credential = when (scheme) {
        BearerScheme -> Token68PrefixRegex.find(rest)?.value?.trimEnd('.')
        BasicScheme -> Base64PrefixRegex.find(rest)?.value?.takeIf { it.isBasicCredential() }
        else -> null
    }
    if (credential.isNullOrEmpty()) return null

    return start until start + credential.length
}

/**
 * Replaces the [secrets] (e.g. the API key), URL user info, authorization credentials and the
 * values of sensitive names with `***` in logs.
 *
 * A secret is masked only where it stands alone, so a short key such as `1` doesn't mangle ids
 * like `52771`: as a whole URL path segment or JSON value, or in query parameter values and free
 * text (including JSON strings) as a token not adjacent to letters or digits.
 */
internal class SecretMasker(secrets: List<String>) {

    private val secrets = secrets.filter(String::isNotBlank).toSet()

    fun maskUrl(url: HttpUrl): HttpUrl {
        val builder = url.newBuilder().username("").password("")
        url.pathSegments.forEachIndexed { index, segment ->
            if (segment in secrets) builder.setPathSegment(index, Mask)
        }

        val queryValues = (0 until url.querySize).map { index ->
            val name = url.queryParameterName(index)
            val value = url.queryParameterValue(index)
            name to if (name.isSensitiveName()) Mask else value?.let(::maskStandaloneSecrets)
        }
        val isQueryMasked = queryValues.withIndex()
            .any { (index, pair) -> pair.second != url.queryParameterValue(index) }
        if (isQueryMasked) {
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
     * Masks free text such as exception messages: the values after authorization labels (see
     * [maskAuthorizationValues]), then word by word the credential after a `Bearer` or `Basic`
     * scheme (see [schemeCredentialRange]), URLs structurally (see [maskUrl]), the values of
     * sensitive `name=value` pairs, and standalone secrets.
     */
    fun maskText(text: String): String {
        val unlabeled = maskAuthorizationValues(text)
        val words = WordRegex.findAll(unlabeled).toList()

        return buildString {
            var end = 0
            words.forEachIndexed { index, match ->
                append(unlabeled, end, match.range.first)
                val word = match.value
                val credential = schemeCredentialRange(words.getOrNull(index - 1)?.value, word)
                if (credential == null) {
                    append(maskWord(word))
                } else {
                    append(word, 0, credential.first)
                    append(Mask)
                    append(maskWord(word.substring(credential.last + 1)))
                }
                end = match.range.last + 1
            }
            append(unlabeled, end, unlabeled.length)
        }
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
