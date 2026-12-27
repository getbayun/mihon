// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import android.app.Application
import android.content.Context
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.UnmeteredSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.OkHttpClient
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.ZoneId

/**
 * The comics of one Bayun server, as Mihon sees them.
 *
 * The library of Mihon has no working code outside the app, so this class only passes things on.
 * What can go wrong is in classes that have tests.
 */
class BayunSource :
    HttpSource(),
    ConfigurableSource,
    UnmeteredSource {
    // Mihon finds the source by its name, language and version. A change would cut people off from
    // their libraries (ADR-0078).
    override val name = "Bayun"
    override val lang = "all"
    override val versionId = 1

    private val store by lazy {
        val application = Injekt.get<Application>()
        PreferencesDeviceStore(application.getSharedPreferences("bayun_device", Context.MODE_PRIVATE))
    }
    private val api by lazy { BayunApi(store, network.client) }

    private val pages by lazy { NumberedPages(api::series) }

    override val client: OkHttpClient get() = api.client

    /** Mihon opens it as the website of the source, so it can't be empty before connecting. */
    override val baseUrl: String
        get() = store.connection?.server?.removeSuffix("/") ?: "https://getbayun.com"

    override val supportsLatest = false

    override suspend fun getPopularManga(page: Int) = getSearchManga(page, "", FilterList())

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage {
        val listing = pages.get(page, query.trim())
        return MangasPage(listing.items.map(::manga), hasNextPage = listing.nextCursor != null)
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ) = SMangaUpdate(
        manga = if (fetchDetails) details(manga.url) else manga,
        // The server has the first one at the top, and Mihon expects the last one there.
        chapters = if (fetchChapters) api.works(manga.url).asReversed().map(::chapter) else chapters,
    )

    override suspend fun getPageList(chapter: SChapter) =
        api.pages(chapter.url).mapIndexed { index, address -> Page(index, imageUrl = address) }

    // The server has no website to open yet.
    override fun getMangaUrl(manga: SManga) = baseUrl

    override fun getChapterUrl(chapter: SChapter) = baseUrl

    private suspend fun details(id: String): SManga {
        val series = api.series(id)
        return SManga.create().apply {
            url = id
            title = series.title
            thumbnail_url = series.cover?.let { baseUrl + it.large }
            description = series.otherTitles.asDescription()
            initialized = true
        }
    }

    private fun chapter(work: Work) =
        SChapter.create().apply {
            url = work.id
            name = work.title
            chapter_number = work.chapterNumber()
            date_upload = work.publishedMillis(ZoneId.systemDefault())
        }

    private fun manga(series: Series) =
        SManga.create().apply {
            url = series.id
            title = series.title
            thumbnail_url = series.cover?.let { baseUrl + it.large }
        }

    override fun setupPreferenceScreen(screen: PreferenceScreen) {
        val link =
            EditTextPreference(screen.context).apply {
                key = "link"
                title = "Connect to a server"
                summary = summary()
                dialogTitle = "Link from your server"
                dialogMessage = "Create it on the server with: bayun admin pair <login> <address>"
                setOnPreferenceChangeListener { preference, value ->
                    val text = value.toString()
                    if (ServerLink.parse(text) == null) {
                        preference.summary = "This isn't a link from a Bayun server. ${summary()}"
                    } else {
                        store.saveLink(text)
                        preference.summary = summary()
                    }
                    // Mihon would keep the link in its settings and backups.
                    false
                }
            }
        screen.addPreference(link)
    }

    private fun summary(): String {
        val server = store.connection?.server
        return when {
            store.newLink != null -> "The link is saved. Open the list of comics to connect"
            server != null -> "Connected to $server"
            else -> "Not connected"
        }
    }
}
