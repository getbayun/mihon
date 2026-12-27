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

    private fun connect() = store.saveConnection(Connection(server.url("/").toString(), "secret"))

    private fun failure(block: suspend () -> Unit): String {
        val exception = assertThrows<BayunException> { runBlocking { block() } }
        return exception.message.orEmpty()
    }

    @Test
    fun `requests that start together use the code once`() =
        runBlocking {
            store.saveLink(server.url("/connect").toString() + "#K7QP-2M9X")
            answer(201, """{"token":"secret","device":{"id":"1"}}""")

            List(5) { async { api.server() } }.awaitAll()

            assertEquals(1, server.requestCount)
            val request = server.takeRequest()
            assertEquals("POST /api/v1/tokens/pair HTTP/1.1", request.requestLine)
            assertEquals("""{"code":"K7QP-2M9X"}""", request.body?.utf8())
            assertEquals(Connection(server.url("/").toString(), "secret"), store.connection)
            assertNull(store.newLink)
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
}
