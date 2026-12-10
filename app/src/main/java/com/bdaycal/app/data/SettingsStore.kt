package com.bdaycal.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 0,
    /** Extra heads-up notifications, in days before the birthday. The day itself is always included. */
    val daysBefore: Set<Int> = setOf(1),
)

/** Light paper, dark paper, or whichever the phone is using. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _reminders = MutableStateFlow(read())
    val reminders: StateFlow<ReminderSettings> = _reminders.asStateFlow()

    private val _theme = MutableStateFlow(
        prefs.getString(KEY_THEME, null)?.let { saved -> ThemeMode.entries.firstOrNull { it.name == saved } }
            ?: ThemeMode.SYSTEM,
    )
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    fun setTheme(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _theme.value = mode
    }

    fun update(transform: (ReminderSettings) -> ReminderSettings) {
        val next = transform(_reminders.value)
        prefs.edit()
            .putBoolean(KEY_ENABLED, next.enabled)
            .putInt(KEY_HOUR, next.hour)
            .putInt(KEY_MINUTE, next.minute)
            .putStringSet(KEY_DAYS_BEFORE, next.daysBefore.map(Int::toString).toSet())
            .apply()
        _reminders.value = next
    }

    /** ISO date of the last day reminders went out, so a changed time doesn't send them twice. */
    var lastReminderDay: String?
        get() = prefs.getString(KEY_LAST_RUN, null)
        set(value) = prefs.edit().putString(KEY_LAST_RUN, value).apply()

    /** ISO date of the last evening nudge for heart friends. */
    var lastEveningDay: String?
        get() = prefs.getString(KEY_LAST_EVENING, null)
        set(value) = prefs.edit().putString(KEY_LAST_EVENING, value).apply()

    var askedForNotifications: Boolean
        get() = prefs.getBoolean(KEY_ASKED_NOTIFICATIONS, false)
        set(value) = prefs.edit().putBoolean(KEY_ASKED_NOTIFICATIONS, value).apply()

    private fun read() = ReminderSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, true),
        hour = prefs.getInt(KEY_HOUR, 9),
        minute = prefs.getInt(KEY_MINUTE, 0),
        daysBefore = prefs.getStringSet(KEY_DAYS_BEFORE, null)
            ?.mapNotNull(String::toIntOrNull)?.toSet() ?: setOf(1),
    )

    private companion object {
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_HOUR = "reminder_hour"
        const val KEY_MINUTE = "reminder_minute"
        const val KEY_DAYS_BEFORE = "reminder_days_before"
        const val KEY_LAST_RUN = "last_reminder_day"
        const val KEY_LAST_EVENING = "last_evening_day"
        const val KEY_ASKED_NOTIFICATIONS = "asked_notifications"
        const val KEY_THEME = "theme"
    }
}
