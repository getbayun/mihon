// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BayunApiTest {
    private val server = MockWebServer()
    private val store = MemoryStore()
    private val api = BayunApi(store, OkHttpClient())

    @BeforeEach
    fun start() = server.start()

    @AfterEach
    fun stop() = server.close()

    private fun answer(
        status: Int,
        body: String,
    ) = server.enqueue(MockResponse(code = status, body = body))

    private fun connect() = store.saveConnection(Connection(server.url("/").toString(), "secret", ""))

    private fun failure(block: suspend () -> Unit): String {
        val exception = assertThrows<BayunException> { runBlocking { block() } }
        return exception.message.orEmpty()
    }

    @Test
    fun `requests that start together use the code once`() =
        runBlocking {
            store.saveLink(server.url("/connect").toString() + "#K7QP-2M9X")
            answer(201, """{"token":"secret","device":{"id":"1"}}""")
            answer(403, "{}")

            List(5) { async { api.server() } }.awaitAll()

            assertEquals(2, server.requestCount)
            val request = server.takeRequest()
            assertEquals("POST /api/v1/tokens/pair HTTP/1.1", request.requestLine)
            assertEquals("""{"code":"K7QP-2M9X"}""", request.body?.utf8())
            assertEquals(Connection(server.url("/").toString(), "secret", ""), store.connection)
            assertNull(store.newLink)
        }

    @Test
    fun `the only profile of the account reads`() =
        runBlocking {
            store.saveConnection(Connection(server.url("/").toString(), "secret"))
            answer(200, """{"items":[{"id":"7","name":"Ada"}],"next_cursor":null}""")
            repeat(2) { answer(200, """{"items":[],"next_cursor":null}""") }

            repeat(2) { api.series("", null) }

            assertEquals("GET /api/v1/profiles HTTP/1.1", server.takeRequest().requestLine)
            repeat(2) { assertEquals("7", server.takeRequest().headers["X-Profile-Id"]) }
        }

    @Test
    fun `a link for many profiles isn't enough`() {
        store.saveConnection(Connection(server.url("/").toString(), "secret"))
        answer(200, """{"items":[{"id":"7","name":"Ada"},{"id":"8","name":"Jan"}],"next_cursor":null}""")

        assertTrue("for all profiles" in failure { api.series("", null) })
        assertNull(store.connection?.profile)
    }

    @Test
    fun `a used link leaves the old connection`() {
        connect()
        store.saveLink(server.url("/connect").toString() + "#K7QP-2M9X")
        answer(401, """{"type":"about:blank","title":"Unauthorized","status":401,"detail":null}""")

        assertTrue("already used" in failure { api.server() })
        assertNull(store.newLink)
        assertEquals("secret", store.connection?.token)
    }

    @Test
    fun `a link waits when the server has a problem`() {
        store.saveLink(server.url("/connect").toString() + "#K7QP-2M9X")
        answer(502, "<html>Bad gateway</html>")

        assertEquals("The server answered with the error 502", failure { api.server() })
        assertTrue(store.newLink != null)
    }

    @Test
    fun `without a link the person learns what to do`() {
        assertTrue("Paste the link" in failure { api.server() })
    }

    @Test
    fun `a search asks for the typed text`() =
        runBlocking {
            connect()
            answer(200, """{"items":[{"id":"7","title":"Senvar","cover":null,"new":1}],"next_cursor":"x y"}""")
            answer(200, """{"items":[],"next_cursor":null}""")

            val listing = api.series("sen & var", null)
            api.series("", listing.nextCursor)

            assertEquals("Senvar", listing.items.single().title)
            assertEquals("GET /api/v1/series?q=sen%20%26%20var HTTP/1.1", server.takeRequest().requestLine)
            assertEquals("GET /api/v1/series?cursor=x%20y HTTP/1.1", server.takeRequest().requestLine)
        }

    @Test
    fun `all parts of a long series are read`() =
        runBlocking {
            connect()
            val work = """{"title":"","number":null,"number_unit":null,"published":null"""
            answer(200, """{"items":[$work,"id":"1"}],"next_cursor":"x"}""")
            answer(200, """{"items":[$work,"id":"2"}],"next_cursor":null}""")

            assertEquals(listOf("1", "2"), api.works("7").map { it.id })
            server.takeRequest()
            assertEquals("GET /api/v1/works?series_id=7&limit=200&cursor=x HTTP/1.1", server.takeRequest().requestLine)
        }

    @Test
    fun `the first edition with pages is opened`() =
        runBlocking {
            connect()
            answer(200, """{"editions":[{"renditions":[{"id":"3"}]},{"renditions":[{"id":"4"},{"id":"5"}]}]}""")
            answer(200, """{"capabilities":["file"],"pages":[]}""")
            val size = """{"width":null,"height":null}"""
            answer(200, """{"capabilities":["pages"],"pages":[$size,$size]}""")

            val expected = (0..1).map { server.url("/api/v1/renditions/4/pages/$it").toString() }
            assertEquals(expected, api.pages("9"))
        }

    @Test
    fun `the person sees why a request failed`() {
        connect()
        answer(404, """{"type":"about:blank","title":"Not found","status":404,"detail":null}""")
        assertEquals("Not found", failure { api.series("", null) })
        answer(401, "{}")
        assertTrue("new link" in failure { api.series("", null) })
        answer(200, "<html>Welcome</html>")
        assertTrue("isn't a Bayun server" in failure { api.series("", null) })
    }

    @Test
    fun `only the connected server gets the token`() {
        connect()
        MockWebServer().use { other ->
            other.start()
            for (target in listOf(server, other)) {
                target.enqueue(MockResponse())
                val request = Request.Builder().url(target.url("/image")).build()
                api.client
                    .newCall(request)
                    .execute()
                    .close()
            }
            assertEquals("Bearer secret", server.takeRequest().headers["Authorization"])
            assertNull(other.takeRequest().headers["Authorization"])
        }
    }
}

private class MemoryStore : DeviceStore {
    override var connection: Connection? = null
        private set
    override var newLink: String? = null
        private set

    override fun saveLink(link: String) {
        newLink = link
    }

    override fun dropLink() {
        newLink = null
    }

    override fun saveConnection(connection: Connection) {
        this.connection = connection
        newLink = null
    }

    override fun saveProfile(profile: String) {
        connection = connection?.copy(profile = profile)
    }
}
