package com.bdaycal.app.ui.calendar

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.domain.birthdaysByDay
import com.bdaycal.app.domain.longDay
import com.bdaycal.app.domain.milestone
import com.bdaycal.app.domain.occasion
import com.bdaycal.app.domain.yearsOn
import com.bdaycal.app.ui.components.BoxLabel
import com.bdaycal.app.ui.components.CloudTitle
import com.bdaycal.app.ui.components.Doodle
import com.bdaycal.app.ui.components.DoodleLayer
import com.bdaycal.app.ui.components.Drawn
import com.bdaycal.app.ui.components.FavoriteSticker
import com.bdaycal.app.ui.components.PersonBar
import com.bdaycal.app.ui.components.PersonFace
import com.bdaycal.app.ui.components.RoundButton
import com.bdaycal.app.ui.components.WonkyShape
import com.bdaycal.app.ui.components.fillSvg
import com.bdaycal.app.ui.components.squishSelect
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type
import com.bdaycal.app.ui.theme.fredoka
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private const val PAGE_COUNT = 2401
private const val START_PAGE = 1200

private val CalendarDoodles = listOf(
    Doodle(star = true, x = 8.dp, y = 150.dp, size = 16.dp),
    Doodle(star = false, x = 8.dp, y = 396.dp, size = 16.dp, rotation = 10f, fromRight = true),
    Doodle(star = false, x = 10.dp, y = 600.dp, size = 14.dp),
    Doodle(star = true, x = 14.dp, y = 690.dp, size = 14.dp, fromRight = true),
)

private const val TODAY_HEART =
    "M12 20.5s-8.6-5.3-10-10.3A5.2 5.2 0 0 1 12 6a5.2 5.2 0 0 1 10 4.2c-1.4 5-10 10.3-10 10.3z"

@Composable
fun CalendarContent(
    birthdays: List<Birthday>,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaper.current
    val base = remember(today) { YearMonth.from(today) }
    val pager = rememberPagerState(initialPage = START_PAGE) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val month = base.plusMonths((pager.currentPage - START_PAGE).toLong())
    var selected by rememberSaveable(month.toString()) { mutableStateOf<Int?>(null) }
    val byDay = remember(birthdays, month) { birthdaysByDay(birthdays, month) }
    val locale = Locale.getDefault()

    Box(modifier) {
        DoodleLayer(CalendarDoodles)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = 28.dp),
        ) {
            item(key = "header") {
                Column(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoundButton(
                            "Previous month", seed = 41f,
                            onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        ) { Drawn.Chevron(left = true, color = paper.label) }
                        Spacer(Modifier.width(6.dp))
                        CloudTitle(
                            month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                            Modifier.width(196.dp),
                            style = Type.cloud.copy(fontSize = 27.sp),
                            minWidth = 196.dp,
                            height = 84.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        RoundButton(
                            "Next month", seed = 42f,
                            onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        ) { Drawn.Chevron(left = false, color = paper.label) }
                    }
                    Text("${month.year}", style = Type.label.copy(fontSize = 14.sp), color = paper.label)
                }
            }
            item(key = "weekdays") { WeekdayRow(locale) }
            item(key = "grid") {
                // Months have 4 to 6 week rows; ease the height change instead of jumping.
                HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().animateContentSize()) { page ->
                    val pageMonth = base.plusMonths((page - START_PAGE).toLong())
                    MonthGrid(
                        month = pageMonth,
                        today = today,
                        byDay = if (pageMonth == month) byDay else birthdaysByDay(birthdays, pageMonth),
                        selected = if (pageMonth == month) selected else null,
                        onSelect = { day -> selected = if (selected == day) null else day },
                        locale = locale,
                    )
                }
            }

            val day = selected
            val days = if (day != null) listOf(day) else byDay.keys.sorted()
            val shown = days.filter { byDay[it].orEmpty().isNotEmpty() }
            if (shown.isEmpty()) {
                item(key = "none") {
                    Text(
                        if (day != null) "Nothing on this day." else "Nothing this month.",
                        style = Type.label,
                        color = paper.label,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                    )
                }
            } else {
                shown.forEach { d ->
                    item(key = "day-$month-$d") {
                        val date = month.atDay(d)
                        Column(
                            Modifier.fillMaxWidth().padding(top = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BoxLabel(
                                "${date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)} $d",
                                Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                byDay[d].orEmpty().forEach { b ->
                                    val line = lineFor(b, date, today)
                                    PersonBar(
                                        b, line, onClick = { onOpen(b.id) }, height = 56.dp, avatar = 40.dp,
                                        description = "${b.name}, $line, ${date.longDay()}",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** "Turns 31", "Turned 31" for a birthday already past this year, "7th marriage anniversary", "Birthday". */
private fun lineFor(b: Birthday, date: LocalDate, today: LocalDate): String {
    val n = b.yearsOn(date)
    return when {
        n != null && b.kind == Kind.BIRTHDAY && date.isBefore(today) -> "Turned $n"
        n != null -> b.milestone(n)
        else -> b.occasion()
    }
}

private fun firstDayOfWeek(locale: Locale): DayOfWeek = WeekFields.of(locale).firstDayOfWeek

@Composable
private fun WeekdayRow(locale: Locale) {
    val first = firstDayOfWeek(locale)
    val paper = LocalPaper.current
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp)) {
        repeat(7) { i ->
            val dow = first.plus(i.toLong())
            Text(
                dow.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = dow.getDisplayName(TextStyle.FULL, locale) },
                textAlign = TextAlign.Center,
                style = Type.label.copy(fontSize = 14.sp),
                color = paper.label,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    byDay: Map<Int, List<Birthday>>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    locale: Locale,
) {
    val first = firstDayOfWeek(locale)
    val lead = (month.atDay(1).dayOfWeek.value - first.value + 7) % 7
    val length = month.lengthOfMonth()
    val weeks = (lead + length + 6) / 7
    Column(Modifier.fillMaxWidth()) {
        repeat(weeks) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val day = week * 7 + col - lead + 1
                    if (day in 1..length) {
                        DayCell(
                            day = day,
                            people = byDay[day].orEmpty(),
                            isToday = month.atDay(day) == today,
                            isSelected = selected == day,
                            onClick = { onSelect(day) },
                            label = month.atDay(day).longDay(),
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f).height(46.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    people: List<Birthday>,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val paper = LocalPaper.current
    val description = buildString {
        append(label)
        if (isToday) append(", today")
        if (people.isNotEmpty()) {
            append(", ").append(
                people.joinToString { "${it.name}, ${it.occasion().lowercase()}" + if (it.favorite.isFavorite) ", ${it.favorite.label.lowercase()}" else "" },
            )
        }
    }
    val shape = remember(day) { WonkyShape(day * 1.7f) }
    val marked = people.isNotEmpty()
    // A heart friend's day is pink, like their bar in the list, with a heart on the corner;
    // a star friend's day gets a gold star. Hearts win when both share a day.
    val best = people.map { it.favorite }.minByOrNull { it.rank } ?: Favorite.NONE
    val loved = best == Favorite.HEART
    Box(
        modifier
            .height(46.dp)
            .squishSelect(isSelected, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                this.selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(40.dp, 42.dp)
                .then(
                    when {
                        isSelected -> Modifier.background(Kawaii.Cloud, shape).border(2.dp, paper.label, shape)
                        loved -> Modifier.background(Kawaii.Card, shape)
                        marked -> Modifier.background(paper.bar, shape)
                        else -> Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isToday) {
                Canvas(Modifier.size(38.dp, 34.dp).offset(y = 1.dp)) {
                    scale(size.width / 24f, size.height / 22f, pivot = Offset.Zero) { fillSvg(TODAY_HEART, Kawaii.Cloud) }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val strong = marked || isToday || isSelected
                Text(
                    "$day",
                    style = fredoka(16, 19, if (strong) FontWeight.Bold else FontWeight.Medium),
                    color = when {
                        isToday || isSelected || loved -> Kawaii.CardInk
                        marked -> paper.barInk
                        else -> paper.ink.copy(alpha = 0.78f)
                    },
                )
                if (marked) PersonFace(people.first(), 17.dp)
            }
            FavoriteSticker(best, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-4).dp), size = 13.dp, rotation = 16f)
        }
    }
}
