// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneOffset

class ChaptersTest {
    private fun work(
        number: String? = null,
        unit: String? = null,
        published: String? = null,
    ) = Work("1", "Senvar", number, unit, published)

    @Test
    fun `a volume isn't the chapter with the same number`() {
        assertEquals(1f, work("1", "chapter").chapterNumber())
        assertEquals(10.5f, work("10.5").chapterNumber())
        assertEquals(-2f, work("1", "volume").chapterNumber())
        assertEquals(-2f, work().chapterNumber())
    }

    @Test
    fun `a date can be incomplete`() {
        val dates = mapOf("2026" to "2026-01-01", "2026-05" to "2026-05-01", "2026-05-14" to "2026-05-14")
        for ((published, day) in dates) {
            val millis = work(published = published).publishedMillis(ZoneOffset.UTC)
            assertEquals(Instant.parse("${day}T00:00:00Z").toEpochMilli(), millis, published)
        }
        assertEquals(0, work().publishedMillis(ZoneOffset.UTC))
        assertEquals(0, work(published = "spring").publishedMillis(ZoneOffset.UTC))
    }
}
