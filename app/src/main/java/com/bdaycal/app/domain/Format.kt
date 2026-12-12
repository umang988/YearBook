package com.bdaycal.app.domain

import android.text.format.DateFormat
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Kind
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun pattern(skeleton: String): DateTimeFormatter {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}

/** "Saturday, 14 December" (order follows the user's locale). */
fun LocalDate.longDay(): String = format(pattern("EEEEdMMMM"))

/** "14 December" */
fun LocalDate.dayMonth(): String = format(pattern("dMMMM"))

/** "14 December 1995" */
fun LocalDate.dayMonthYear(): String = format(pattern("dMMMMyyyy"))

/** "Sat, 14 Dec" */
fun LocalDate.shortDay(): String = format(pattern("EEEdMMM"))

/** "DEC", for the band across the top of a calendar page. */
fun LocalDate.monthTag(): String {
    val locale = Locale.getDefault()
    return format(DateTimeFormatter.ofPattern("MMM", locale)).trimEnd('.').uppercase(locale)
}

/** "Thu", for the foot of a calendar page. */
fun LocalDate.weekdayShort(): String = format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())).trimEnd('.')

/** "December" when in [currentYear], otherwise "January 2027". */
fun YearMonth.title(currentYear: Int): String =
    if (year == currentYear) format(pattern("LLLL")) else format(pattern("LLLLyyyy"))

/** "December 2026" */
fun YearMonth.titleWithYear(): String = format(pattern("LLLLyyyy"))

fun daysPhrase(days: Int): String = when (days) {
    0 -> "Today"
    1 -> "Tomorrow"
    else -> "In $days days"
}

/** 1st, 2nd, 3rd, 4th … 11th, 12th, 13th … 21st, 22nd. */
fun ordinal(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
    }
    return "$n$suffix"
}

/** What the date is, without counting: "Birthday", "Marriage anniversary", or an Other's own name. */
fun Birthday.occasion(): String = when (kind) {
    Kind.OTHER -> label.trim().ifEmpty { "Occasion" }
    else -> kind.noun.replaceFirstChar { it.uppercase() }
}

/** The count, phrased for the kind: "Turns 31", "5th marriage anniversary", "6 years since Graduation". */
fun Birthday.milestone(years: Int): String = when (kind) {
    Kind.BIRTHDAY -> "Turns $years"
    Kind.MARRIAGE, Kind.ENGAGEMENT, Kind.DEATH -> "${ordinal(years)} ${kind.noun}"
    Kind.OTHER -> "${if (years == 1) "1 year" else "$years years"} since ${occasion()}"
}

/** "Married", "Born" … for the line under the count in the detail sheet. */
fun Birthday.sinceVerb(): String = when (kind) {
    Kind.BIRTHDAY -> "Born"
    Kind.MARRIAGE -> "Married"
    Kind.ENGAGEMENT -> "Engaged"
    Kind.DEATH -> "Passed away"
    Kind.OTHER -> "Since"
}

/**
 * One line for a list row: "Turns 31 on Sunday 13 December", "5th marriage anniversary today",
 * "Death anniversary on Friday 1 January". Birthdays without a year show just the date.
 */
fun Birthday.describe(date: LocalDate, today: LocalDate): String {
    val day = date.longDay()
    val n = yearsOn(date)
    val isToday = date == today
    return when {
        n != null && kind == Kind.BIRTHDAY && date.isBefore(today) -> "Turned $n on $day"
        n != null && isToday -> "${milestone(n)} today"
        n != null -> "${milestone(n)} on $day"
        kind == Kind.BIRTHDAY -> day
        isToday -> "${occasion()} today"
        else -> "${occasion()} on $day"
    }
}

fun Upcoming.summary(): String = birthday.describe(date, date.minusDays(daysUntil.toLong()))

fun firstName(name: String): String = name.trim().substringBefore(' ').ifEmpty { name.trim() }

/** "Priya" for one person; the whole name for a couple, like "Rahul & Priya". */
fun greetingName(name: String): String {
    val n = name.trim()
    return if (n.contains('&') || n.contains(" and ", ignoreCase = true)) n else firstName(n)
}

fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    fun first(s: String) = String(Character.toChars(s.codePointAt(0)))
    return when (parts.size) {
        0 -> "?"
        1 -> first(parts[0])
        else -> first(parts.first()) + first(parts.last())
    }.uppercase()
}
