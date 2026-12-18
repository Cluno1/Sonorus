package io.github.cluno1.sonorus.util

import android.content.Context

/**
 * Lightweight per-song local draft persistence for both timed and plain-text lyric editors.
 * Keyed by a stable session key (e.g. song ID or "work:<id>:<lang>") so drafts never collide.
 */
object LyricsEditorDraftStore {
    private const val PREFS_NAME = "sonorus_lyrics_editor_drafts"

    fun load(context: Context, key: String): String? {
        if (key.isBlank()) return null
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun save(context: Context, key: String, text: String) {
        if (key.isBlank() || text.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, text)
            .apply()
    }

    fun clear(context: Context, key: String) {
        if (key.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key)
            .apply()
    }
}
