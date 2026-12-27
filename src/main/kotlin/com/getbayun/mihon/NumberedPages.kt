// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import java.util.concurrent.ConcurrentHashMap

/**
 * Mihon asks for page 3 of a list, and the server knows only what comes after a cursor. This class
 * remembers the cursor that leads to each page.
 */
class NumberedPages<T>(
    private val load: suspend (query: String, cursor: String?) -> Listing<T>,
) {
    private data class Place(
        val query: String,
        val page: Int,
    )

    private val cursors = ConcurrentHashMap<Place, String>()

    /** The first page has the number 1. */
    suspend fun get(
        page: Int,
        query: String,
    ): Listing<T> {
        // Someone starts again, so the other cursors are most likely no longer needed. A list that
        // still needs one finds its way from the start.
        if (page == 1) cursors.clear()
        var number = page
        while (number > 1 && !cursors.containsKey(Place(query, number))) number--
        while (true) {
            val listing = load(query, cursors[Place(query, number)])
            val next = listing.nextCursor
            if (next != null) cursors[Place(query, number + 1)] = next
            when {
                number == page -> return listing
                next == null -> return Listing(emptyList(), null)
            }
            number++
        }
    }
}
