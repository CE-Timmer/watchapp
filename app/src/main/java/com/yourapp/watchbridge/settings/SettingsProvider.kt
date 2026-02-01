package com.yourapp.watchbridge.settings

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import kotlinx.coroutines.runBlocking

/**
 * Exposes settings to other apps (e.g. a patched connector app) without embedding secrets.
 *
 * URI: content://com.yourapp.watchbridge.settings/settings
 * Columns: server_base_url, server_api_key, ha_base_url, ha_token
 */
class SettingsProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val ctx = context ?: return null
        val settings = runBlocking { SettingsStore(ctx).get() }

        val cols = arrayOf("server_base_url", "server_api_key", "ha_base_url", "ha_token")
        val cursor = MatrixCursor(cols)
        cursor.addRow(arrayOf(settings.serverBaseUrl, settings.serverApiKey, settings.haBaseUrl, settings.haToken))
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.watchbridge.settings"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
