// SPDX-License-Identifier: MPL-2.0

package com.getbayun.mihon

import android.annotation.SuppressLint
import android.content.SharedPreferences

/** The server that this device is connected to. */
data class Connection(
    /** The address of the server, which ends with a slash. */
    val server: String,
    val token: String,
)

/** What the extension remembers between starts of Mihon. */
interface DeviceStore {
    /** The last connection that worked. */
    val connection: Connection?

    /** A pasted link that isn't used yet. */
    val newLink: String?

    fun saveLink(link: String)

    /** Forgets the link, because its code doesn't work. */
    fun dropLink()

    /** Replaces the old connection and forgets the link, both or none. */
    fun saveConnection(connection: Connection)
}

/**
 * Keeps it in a file of its own. Mihon puts the settings of a source in its backups, and a token
 * doesn't belong there (ADR-0078).
 */
class PreferencesDeviceStore(
    private val preferences: SharedPreferences,
) : DeviceStore {
    override val connection: Connection?
        get() {
            val server = preferences.getString(SERVER, null) ?: return null
            val token = preferences.getString(TOKEN, null) ?: return null
            return Connection(server, token)
        }

    override val newLink: String?
        get() = preferences.getString(LINK, null)

    override fun saveLink(link: String) = save { putString(LINK, link) }

    override fun dropLink() = save { remove(LINK) }

    override fun saveConnection(connection: Connection) =
        save {
            putString(SERVER, connection.server)
            putString(TOKEN, connection.token)
            remove(LINK)
        }

    // The code works once, so a token that is lost when Android stops Mihon can't be had again.
    @SuppressLint("ApplySharedPref", "UseKtx")
    private fun save(change: SharedPreferences.Editor.() -> Unit) {
        preferences.edit().apply(change).commit()
    }

    private companion object {
        const val SERVER = "server"
        const val TOKEN = "token"
        const val LINK = "link"
    }
}
