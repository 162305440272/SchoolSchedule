package com.example.schedulewidget

import android.content.Context

object HomeworkStorage {
    private const val PREF_NAME = "homework_prefs"

    fun save(context: Context, lessonId: String, text: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(lessonId, text).apply()
    }

    fun get(context: Context, lessonId: String): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(lessonId, "") ?: ""
    }
}
