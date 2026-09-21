package com.fliptop.launcher.data

import android.content.Context

/** The one layout, kept in shared preferences as JSON. */
class LayoutStore(context: Context) {

    private val store = context.getSharedPreferences("fliptop", Context.MODE_PRIVATE)

    fun load(): Layout? = store.getString(KEY, null)?.let(::layoutFromJson)

    fun save(layout: Layout) {
        store.edit().putString(KEY, layout.toJson()).apply()
    }

    fun clear() {
        store.edit().remove(KEY).apply()
    }

    private companion object {
        const val KEY = "layout"
    }
}
