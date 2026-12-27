// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ServerLinkTest {
    @Test
    fun `a pasted link gives the server and the code`() {
        val link = ServerLink.parse(" http://192.168.1.10:7296/connect#K7QP-2M9X\n")
        assertEquals("http://192.168.1.10:7296/", link?.server.toString())
        assertEquals("K7QP-2M9X", link?.code)
    }

    @Test
    fun `other texts aren't links`() {
        val texts =
            listOf(
                "",
                "K7QP-2M9X",
                "bayun.example.org/connect#K7QP-2M9X",
                "https://bayun.example.org",
                "https://bayun.example.org/connect",
                "https://bayun.example.org/connect#",
                "https://bayun.example.org/other#K7QP-2M9X",
            )
        for (text in texts) assertNull(ServerLink.parse(text), text)
    }
}
