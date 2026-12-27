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
