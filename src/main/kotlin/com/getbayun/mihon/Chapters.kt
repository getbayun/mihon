// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import java.time.DateTimeException
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId

/** Tells Mihon that a chapter has no number, so it doesn't look for one in the title. */
private const val NO_NUMBER = -2f

/**
 * The number for Mihon. A volume has none, because volume 1 and chapter 1 of one series would look
 * like the same chapter (ADR-0078).
 */
fun Work.chapterNumber(): Float = number?.takeIf { numberUnit != "volume" }?.toFloatOrNull() ?: NO_NUMBER

/** The start of the day, month or year of publication, or 0 when it isn't known. */
fun Work.publishedMillis(zone: ZoneId): Long {
    val text = published ?: return 0
    val day =
        try {
            when (text.count { it == '-' }) {
                0 -> Year.parse(text).atDay(1)
                1 -> YearMonth.parse(text).atDay(1)
                else -> LocalDate.parse(text)
            }
        } catch (_: DateTimeException) {
            // A date in a shape that comes with a later version of the server.
            null
        }
    return day?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: 0
}
