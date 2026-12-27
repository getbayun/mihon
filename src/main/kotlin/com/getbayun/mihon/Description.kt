// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

private val PUNCTUATION = Regex("""\p{Punct}""")

/**
 * The other titles, one in a line. Mihon reads a description as Markdown, which would swallow signs
 * such as `*` or make a list of a title that starts with a number.
 */
fun List<OtherTitle>.asDescription() = joinToString("\n") { it.title.replace(PUNCTUATION, """\\$0""") }
