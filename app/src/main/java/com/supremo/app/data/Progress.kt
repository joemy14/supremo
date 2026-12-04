package com.supremo.app.data

import android.content.Context

class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("supremo", Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt("level", 1)
        set(value) { prefs.edit().putInt("level", value).apply() }

    var wins: Int
        get() = prefs.getInt("wins", 0)
        set(value) { prefs.edit().putInt("wins", value).apply() }

    var losses: Int
        get() = prefs.getInt("losses", 0)
        set(value) { prefs.edit().putInt("losses", value).apply() }

    var best: Int
        get() = prefs.getInt("best", 1)
        set(value) { prefs.edit().putInt("best", value).apply() }

    var dark: Boolean
        get() = prefs.getBoolean("dark", false)
        set(value) { prefs.edit().putBoolean("dark", value).apply() }
}