package com.deymon.ytlike

import android.content.Context

/** Typed access to the user's preferences. Everything lives in the same "ytlike" prefs file as [Like.prefs]. */
object AppSettings {
    const val THEME_SYSTEM = "system"
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"

    private const val KEY_LONG_PRESS_MS = "long_press_ms"
    private const val KEY_VIBRATE = "vibrate"
    private const val KEY_TOAST = "toast"
    private const val KEY_NOTIFICATION_DISLIKE = "notification_dislike"
    private const val KEY_HISTORY = "history_enabled"
    private const val KEY_HISTORY_LIMIT = "history_limit"
    private const val KEY_THEME = "theme"

    const val LONG_PRESS_MIN = 300
    const val LONG_PRESS_MAX = 1000
    const val LONG_PRESS_STEP = 50
    const val LONG_PRESS_DEFAULT = 500

    /** Allowed history sizes; 0 means "keep everything". */
    val HISTORY_LIMITS = listOf(100, 500, 2000, 0)

    private fun prefs(context: Context) = Like.prefs(context)

    fun longPressMs(context: Context): Int =
        prefs(context).getInt(KEY_LONG_PRESS_MS, LONG_PRESS_DEFAULT).coerceIn(LONG_PRESS_MIN, LONG_PRESS_MAX)

    fun setLongPressMs(context: Context, value: Int) =
        prefs(context).edit().putInt(KEY_LONG_PRESS_MS, value).apply()

    fun vibrate(context: Context) = prefs(context).getBoolean(KEY_VIBRATE, true)
    fun setVibrate(context: Context, value: Boolean) = prefs(context).edit().putBoolean(KEY_VIBRATE, value).apply()

    fun toast(context: Context) = prefs(context).getBoolean(KEY_TOAST, true)
    fun setToast(context: Context, value: Boolean) = prefs(context).edit().putBoolean(KEY_TOAST, value).apply()

    fun showNotification(context: Context) = prefs(context).getBoolean(Like.KEY_SHOW_NOTIFICATION, true)
    fun setShowNotification(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(Like.KEY_SHOW_NOTIFICATION, value).apply()

    fun notificationDislike(context: Context) = prefs(context).getBoolean(KEY_NOTIFICATION_DISLIKE, false)
    fun setNotificationDislike(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_DISLIKE, value).apply()

    fun historyEnabled(context: Context) = prefs(context).getBoolean(KEY_HISTORY, true)
    fun setHistoryEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_HISTORY, value).apply()

    fun historyLimit(context: Context): Int = prefs(context).getInt(KEY_HISTORY_LIMIT, 500)
    fun setHistoryLimit(context: Context, value: Int) =
        prefs(context).edit().putInt(KEY_HISTORY_LIMIT, value).apply()

    fun theme(context: Context): String = prefs(context).getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM
    fun setTheme(context: Context, value: String) = prefs(context).edit().putString(KEY_THEME, value).apply()
}
