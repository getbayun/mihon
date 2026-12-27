// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NumberedPagesTest {
    private val requests = mutableListOf<Pair<String, String?>>()

    /** Lists with three pages: the cursors "2" and "3" lead to the later ones. */
    private val pages =
        NumberedPages { query, cursor ->
            requests += query to cursor
            val number = cursor?.toInt() ?: 1
            Listing(listOf("$query$number"), if (number < 3) "${number + 1}" else null)
        }

    private fun page(
        number: Int,
        query: String = "",
    ) = runBlocking { pages.get(number, query) }

    @Test
    fun `scrolling asks for each page once`() {
        assertEquals(listOf("1", "2", "3"), (1..3).flatMap { page(it).items })
        assertEquals(listOf("" to null, "" to "2", "" to "3"), requests)
        assertNull(page(3).nextCursor)
    }

    @Test
    fun `a list finds its way after another one started`() {
        page(1, "a")
        page(2, "a")
        page(1, "b")
        requests.clear()

        assertEquals(listOf("a3"), page(3, "a").items)
        assertEquals(listOf("a" to null, "a" to "2", "a" to "3"), requests)
        assertEquals(listOf("b2"), page(2, "b").items)
    }

    @Test
    fun `there is nothing after the end`() {
        assertEquals(emptyList<String>(), page(5).items)
    }
}
