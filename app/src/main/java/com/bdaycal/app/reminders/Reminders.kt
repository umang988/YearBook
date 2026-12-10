package com.bdaycal.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bdaycal.app.BdayApp
import com.bdaycal.app.MainActivity
import com.bdaycal.app.R
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.data.ReminderSettings
import com.bdaycal.app.domain.Upcoming
import com.bdaycal.app.domain.greetingName
import com.bdaycal.app.domain.longDay
import com.bdaycal.app.domain.milestone
import com.bdaycal.app.domain.occasion
import com.bdaycal.app.domain.upcomingList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

const val CHANNEL_ID = "birthdays"

/** Heart friends' reminders: a high-importance channel, so they pop up and make a sound. */
const val HEART_CHANNEL_ID = "heart_friends"

/** Heart friends are always reminded this many days ahead, and on the day, whatever the settings say. */
val HEART_DAYS = setOf(7, 3, 1, 0)

/** When the second nudge on a heart friend's day goes out. */
val EVENING: LocalTime = LocalTime.of(19, 0)

/** What a single reminder says. Kept free of Android types so it can be unit tested. */
data class ReminderMessage(
    val birthdayId: Long,
    val daysUntil: Int,
    val title: String,
    val text: String,
    /** For a heart friend: posted on the louder channel. */
    val urgent: Boolean = false,
)

/**
 * Picks who to remind about this morning: everyone whose date is today, plus any heads-ups the user
 * asked for. Heart friends are always reminded a week, 3 days and a day ahead and on the day,
 * even with reminders switched off.
 */
fun remindersFor(birthdays: List<Birthday>, today: LocalDate, settings: ReminderSettings): List<ReminderMessage> {
    val wanted = if (settings.enabled) settings.daysBefore + 0 else emptySet()
    return upcomingList(birthdays, today)
        .filter { it.daysUntil in wanted || (it.birthday.favorite == Favorite.HEART && it.daysUntil in HEART_DAYS) }
        .map { it.toMessage() }
}

/** The evening nudge: heart friends whose happy day is today, in case the morning one slipped by. */
fun eveningRemindersFor(birthdays: List<Birthday>, today: LocalDate): List<ReminderMessage> =
    upcomingList(birthdays, today)
        .filter { it.daysUntil == 0 && it.birthday.favorite == Favorite.HEART && it.birthday.kind != Kind.DEATH }
        .map { it.toEveningMessage() }

/** No evening nudge when the morning reminder is already set for late in the day. */
fun hasEveningNudge(settings: ReminderSettings): Boolean =
    LocalTime.of(settings.hour, settings.minute).isBefore(EVENING.minusHours(2))

private fun Birthday.what(): String = when (kind) {
    Kind.BIRTHDAY -> "birthday"
    Kind.OTHER -> occasion()
    else -> kind.noun
}

private fun Upcoming.toMessage(): ReminderMessage {
    val b = birthday
    val name = b.name.trim()
    val n = years
    val whenText = when (daysUntil) {
        0 -> "today"
        1 -> "tomorrow"
        else -> "in $daysUntil days"
    }
    val heart = b.favorite == Favorite.HEART
    // A star or heart friend's happy day gets a party in the notification too.
    val festive = daysUntil == 0 && b.favorite.isFavorite && b.kind.celebratory
    val mark = if (heart) "💖" else "🌟"
    val title = when {
        daysUntil == 0 && b.kind == Kind.BIRTHDAY && n != null -> "$name turns $n today"
        daysUntil == 0 && b.kind == Kind.DEATH -> "Remembering $name today"
        else -> "$name's ${b.what()} is $whenText"
    } + when {
        festive -> "! 🎉$mark"
        heart && b.kind != Kind.DEATH -> " $mark"
        else -> ""
    }
    val text = when {
        festive && heart -> "One of your heart friends! Send ${greetingName(name)} lots of love."
        festive -> "One of your star friends! Send ${greetingName(name)} your wishes."
        daysUntil == 0 && b.kind.celebratory -> "Send ${greetingName(name)} your wishes."
        daysUntil == 0 -> n?.let { "${b.milestone(it)}." } ?: "${b.occasion()}."
        n != null -> "${b.milestone(n)} on ${date.longDay()}."
        else -> "${date.longDay()}."
    }
    return ReminderMessage(b.id, daysUntil, title, text, urgent = heart)
}

private fun Upcoming.toEveningMessage(): ReminderMessage {
    val b = birthday
    val verb = if (b.kind == Kind.OTHER) "messaged" else "wished"
    return ReminderMessage(
        b.id, 0,
        title = "Have you $verb ${greetingName(b.name)} yet? 💖",
        text = "It's their ${b.what()} today. There's still time.",
        urgent = true,
    )
}

/**
 * Two daily alarms: the morning one at the chosen time, and the evening nudge for heart friends.
 * Both stay set even with reminders off, because heart friends are reminded regardless.
 */
object ReminderScheduler {
    private const val EXTRA_EVENING = "evening"

    fun schedule(context: Context) {
        val settings = (context.applicationContext as BdayApp).settings.reminders.value
        set(context, LocalTime.of(settings.hour, settings.minute), evening = false)
        if (hasEveningNudge(settings)) {
            set(context, EVENING, evening = true)
        } else {
            context.getSystemService(AlarmManager::class.java).cancel(pending(context, evening = true))
        }
    }

    fun isEvening(intent: Intent): Boolean = intent.getBooleanExtra(EXTRA_EVENING, false)

    private fun pending(context: Context, evening: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context, if (evening) 1 else 0,
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_EVENING, evening),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun set(context: Context, time: LocalTime, evening: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val now = ZonedDateTime.now()
        var next = now.with(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val at = next.toInstant().toEpochMilli()
        val pending = pending(context, evening)
        // Exact, so a 9:00 reminder arrives at 9:00. Without exact-alarm access Android may
        // deliver an inexact alarm up to an hour late, so that is only the fallback.
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }
}

object Notifications {
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.channel_description) },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                HEART_CHANNEL_ID, context.getString(R.string.heart_channel_name), NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.heart_channel_description) },
        )
    }

    fun canPost(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)

    fun post(context: Context, message: ReminderMessage) {
        if (!canPost(context)) return
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, if (message.urgent) HEART_CHANNEL_ID else CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_candle)
            .setColor(0xFF2E1F52.toInt())
            .setContentTitle(message.title)
            .setContentText(message.text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (message.urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
        val id = (message.birthdayId * 8 + message.daysUntil.coerceAtMost(7)).toInt()
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the post; nothing to do.
        }
    }
}

/** Fires twice a day: at the reminder time, and in the evening for heart friends. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BdayApp
        val evening = ReminderScheduler.isEvening(intent)
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                val settings = app.settings
                if (evening && settings.lastEveningDay != today.toString()) {
                    // The same notification id as the morning one, so it replaces it and alerts again.
                    eveningRemindersFor(app.database.birthdays().getAll(), today).forEach { m ->
                        Notifications.post(context, m)
                    }
                    settings.lastEveningDay = today.toString()
                } else if (!evening && settings.lastReminderDay != today.toString()) {
                    val birthdays = app.database.birthdays().getAll()
                    remindersFor(birthdays, today, settings.reminders.value).forEach { m ->
                        Notifications.post(context, m)
                    }
                    settings.lastReminderDay = today.toString()
                }
            } finally {
                ReminderScheduler.schedule(context)
                done.finish()
            }
        }
    }
}

/** Alarms don't survive a reboot or a clock change, so set the next one again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.schedule(context)
    }
}
