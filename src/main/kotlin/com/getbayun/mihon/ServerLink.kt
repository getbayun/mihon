// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** A link such as `https://bayun.example.org/connect#K7QP-2M9X` that connects a device once (ADR-0012). */
data class ServerLink(
    /** The address of the server, which ends with a slash. */
    val server: HttpUrl,
    val code: String,
) {
    companion object {
        /** Reads a pasted link. Returns nothing when it isn't one. */
        fun parse(text: String): ServerLink? {
            val url = text.trim().toHttpUrlOrNull()
            val code = url?.fragment
            if (url?.encodedPath != "/connect" || code.isNullOrBlank()) return null
            val server =
                HttpUrl
                    .Builder()
                    .scheme(url.scheme)
                    .host(url.host)
                    .port(url.port)
                    .build()
            return ServerLink(server, code)
        }
    }
}
