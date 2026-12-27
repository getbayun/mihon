// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DescriptionTest {
    @Test
    fun `titles aren't Markdown`() {
        val titles = listOf("Senvar *Two*", "1. Moon", "月夜").map(::OtherTitle)
        assertEquals("""Senvar \*Two\*""" + "\n" + """1\. Moon""" + "\n月夜", titles.asDescription())
    }
}
