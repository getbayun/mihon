// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED

/** What went wrong, in words that Mihon shows to the person. */
class BayunException(
    message: String,
) : IOException(message)

/** Talks to the server that the device is connected to. */
class BayunApi(
    private val store: DeviceStore,
    client: OkHttpClient,
) {
    private val pairing = Mutex()

    /** Adds the token to requests for the server, also for images that Mihon loads by itself. */
    val client: OkHttpClient = client.newBuilder().addInterceptor(::authorize).build()

    /** The address of the server. Uses a new link first, if there is one. */
    suspend fun server(): HttpUrl {
        // Many requests can start together, and the code works only once.
        pairing.withLock {
            store.newLink?.let { connect(it) }
            store.connection?.let { if (it.profile == null) chooseProfile(it) }
        }
        val connection = store.connection ?: throw BayunException(NOT_CONNECTED)
        return connection.server.toHttpUrl()
    }

    /** One part of the list of series. Without a query, all of them. */
    suspend fun series(
        query: String,
        cursor: String?,
    ): Listing<Series> =
        get("series") {
            // The server refuses an empty query (ADR-0071).
            if (query.isNotBlank()) addQueryParameter("q", query)
            if (cursor != null) addQueryParameter("cursor", cursor)
        }

    suspend fun series(id: String): SeriesDetails = get("series/$id")

    /** All works of a series, in the order of reading. */
    suspend fun works(seriesId: String): List<Work> {
        val works = mutableListOf<Work>()
        var cursor: String? = null
        do {
            val part: Listing<Work> =
                get("works") {
                    addQueryParameter("series_id", seriesId)
                    addQueryParameter("limit", LARGEST_PART)
                    cursor?.let { addQueryParameter("cursor", it) }
                }
            works += part.items
            cursor = part.nextCursor
        } while (cursor != null)
        return works
    }

    /** The addresses of the pages of a work, in its first edition that has pages. */
    suspend fun pages(workId: String): List<String> {
        val editions = get<WorkEditions>("works/$workId").editions
        for (id in editions.flatMap { it.renditions }.map { it.id }) {
            val rendition = get<Rendition>("renditions/$id")
            if ("pages" !in rendition.capabilities) continue
            val address = server().newBuilder().addPathSegments("api/v1/renditions/$id/pages/")
            return rendition.pages.indices.map { address.build().resolve("$it").toString() }
        }
        throw BayunException(NO_PAGES)
    }

    private suspend inline fun <reified T> get(
        path: String,
        parameters: HttpUrl.Builder.() -> Unit = {},
    ): T {
        val url =
            server()
                .newBuilder()
                .addPathSegments("api/v1/$path")
                .apply(parameters)
                .build()
        return send(Request.Builder().url(url).build()) { read<T>(it) }
    }

    private suspend fun connect(text: String) {
        val link = ServerLink.parse(text)
        if (link == null) {
            store.dropLink()
            throw BayunException(WRONG_LINK)
        }
        val body = json.encodeToString(Pairing(link.code)).toRequestBody(JSON_TYPE)
        val url =
            link.server
                .newBuilder()
                .addPathSegments("api/v1/tokens/pair")
                .build()
        val answer =
            send(
                Request
                    .Builder()
                    .url(url)
                    .post(body)
                    .build(),
            ) { response ->
                if (response.code == HTTP_UNAUTHORIZED) null else read<NewToken>(response)
            }
        if (answer == null) {
            store.dropLink()
            throw BayunException(USED_LINK)
        }
        store.saveConnection(Connection(link.server.toString(), answer.token))
    }

    /**
     * A link from the Bayun app can be for the whole account, and then the server wants to know who reads
     * (ADR-0032). Mihon has nobody to ask, so only an account with one profile will do.
     */
    private suspend fun chooseProfile(connection: Connection) {
        val url =
            connection.server
                .toHttpUrl()
                .newBuilder()
                .addPathSegments("api/v1/profiles")
                .build()
        val profiles =
            send(Request.Builder().url(url).build()) { response ->
                // A device for one profile can't see the list, and doesn't have to name its profile.
                if (response.code == HTTP_FORBIDDEN) null else read<Listing<Profile>>(response).items
            }
        if (profiles != null && profiles.size != 1) throw BayunException(MANY_PROFILES)
        store.saveProfile(profiles?.single()?.id.orEmpty())
    }

    private fun authorize(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val connection = store.connection
        // The token of one server must never reach another one.
        if (connection == null || !request.url.isOn(connection.server.toHttpUrl())) {
            return chain.proceed(request)
        }
        val signed = request.newBuilder().header("Authorization", "Bearer ${connection.token}")
        if (!connection.profile.isNullOrEmpty()) signed.header("X-Profile-Id", connection.profile)
        return chain.proceed(signed.build())
    }

    private suspend fun <T> send(
        request: Request,
        read: (Response) -> T,
    ): T = runInterruptible(Dispatchers.IO) { client.newCall(request).execute().use(read) }

    private inline fun <reified T> read(response: Response): T {
        val text = response.body.string()
        if (!response.isSuccessful) throw BayunException(problem(response.code, text))
        return try {
            json.decodeFromString<T>(text)
        } catch (_: SerializationException) {
            throw BayunException(NOT_BAYUN)
        }
    }

    private companion object {
        /** The server can send more than this version knows (ADR-0071). */
        val json = Json { ignoreUnknownKeys = true }
        val JSON_TYPE = "application/json".toMediaType()

        /** The largest `limit` that the server accepts (ADR-0071). */
        const val LARGEST_PART = "200"

        const val NOT_CONNECTED = "Paste the link from your server in the settings of this extension"
        const val WRONG_LINK = "This isn't a link from a Bayun server"
        const val USED_LINK = "This link was already used or is older than 10 minutes. Create a new one on your server"
        const val DISCONNECTED = "The server doesn't know this device any more. Connect it with a new link"
        const val MANY_PROFILES = "This link is for all profiles. Create a new one for the profile that reads in Mihon"
        const val NO_PAGES = "Mihon can't show this format"
        const val NOT_BAYUN = "This address isn't a Bayun server, or its version doesn't fit this extension"

        fun problem(
            status: Int,
            text: String,
        ): String {
            if (status == HTTP_UNAUTHORIZED) return DISCONNECTED
            return try {
                val problem = json.decodeFromString<Problem>(text)
                problem.detail ?: problem.title
            } catch (_: SerializationException) {
                // A proxy in front of the server can answer too.
                "The server answered with the error $status"
            }
        }

        fun HttpUrl.isOn(server: HttpUrl) = scheme == server.scheme && host == server.host && port == server.port
    }
}
