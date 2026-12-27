// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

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
