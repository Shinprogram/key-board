package com.shinprogram.keyboard.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray

/**
 * Stores the last 20 copied items locally. Survives across IME restarts.
 * Persists to SharedPreferences as a JSON array of strings.
 */
object ClipboardRepository {

    private const val PREFS_NAME = "shin_keyboard_clipboard"
    private const val KEY_ITEMS = "items"
    private const val MAX_ITEMS = 20

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAll(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_ITEMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(context: Context, text: String) {
        if (text.isBlank()) return
        val current = getAll(context).toMutableList()
        // Remove duplicates so newest moves to top.
        current.removeAll { it == text }
        current.add(0, text)
        while (current.size > MAX_ITEMS) current.removeAt(current.size - 1)
        save(context, current)
    }

    fun remove(context: Context, text: String) {
        val current = getAll(context).toMutableList()
        current.removeAll { it == text }
        save(context, current)
    }

    fun clear(context: Context) {
        prefs(context).edit { remove(KEY_ITEMS) }
    }

    private fun save(context: Context, items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs(context).edit { putString(KEY_ITEMS, arr.toString()) }
    }
}
