package com.example.itestsubtitle

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import org.json.JSONArray

object SubtitleStore {
    private const val PREFS = "itest_subtitles"
    private const val KEY_LINES = "english_lines"
    private const val KEY_ONLINE_INTENT = "online_mode_requested"

    @Synchronized fun add(context: Context, line: String) {
        val clean = line.trim().replace(Regex("\\s+"), " ")
        if (clean.isBlank()) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lines = get(context).toMutableList()
        if (lines.lastOrNull() != clean) lines.add(clean)
        // Keep the most recent 2,000 finalized captions.
        p.edit().putString(KEY_LINES, JSONArray(lines.takeLast(2000)).toString()).apply()
    }

    fun get(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LINES, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }
        } catch (_: Exception) { emptyList() }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_LINES).apply()
    }

    fun copy(context: Context, text: String) {
        if (text.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("iTest 英文字幕", text))
        Toast.makeText(context, "英文字幕已复制", Toast.LENGTH_SHORT).show()
    }

    fun setOnlineRequested(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ONLINE_INTENT, enabled).apply()
    }

    fun isOnlineRequested(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ONLINE_INTENT, false)
}
