package com.bdaycal.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bdaycal.app.data.Face
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.data.Kind
import com.bdaycal.app.domain.Upcoming
import com.bdaycal.app.domain.faceOrDefault
import com.bdaycal.app.domain.firstName
import com.bdaycal.app.domain.longDay
import com.bdaycal.app.domain.milestone
import com.bdaycal.app.domain.occasion
import com.bdaycal.app.ui.components.BoxLabel
import com.bdaycal.app.ui.components.CloudTitle
import com.bdaycal.app.ui.components.CalendarPage
import com.bdaycal.app.ui.components.ConfettiBurst
import com.bdaycal.app.ui.components.Doodle
import com.bdaycal.app.ui.components.DoodleLayer
import com.bdaycal.app.ui.components.DottedRule
import com.bdaycal.app.ui.components.Drawn
import com.bdaycal.app.ui.components.FaceAvatar
import com.bdaycal.app.ui.components.FavoriteFloaters
import com.bdaycal.app.ui.components.FavoriteSticker
import com.bdaycal.app.ui.components.HeartToggle
import com.bdaycal.app.ui.components.shapeAt
import com.bdaycal.app.ui.components.PersonBar
import com.bdaycal.app.ui.components.PersonFace
import com.bdaycal.app.ui.components.PillButton
import com.bdaycal.app.ui.components.RoundButton
import com.bdaycal.app.ui.components.WonkyPillShape
import com.bdaycal.app.ui.components.WonkyShape
import com.bdaycal.app.ui.components.Bar
import com.bdaycal.app.ui.components.squishClick
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type
import com.bdaycal.app.ui.theme.avatarColor
import com.bdaycal.app.ui.theme.fredoka
import java.time.LocalDate

private val HomeDoodles = listOf(
    Doodle(star = true, x = 22.dp, y = 64.dp, size = 18.dp, rotation = -8f),
    Doodle(star = false, x = 40.dp, y = 120.dp, size = 18.dp, rotation = 10f, fromRight = true),
    Doodle(star = false, x = 6.dp, y = 300.dp, size = 16.dp, rotation = -12f),
    Doodle(star = true, x = 4.dp, y = 400.dp, size = 16.dp, rotation = 14f, fromRight = true),
    Doodle(star = true, x = 4.dp, y = 520.dp, size = 16.dp),
    Doodle(star = false, x = 4.dp, y = 610.dp, size = 16.dp, rotation = 8f, fromRight = true),
    Doodle(star = true, x = 30.dp, y = 694.dp, size = 14.dp, rotation = -10f),
)

@Composable
fun UpcomingContent(
    items: List<Upcoming>,
    today: LocalDate,
    notificationsAllowed: Boolean,
    playConfetti: Boolean,
    onConfettiDone: () -> Unit,
    onOpen: (Upcoming) -> Unit,
    onAdd: () -> Unit,
    onImport: () -> Unit,
    onAllowNotifications: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    favouritesOnly: Boolean = false,
    onFavouritesOnly: (Boolean) -> Unit = {},
) {
    Box(modifier) {
        DoodleLayer(HomeDoodles)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                Header(today, favouritesOnly, onFavouritesOnly.takeIf { items.isNotEmpty() }, onSettings)
            }
            if (items.isEmpty()) {
                item(key = "empty") { EmptyState(onAdd, onImport) }
                return@LazyColumn
            }
            val shown = if (favouritesOnly) items.filter { it.birthday.favorite.isFavorite } else items
            if (shown.isEmpty()) {
                item(key = "no-favourites") { NoFavourites(onShowAll = { onFavouritesOnly(false) }) }
                return@LazyColumn
            }

            val soonest = shown.first().daysUntil
            val next = shown.takeWhile { it.daysUntil == soonest }
            val rest = shown.drop(next.size)

            item(key = "next") {
                NextCard(
                    group = next,
                    playConfetti = playConfetti,
                    onConfettiDone = onConfettiDone,
                    onOpen = onOpen,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
            }
            if (!notificationsAllowed) {
                item(key = "reminders-off") { RemindersOff(onAllowNotifications) }
            }
            rest.groupBy { it.date }.forEach { (date, list) ->
                item(key = "day-$date") { DayGroup(date, list, onOpen) }
            }
        }
    }
}

/**
 * The cloud title and today's date, with settings on the right. On the left, when there is anyone
 * to show, a heart switches the list to favourites only.
 */
@Composable
private fun Header(
    today: LocalDate,
    favouritesOnly: Boolean,
    onFavouritesOnly: ((Boolean) -> Unit)?,
    onSettings: () -> Unit,
) {
    val paper = LocalPaper.current
    Box(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            CloudTitle(if (favouritesOnly) "Favourites" else "Birthdays", Modifier.padding(horizontal = 40.dp))
            Text(today.longDay(), style = Type.label.copy(fontSize = Type.label.fontSize * 0.94f), color = paper.label)
        }
        if (onFavouritesOnly != null) {
            HeartToggle(
                on = favouritesOnly,
                onToggle = onFavouritesOnly,
                contentDescription = "Favourites only",
                seed = 8f,
                offColor = Color.Transparent,
                burst = false,
                modifier = Modifier.align(Alignment.TopStart).offset(x = (-10).dp, y = (-2).dp),
            )
        }
        RoundButton(
            contentDescription = "Settings",
            seed = 9f,
            onClick = onSettings,
            color = Color.Transparent,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-2).dp),
        ) { Drawn.Gear(hole = paper.sheet) }
    }
}

/** A bar for each person on one date. Each bar carries the date itself, on a little calendar page. */
@Composable
private fun DayGroup(date: LocalDate, list: List<Upcoming>, onOpen: (Upcoming) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.forEach { item ->
            val b = item.birthday
            val line = item.years?.let { b.milestone(it) } ?: b.occasion()
            PersonBar(
                b, line, onClick = { onOpen(item) }, days = item.daysUntil, date = date,
                description = "${b.name}, $line, ${date.longDay()}, in ${item.daysUntil} ${if (item.daysUntil == 1) "day" else "days"}",
            )
        }
    }
}

private fun names(group: List<Upcoming>): String {
    val all = group.map { it.birthday.name.trim() }
    return when (all.size) {
        1 -> all[0]
        2 -> "${firstName(all[0])} and ${firstName(all[1])}"
        3 -> "${firstName(all[0])}, ${firstName(all[1])} and ${firstName(all[2])}"
        else -> "${firstName(all[0])}, ${firstName(all[1])} and ${all.size - 2} others"
    }
}

/**
 * The next date, as a big hand-cut pink card on a lilac sheet, with bunting along the top. Everything
 * is inside the card: under the name, the countdown (or "Tomorrow!", or "Today!"), a dotted line and
 * a calendar page with the date. On the day itself: a party hat and confetti. Remembrance days stay
 * quiet: no bunting, hat, sparkles or confetti.
 */
@Composable
fun NextCard(
    group: List<Upcoming>,
    playConfetti: Boolean,
    onConfettiDone: () -> Unit,
    onOpen: (Upcoming) -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = group.first()
    val b = first.birthday
    val days = first.daysUntil
    val isToday = days == 0
    val remembrance = group.any { it.birthday.kind == Kind.DEATH }
    val party = isToday && !remembrance && group.any { it.birthday.kind.celebratory }
    // A star or heart friend on the card: their shape in the bunting and round the face, a sticker,
    // and on the day a bigger party. Hearts win when both are on the same day.
    val motif = if (remembrance) Favorite.NONE else group.map { it.birthday.favorite }.minBy { it.rank }
    val loved = motif.isFavorite

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 9.dp)
                .squishClick(onClickLabel = "Open details") { onOpen(first) },
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = (-7).dp, y = 9.dp)
                    .background(Kawaii.CardBack, WonkyShape(62f)),
            )
            Box(Modifier.matchParentSize().background(Kawaii.Card, WonkyShape(61f)))
            if (!remembrance) Bunting(Modifier.matchParentSize(), confetti = party, motif = motif)

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = if (isToday) 48.dp else 34.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeroFaces(group, party, motif)
                Text(
                    names(group),
                    style = Type.heroName,
                    color = Kawaii.CardInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val what = if (group.size == 1) {
                    first.years?.let { b.milestone(it) } ?: b.occasion()
                } else null
                if (what != null) {
                    Text(
                        if (isToday) "$what today" else what,
                        style = Type.heroLine,
                        color = Kawaii.CardSoft,
                        textAlign = TextAlign.Center,
                    )
                }
                // When: the countdown, a dotted line, then the date on a calendar page.
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.weight(1f, fill = false).semantics { heading() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            isToday -> Row(verticalAlignment = Alignment.CenterVertically) {
                                if (party) Drawn.Sparkle(16.dp)
                                Text(
                                    if (party) "Today!" else "Today",
                                    style = Type.todayBig,
                                    color = Kawaii.CloudInk,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 3.dp),
                                )
                                if (party) Drawn.Sparkle(16.dp)
                            }
                            days == 1 -> Text("Tomorrow!", style = Type.todayBig, color = Kawaii.CloudInk, maxLines = 1)
                            else -> {
                                Text("$days", style = Type.countdown, color = Kawaii.CloudInk, maxLines = 1)
                                Text("days to go", style = Type.countdownSmallUnit, color = Kawaii.CloudInk, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    DottedRule(Kawaii.Wind, 58.dp, step = 7.dp)
                    Spacer(Modifier.width(12.dp))
                    CalendarPage(first.date, seed = 71f, big = true)
                }
            }
            FavoriteSticker(motif, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-16).dp), size = 40.dp, rotation = 16f)
            if (party && playConfetti) {
                ConfettiBurst(Modifier.matchParentSize(), favorite = motif, onFinished = onConfettiDone)
            }
        }
    }
}

/** The face (or faces) on the card, each on a white halo, with hearts or stars floating round a favourite's. */
@Composable
private fun HeroFaces(group: List<Upcoming>, party: Boolean, motif: Favorite) {
    val shown = group.take(3)
    val size: Dp = if (shown.size == 1) 100.dp else 76.dp
    val halo = size + 24.dp
    val step = halo - 30.dp
    Box(Modifier.width(halo + step * (shown.size - 1)).height(halo)) {
        shown.forEachIndexed { i, item ->
            Box(
                Modifier
                    .offset(x = step * i)
                    .size(halo)
                    .zIndex((shown.size - i).toFloat()),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.75f), WonkyPillShape(64f + i)))
                PersonFace(
                    item.birthday, size,
                    hat = party && item.birthday.kind.celebratory && i == 0,
                    face = if (party) Face.HAPPY.forKind(item.birthday.kind) else item.birthday.faceOrDefault,
                )
            }
        }
        FavoriteFloaters(motif, Modifier.matchParentSize().zIndex(10f), scale = if (shown.size == 1) 1.15f else 1f)
    }
}

/**
 * A string of pastel flags swagged across the top of the card; confetti bits too on the day.
 * For a star or heart friend ([motif]), every other flag is a star or heart, and some of the confetti too.
 */
@Composable
private fun Bunting(modifier: Modifier, confetti: Boolean, motif: Favorite = Favorite.NONE) {
    val shaped = motif.isFavorite
    val shapeColor = if (motif == Favorite.STAR) Kawaii.Gold else Kawaii.Rose
    Canvas(modifier) {
        val u = density
        val w = size.width
        val p0 = Offset(10 * u, 8 * u)
        val p1 = Offset(w / 2, 38 * u)
        val p2 = Offset(w - 10 * u, 8 * u)
        drawPath(
            Path().apply { moveTo(p0.x, p0.y); quadraticTo(p1.x, p1.y, p2.x, p2.y) },
            Kawaii.Wind, style = Stroke(1.6f * u, cap = StrokeCap.Round),
        )
        val flagStroke = Stroke(2f * u, join = StrokeJoin.Round)
        for (i in 0 until 9) {
            val t = 0.08f + i * 0.105f
            val v = 1 - t
            val bx = v * v * p0.x + 2 * v * t * p1.x + t * t * p2.x
            val by = v * v * p0.y + 2 * v * t * p1.y + t * t * p2.y
            val tx = 2 * v * (p1.x - p0.x) + 2 * t * (p2.x - p1.x)
            val ty = 2 * v * (p1.y - p0.y) + 2 * t * (p2.y - p1.y)
            val l = kotlin.math.hypot(tx, ty)
            val ux = tx / l
            val uy = ty / l
            if (shaped && i % 2 == 1) {
                // A heart or star hanging from the string, tilted with it.
                val tilt = Math.toDegrees(kotlin.math.atan2(ty, tx).toDouble()).toFloat()
                shapeAt(motif, Offset(bx - uy * 12 * u, by + ux * 12 * u), 22 * u, shapeColor, rotation = tilt)
                continue
            }
            val flag = Path().apply {
                moveTo(bx - ux * 11 * u, by - uy * 11 * u)
                lineTo(bx + ux * 11 * u, by + uy * 11 * u)
                lineTo(bx - uy * 22 * u, by + ux * 22 * u)
                close()
            }
            val c = Kawaii.Bunting[i % 5]
            drawPath(flag, c)
            drawPath(flag, c, style = flagStroke)
        }
        if (confetti) {
            val bits = listOf(
                Triple(26, 70, 20), Triple(44, 112, -35), Triple(20, 160, 60), Triple(52, 206, 10), Triple(30, 248, -50),
                Triple(284, 66, -20), Triple(262, 104, 40), Triple(290, 150, -60), Triple(258, 196, 25), Triple(282, 244, 70),
                Triple(84, 62, 50), Triple(228, 58, -30), Triple(40, 274, -15), Triple(272, 278, 35),
            )
            val sx = w / 310f
            val sy = size.height / 298f
            bits.forEachIndexed { i, (x, y, r) ->
                val a = Math.toRadians(r.toDouble())
                val c = kotlin.math.cos(a).toFloat()
                val s = kotlin.math.sin(a).toFloat()
                val cx = x * sx
                val cy = y * sy
                if (shaped && i % 3 == 0) {
                    shapeAt(motif, Offset(cx, cy), 13 * u, if (i % 2 == 0) shapeColor else Kawaii.Star, rotation = r / 2f)
                    return@forEachIndexed
                }
                fun pt(dx: Float, dy: Float) = Offset(cx + (dx * c - dy * s) * u, cy + (dx * s + dy * c) * u)
                val bit = Path().apply {
                    val a0 = pt(-5.5f, -2.4f); moveTo(a0.x, a0.y)
                    val a1 = pt(5.5f, -2.4f); lineTo(a1.x, a1.y)
                    val a2 = pt(5.5f, 2.4f); lineTo(a2.x, a2.y)
                    val a3 = pt(-5.5f, 2.4f); lineTo(a3.x, a3.y)
                    close()
                }
                val color = Kawaii.Bunting[(i + 2) % 5]
                drawPath(bit, color)
                drawPath(bit, color, style = flagStroke)
            }
        }
    }
}

@Composable
private fun RemindersOff(onAllow: () -> Unit) {
    val paper = LocalPaper.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxLabel("Reminders are off")
        Spacer(Modifier.height(6.dp))
        Bar(seed = 77f, color = Color(0xFFFCE39A), minHeight = 60.dp, onClick = onAllow) {
            Spacer(Modifier.width(14.dp))
            Drawn.Bell(on = false, stroke = Kawaii.CardInk)
            Spacer(Modifier.width(12.dp))
            Text(
                "Allow notifications to hear about each date when it comes.",
                style = Type.line,
                color = Kawaii.CardInk,
                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Allow", style = Type.label, color = Kawaii.CloudInk)
            Spacer(Modifier.width(16.dp))
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit, onImport: () -> Unit) {
    val paper = LocalPaper.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(124.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().background(Kawaii.Card, WonkyPillShape(81f)))
            FaceAvatar(Face.SWEET, avatarColor(5), 96.dp, seed = 2.2f)
        }
        Spacer(Modifier.height(18.dp))
        Text("No dates yet", style = fredoka(24, 30, FontWeight.Bold), color = paper.label)
        Spacer(Modifier.height(6.dp))
        Text(
            "Add a birthday, anniversary or remembrance to see a countdown here and get a reminder on the day.",
            style = Type.body,
            color = paper.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(Modifier.height(24.dp))
        PillButton(
            "Add a date", seed = 71f, onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
            icon = { Drawn.Plus(Kawaii.CloudInk) },
        )
        Spacer(Modifier.height(12.dp))
        PillButton(
            "Import from contacts", seed = 72f, onClick = onImport,
            modifier = Modifier.fillMaxWidth(),
            color = paper.bar, textColor = paper.barInk, style = Type.button,
            icon = { Drawn.Contacts() },
        )
    }
}

/** Favourites only, but nobody is hearted yet: say how, and offer the way back. */
@Composable
private fun NoFavourites(onShowAll: () -> Unit) {
    val paper = LocalPaper.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(124.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().background(Kawaii.Card, WonkyPillShape(82f)))
            FavoriteFloaters(Favorite.HEART, Modifier.matchParentSize())
            FaceAvatar(Face.HEART_EYES, avatarColor(4), 92.dp, seed = 2.6f)
        }
        Spacer(Modifier.height(18.dp))
        Text("No favourites yet", style = fredoka(24, 30, FontWeight.Bold), color = paper.label)
        Spacer(Modifier.height(6.dp))
        Text(
            "Open someone's page and make them a star friend or a heart friend. They'll show up here, and heart friends are always reminded.",
            style = Type.body,
            color = paper.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(Modifier.height(24.dp))
        PillButton(
            "Show everyone", seed = 74f, onClick = onShowAll,
            modifier = Modifier.fillMaxWidth(),
            color = paper.bar, textColor = paper.barInk, style = Type.button,
        )
    }
}
