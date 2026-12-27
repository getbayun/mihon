// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import eu.kanade.tachiyomi.source.UnmeteredSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.online.HttpSource

/** The comics of one Bayun server, as Mihon sees them. */
class BayunSource :
    HttpSource(),
    UnmeteredSource {
    // Mihon finds the source by its name, language and version. A change would cut people off from
    // their libraries (ADR-0078).
    override val name = "Bayun"
    override val lang = "all"
    override val versionId = 1

    override val baseUrl = ""
    override val supportsLatest = false

    override suspend fun getPopularManga(page: Int) = MangasPage(emptyList(), hasNextPage = false)

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ) = MangasPage(emptyList(), hasNextPage = false)
}
