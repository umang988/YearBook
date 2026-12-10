package com.bdaycal.app.domain

import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Face
import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** A date paired with its next occurrence on or after "today". */
data class Upcoming(
    val birthday: Birthday,
    val date: LocalDate,
    val daysUntil: Int,
    /** The age they turn, or which anniversary it is, on [date]. Null when the year is unknown. */
    val years: Int?,
)

/** Years completed on [date]: an age, or an anniversary number. Null without a year, or before the first one. */
fun Birthday.yearsOn(date: LocalDate): Int? = year?.let { date.year - it }?.takeIf { it > 0 }

/** The day a birthday is celebrated in [year]. Leap-day birthdays move to 28 February in other years. */
fun celebrationDate(month: Int, day: Int, year: Int): LocalDate =
    if (month == 2 && day == 29 && !Year.isLeap(year.toLong())) LocalDate.of(year, 2, 28)
    else LocalDate.of(year, month, day)

fun Birthday.next(today: LocalDate): Upcoming {
    var date = celebrationDate(month, day, today.year)
    if (date.isBefore(today)) date = celebrationDate(month, day, today.year + 1)
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    return Upcoming(this, date, days, yearsOn(date))
}

/** Everyone, soonest first; on a shared day heart friends come first, then star friends, then by name. */
fun upcomingList(birthdays: List<Birthday>, today: LocalDate): List<Upcoming> =
    birthdays.map { it.next(today) }
        .sortedWith(compareBy<Upcoming>({ it.daysUntil }, { it.birthday.favorite.rank }, { it.birthday.name.lowercase() }))

/** Birthdays celebrated in [month], keyed by day of month; hearts, then stars, first on each day. */
fun birthdaysByDay(birthdays: List<Birthday>, month: YearMonth): Map<Int, List<Birthday>> =
    birthdays.filter { it.month == month.monthValue }
        .groupBy { celebrationDate(it.month, it.day, month.year).dayOfMonth }
        .mapValues { (_, list) -> list.sortedWith(compareBy({ it.favorite.rank }, { it.name.lowercase() })) }

/** Longest a month can be in any year, so February offers the 29th. */
fun maxDaysIn(month: Int): Int = Month.of(month).maxLength()

/** Checks a birthday the user typed in. Returns a message to show, or null when it is valid. */
fun validateDate(month: Int, day: Int, year: Int?, today: LocalDate): String? {
    if (month !in 1..12) return "Choose a month."
    if (day !in 1..maxDaysIn(month)) return "Choose a day."
    if (year == null) return null
    if (year < 1900) return "Enter a year after 1900."
    if (year > today.year) return "The year can't be in the future."
    if (month == 2 && day == 29 && !Year.isLeap(year.toLong())) return "$year had no 29 February."
    if (LocalDate.of(year, month, day).isAfter(today)) return "That date hasn't happened yet."
    return null
}

/** How many avatar colours there are. Stored indexes 0..5 predate the seventh, so keep their order. */
const val AVATAR_COLOR_COUNT = 7

private fun nameHash(name: String) = name.trim().lowercase().hashCode() and 0x7fffffff

/** A stable avatar colour for a new person, so the same name always starts with the same colour. */
fun colorIndexFor(name: String): Int = nameHash(name) % AVATAR_COLOR_COUNT

/**
 * A stable everyday face for someone saved without one, picked independently of their colour.
 * Indexes [Face.Everyday], not every face, so older rows keep the face they have always shown.
 */
fun faceFor(name: String): Face = Face.Everyday[(nameHash(name) / AVATAR_COLOR_COUNT) % Face.Everyday.size]

/**
 * The face to draw: the one chosen, or one derived from the name for older entries,
 * moved into the kind's set so couples always show a wedding or engagement face.
 */
val Birthday.faceOrDefault: Face get() = (face ?: faceFor(name)).forKind(kind)
