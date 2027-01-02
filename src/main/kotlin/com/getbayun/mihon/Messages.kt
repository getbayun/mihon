// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// The parts of openapi.json from the main repository that the extension uses.

@Serializable
internal class Pairing(
    val code: String,
)

@Serializable
internal class NewToken(
    val token: String,
)

@Serializable
internal class Problem(
    val title: String,
    val detail: String?,
)

@Serializable
internal class Profile(
    val id: String,
)

/** A part of a list. */
@Serializable
class Listing<T>(
    val items: List<T>,
    @SerialName("next_cursor") val nextCursor: String?,
)

@Serializable
class Series(
    val id: String,
    val title: String,
    val cover: Cover?,
)

/** The address of a cover, without the server. */
@Serializable
class Cover(
    val large: String,
)

@Serializable
class SeriesDetails(
    val title: String,
    val cover: Cover?,
    @SerialName("other_titles") val otherTitles: List<OtherTitle>,
)

@Serializable
class OtherTitle(
    val title: String,
)

/** A volume, chapter or issue. */
@Serializable
class Work(
    val id: String,
    val title: String,
    val number: String?,
    /** `volume`, `chapter`, or nothing when the server doesn't know what the number counts. */
    @SerialName("number_unit") val numberUnit: String?,
    /** Can be only a year or a month (ADR-0071). */
    val published: String?,
)

@Serializable
internal class WorkEditions(
    val editions: List<Edition>,
)

@Serializable
internal class Edition(
    val renditions: List<RenditionId>,
)

@Serializable
internal class RenditionId(
    val id: String,
)

@Serializable
internal class Rendition(
    val capabilities: List<String>,
    val pages: List<PageSize>,
)

/** Only the number of pages matters to Mihon. */
@Serializable
internal class PageSize
