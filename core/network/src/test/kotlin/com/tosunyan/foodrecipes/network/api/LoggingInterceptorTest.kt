package com.tosunyan.foodrecipes.network.api

import com.tosunyan.foodrecipes.common.logging.Logger
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoggingInterceptorTest {

    private val logs = mutableListOf<String>()

    private val logger = object : Logger {

        override fun info(tag: String, message: String) {
            logs += message
        }

        override fun error(tag: String, message: String, throwable: Throwable?) {
            logs += message
        }
    }

    @Test
    fun `intercept logs endpoint relative to base url when level is basic`() {
        val client = client(LogLevel.Basic, body = """{"meals":[]}""")

        client.newCall(request("lookup.php?i=1")).execute().close()

        assertEquals("→ GET lookup.php?i=1", logs.first())
        assertTrue(logs.last().startsWith("← 200 GET lookup.php?i=1 ("), logs.last())
        assertFalse(logs.last().contains("meals"), "Basic level must not log the body")
    }

    @Test
    fun `intercept never logs api key when level is body`() {
        val client = client(LogLevel.Body, body = """{"token": "abc", "note": "$Key"}""")

        client.newCall(request("search.php?key=$Key&s=pie")).execute().close()

        assertEquals("→ GET search.php?key=***&s=pie", logs.first())
        assertFalse(logs.any { Key in it }, logs.toString())
        assertFalse(logs.any { "abc" in it }, logs.toString())
    }

    @Test
    fun `intercept masks sensitive json fields when they are nested`() {
        val body = """{"user": {"Password": "hunter2"}, "items": [{"auth": "x1", "id": 7}]}"""
        val client = client(LogLevel.Body, body = body)

        client.newCall(request("list.php")).execute().close()

        val expected = """{"user":{"Password":"***"},"items":[{"auth":"***","id":7}]}"""
        assertTrue(logs.last().endsWith("\n$expected"), logs.last())
    }

    @Test
    fun `intercept masks api key when url is outside base url`() {
        val client = client(LogLevel.Basic)
        val request = Request.Builder().url("https://other.test/$Key/list.php").build()

        client.newCall(request).execute().close()

        assertEquals("→ GET ***/list.php", logs.first())
        assertFalse(logs.any { Key in it }, logs.toString())
    }

    @Test
    fun `intercept masks api key when request fails`() {
        val client = failingClient("Unable to reach https://api.test/$Key/")

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        assertTrue(logs.last().startsWith("✕ GET list.php failed"), logs.last())
        assertFalse(logs.any { Key in it }, logs.toString())
    }

    @Test
    fun `intercept masks sensitive query values when request fails`() {
        val message = "Unable to reach https://api.test/list.php?token=private-value (token=other)"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: " +
            "Unable to reach https://api.test/list.php?token=*** (token=***)"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks api key when it is inside a json string`() {
        val client = client(LogLevel.Body, body = """{"error":"Invalid API key $Key."}""")

        client.newCall(request("list.php")).execute().close()

        assertTrue(logs.last().endsWith("""{"error":"Invalid API key ***."}"""), logs.last())
    }

    @Test
    fun `intercept masks api key when it is in url fragment or before sensitive pair`() {
        val message = "Failed https://h.test/x#$Key and $Key,token=x"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: " +
            "Failed https://h.test/x#*** and ***,token=***"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks whole url when it is the value of a sensitive pair`() {
        val client = failingClient("Rejected token=https://private.test/credential.")

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        assertEquals("✕ GET list.php failed: IOException: Rejected token=***.", logs.last())
        assertFalse(logs.any { "private.test" in it || "credential" in it }, logs.toString())
    }

    @Test
    fun `intercept masks api key when it is a token inside a query value`() {
        val client = client(LogLevel.Basic, key = ShortKey)

        client.newCall(request("search.php?s=1%20soup&i=52771", key = ShortKey)).execute().close()

        assertEquals("→ GET search.php?s=***%20soup&i=52771", logs.first())
    }

    @Test
    fun `intercept removes url user info when request fails`() {
        val message = "Unable to reach https://alice:pw@h.test/x or https://bob@h.test/y?token=t1"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: " +
            "Unable to reach https://h.test/x or https://h.test/y?token=***"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks authorization credentials when they are inside a json string`() {
        val body = """{"error":"Authorization: Bearer private-value",""" +
            """"note":"Basic recipe 52771","hint":"authorization: plain"}"""
        val client = client(LogLevel.Body, body = body)

        client.newCall(request("list.php")).execute().close()

        val expected = """{"error":"Authorization: ***",""" +
            """"note":"Basic recipe 52771","hint":"authorization: ***"}"""
        assertTrue(logs.last().endsWith("\n$expected"), logs.last())
    }

    @Test
    fun `intercept masks whole authorization value when body is not valid json`() {
        val body = """{"authorization":"Bearer abc", "id": "52771", "Authorization" : 'Token x y'"""
        val client = client(LogLevel.Body, body = body)

        client.newCall(request("list.php")).execute().close()

        val expected = """{"authorization":"***", "id": "52771", "Authorization" : '***'"""
        assertTrue(logs.last().endsWith("\n$expected"), logs.last())
    }

    @Test
    fun `intercept masks whole authorization value when request fails`() {
        val message = "Authorization:Bearer private-value\nAuthorization: Token abc def\n" +
            "Authorization=Bearer abc\nX-Authorization: ApiKey k1 \nAuthorization:\nok"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: Authorization:***\n" +
            "Authorization: ***\nAuthorization=***\nX-Authorization: *** \nAuthorization:\nok"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks whole authorization value when it contains quotes`() {
        val message = "Authorization: OAuth oauth_consumer_key=\"ck\", oauth_signature=\"sig\"\n" +
            "Authorization: Digest username=\"alice\", response=\"r1\"\n" +
            "Authorization: Bearer \"abc\"\nProxy-Authorization: Basic 'dXNlcjpwYXNz'"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: Authorization: ***\n" +
            "Authorization: ***\nAuthorization: ***\nProxy-Authorization: ***"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks only query authorization value when label is followed by equals`() {
        val message = "Failed https://h.test/x?authorization=abc&page=2 after 3 retries; " +
            "preauthorization: required before billing; id=52771"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: " +
            "Failed https://h.test/x?authorization=***&page=2 after 3 retries; " +
            "preauthorization: required before billing; id=52771"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks basic credentials when they are latin 1 or followed by symbols`() {
        val message = "Basic dXNlcjpw5HNz rejected, \"Basic dXNlcjpwYXNz\" and " +
            "Basic dXNlcjpwYXNz&token=t1; Basic dXNlcjpwYXNz;v=2"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: Basic *** rejected, " +
            "\"Basic ***\" and Basic ***&token=***; Basic ***;v=2"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept masks scheme credentials when request fails`() {
        val message = "Rejected basic dXNlcjpwYXNz, bearer abc. Basic plan, (Basic bjpq), " +
            "\"Bearer xyz\" Basic recipe 52771, Bearer"
        val client = failingClient(message)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        val expected = "✕ GET list.php failed: IOException: Rejected basic ***, bearer ***. " +
            "Basic plan, (Basic ***), \"Bearer ***\" Basic recipe 52771, Bearer"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept logs exception name only when it has no message`() {
        val client = failingClient(message = null)

        assertFailsWith<IOException> { client.newCall(request("list.php")).execute() }

        assertEquals("✕ GET list.php failed: IOException", logs.last())
    }

    @Test
    fun `intercept logs ids unchanged when api key is short`() {
        val body = """{"meals":[{"idMeal":"52771","strSource":"https://x.test/12/1"}]}"""
        val client = client(LogLevel.Body, body = body, key = ShortKey)

        client.newCall(request("lookup.php?i=12", key = ShortKey)).execute().close()

        assertEquals("→ GET lookup.php?i=12", logs.first())
        val expectedBody = """{"meals":[{"idMeal":"52771","strSource":"https://x.test/12/***"}]}"""
        assertTrue(logs.last().endsWith("\n$expectedBody"), logs.last())
    }

    @Test
    fun `intercept masks short api key when it is a path segment outside base url`() {
        val client = client(LogLevel.Basic, key = ShortKey)
        val request = Request.Builder().url("https://other.test/1/lookup.php?i=12").build()

        client.newCall(request).execute().close()

        assertEquals("→ GET ***/lookup.php?i=12", logs.first())
    }

    @Test
    fun `intercept masks short api key only on word boundaries when request fails`() {
        val message = "Timeout 1052 ms: https://other.test/1/lookup.php?i=12, key 1 rejected"
        val client = failingClient(message, key = ShortKey)

        assertFailsWith<IOException> {
            client.newCall(request("lookup.php?i=12", key = ShortKey)).execute()
        }

        val expected = "✕ GET lookup.php?i=12 failed: IOException: " +
            "Timeout 1052 ms: https://other.test/***/lookup.php?i=12, key *** rejected"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept logs whole body when it is long`() {
        val body = "x".repeat(100_000)
        val client = client(LogLevel.Body, body = body)

        client.newCall(request("list.php")).execute().close()

        assertTrue(logs.last().endsWith("\n$body"), "Body must not be truncated")
    }

    @Test
    fun `intercept masks sensitive json fields when names are hyphenated or camel case`() {
        val body = """{"x-api-key":"v1","accessToken":"v2","client_secret":"v3",""" +
            """"strMeal":"Pie","idMeal":"7","strCategoryThumb":"t","monkey":"m"}"""
        val client = client(LogLevel.Body, body = body)

        client.newCall(request("list.php")).execute().close()

        val expected = """{"x-api-key":"***","accessToken":"***","client_secret":"***",""" +
            """"strMeal":"Pie","idMeal":"7","strCategoryThumb":"t","monkey":"m"}"""
        assertTrue(logs.last().endsWith("\n$expected"), logs.last())
    }

    @Test
    fun `intercept masks sensitive query and text values when names are hyphenated`() {
        val client = failingClient("Rejected x-api-key=v1 and sessionToken=v2, turkey=v3")

        assertFailsWith<IOException> { client.newCall(request("list.php?api-key=v0")).execute() }

        assertEquals("→ GET list.php?api-key=***", logs.first())
        val expected = "✕ GET list.php?api-key=*** failed: IOException: " +
            "Rejected x-api-key=*** and sessionToken=***, turkey=v3"
        assertEquals(expected, logs.last())
    }

    @Test
    fun `intercept logs decoded body size when length is unknown and level is body`() {
        val client = client(LogLevel.Body, body = """{"meals":[]}""", isLengthKnown = false)

        client.newCall(request("list.php")).execute().close()

        assertMatches(Regex("""← 200 GET list\.php \(\d+ms, 12-byte body\)\n\{"meals":\[]}"""))
    }

    @Test
    fun `intercept logs compressed size when length is unknown and level is basic`() {
        val client = client(LogLevel.Basic, isLengthKnown = false, networkContentLength = 7)

        client.newCall(request("list.php")).execute().close()

        assertMatches(Regex("""← 200 GET list\.php \(\d+ms, 7-byte body\)"""))
    }

    @Test
    fun `intercept omits size when it is unknown and level is basic`() {
        val client = client(LogLevel.Basic, isLengthKnown = false)

        client.newCall(request("list.php")).execute().close()

        assertMatches(Regex("""← 200 GET list\.php \(\d+ms\)"""))
    }

    @Test
    fun `intercept logs no body when it is empty and length is unknown`() {
        val client = client(LogLevel.Body, body = "", isLengthKnown = false)

        client.newCall(request("list.php")).execute().close()

        assertMatches(Regex("""← 200 GET list\.php \(\d+ms, 0-byte body\)"""))
    }

    @Test
    fun `intercept logs nothing when level is none`() {
        val client = client(LogLevel.None)

        client.newCall(request("list.php")).execute().close()

        assertTrue(logs.isEmpty())
    }

    private fun assertMatches(expected: Regex, actual: String = logs.last()) {
        assertTrue(expected.matches(actual), "Expected <$actual> to match <$expected>.")
    }

    private fun request(endpoint: String, key: String = Key) = Request.Builder()
        .url("${baseUrl(key)}$endpoint")
        .build()

    private fun interceptor(level: LogLevel, key: String = Key) = LoggingInterceptor(
        logger = logger,
        level = level,
        baseUrl = baseUrl(key),
        secrets = listOf(key),
    )

    private fun failingClient(message: String?, key: String = Key) = OkHttpClient.Builder()
        .addInterceptor(interceptor(LogLevel.Basic, key))
        .addInterceptor { throw IOException(message) }
        .build()

    private fun client(
        level: LogLevel,
        body: String = "{}",
        key: String = Key,
        isLengthKnown: Boolean = true,
        networkContentLength: Long? = null,
    ) = OkHttpClient.Builder()
        .addInterceptor(interceptor(level, key))
        .addInterceptor(Interceptor { chain ->
            val mediaType = "application/json".toMediaType()
            val responseBody = if (isLengthKnown) {
                body.toResponseBody(mediaType)
            } else {
                Buffer().writeUtf8(body).asResponseBody(mediaType, contentLength = -1)
            }
            val networkResponse = networkContentLength?.let {
                response(chain.request())
                    .header("Content-Length", it.toString())
                    .build()
            }

            response(chain.request())
                .body(responseBody)
                .networkResponse(networkResponse)
                .build()
        })
        .build()

    private fun response(request: Request) = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("")

    private companion object {

        const val Key = "s3cr3tk3y"

        /** Like the TheMealDB test key, which also appears inside ids such as `52771`. */
        const val ShortKey = "1"

        fun baseUrl(key: String) = "https://api.test/$key/"
    }
}
