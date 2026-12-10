package com.bdaycal.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.ui.theme.AvatarColors
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type
import kotlin.math.sin
import kotlin.random.Random

/** Glues [phrase] (a date like "Friday 18 December") so a wrapping line breaks before it, not inside it. */
fun String.keepTogether(phrase: String): String = replace(phrase, phrase.replace(' ', ' '))

/**
 * One person on a hand-cut lavender bar: their face, name (with a badge for anniversaries and
 * occasions), a line about the date, and, when [days] is given, a countdown on the right.
 * A heart friend's bar is pink on a lilac paper layer, like the big card, with a heart stuck on the corner;
 * a star friend's stays lavender, on a butter layer with a gold star.
 */
@Composable
fun PersonBar(
    birthday: Birthday,
    line: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    days: Int? = null,
    height: Dp = 60.dp,
    avatar: Dp = 42.dp,
    description: String = "${birthday.name}, $line",
) {
    val paper = LocalPaper.current
    val fav = birthday.favorite
    val heart = fav == Favorite.HEART
    val ink = if (heart) Kawaii.CardInk else paper.barInk
    val soft = if (heart) Kawaii.CardSoft else paper.barSoft
    Box(modifier) {
        if (fav.isFavorite) {
            val back = remember(birthday.id) { WonkyShape(seedOf(birthday.id, 5)) }
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = (-5).dp, y = 6.dp)
                    .background(if (heart) Kawaii.CardBack else Kawaii.Butter, back),
            )
        }
        Bar(
            seed = seedOf(birthday.id, 3),
            color = if (heart) Kawaii.Card else paper.bar,
            minHeight = height,
            onClick = onClick,
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = if (fav.isFavorite) "$description, ${fav.label.lowercase()}" else description
            },
        ) {
            Spacer(Modifier.width(12.dp))
            PersonFace(birthday, avatar)
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clearAndSetSemantics {},
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        birthday.name,
                        style = Type.name,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    KindBadge(birthday.kind, modifier = Modifier.padding(start = 5.dp))
                }
                Text(line, style = Type.line, color = soft, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (days != null) {
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier.clearAndSetSemantics {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("$days", style = Type.days, color = if (heart) Kawaii.CloudInk else paper.num, textAlign = TextAlign.Center)
                    Text(if (days == 1) "day" else "days", style = Type.daysUnit, color = soft)
                }
            }
            Spacer(Modifier.width(16.dp))
        }
        FavoriteSticker(fav, Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-11).dp), size = 22.dp)
    }
}

private class Piece(
    val x: Float,
    val delay: Float,
    val fall: Float,
    val drift: Float,
    val phase: Float,
    val spin: Float,
    val w: Float,
    val h: Float,
    val color: Color,
    /** Drawn as a little heart or star instead of a paper strip. */
    val shaped: Boolean,
)

/**
 * One burst of falling paper confetti, played once on a happy day. For a star or heart friend
 * ([favorite]) it is a bigger party: more pieces, falling for longer, and lots of little stars or hearts.
 * Under "remove animations" the animation jumps straight to its end, so nothing is drawn.
 */
@Composable
fun ConfettiBurst(
    modifier: Modifier = Modifier,
    seed: Int = 7,
    favorite: Favorite = Favorite.NONE,
    onFinished: () -> Unit = {},
) {
    val progress = remember { Animatable(0f) }
    val big = favorite.isFavorite
    val pieces = remember(seed, favorite) {
        val rnd = Random(seed)
        val colors = AvatarColors + Kawaii.Sun + Kawaii.Rose
        // Strong colours, so the shapes still show against the pink card.
        val shapeColors = if (favorite == Favorite.STAR) {
            listOf(Kawaii.Gold, Kawaii.Star, Kawaii.Gold, Kawaii.Rose)
        } else {
            listOf(Kawaii.Rose, Kawaii.Flame, Kawaii.Star, Kawaii.Rose)
        }
        List(if (big) 76 else 44) {
            val shaped = big && rnd.nextFloat() < 0.42f
            Piece(
                x = rnd.nextFloat(),
                delay = rnd.nextFloat() * (if (big) 0.45f else 0.35f),
                fall = 0.75f + rnd.nextFloat() * 0.45f,
                drift = 6f + rnd.nextFloat() * 18f,
                phase = rnd.nextFloat() * 6.28f,
                spin = (rnd.nextFloat() - 0.5f) * 4f,
                w = if (shaped) 11f + rnd.nextFloat() * 7f else 5f + rnd.nextFloat() * 5f,
                h = 9f + rnd.nextFloat() * 8f,
                color = if (shaped) shapeColors[rnd.nextInt(shapeColors.size)] else colors[rnd.nextInt(colors.size)],
                shaped = shaped,
            )
        }
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = if (big) 3800 else 2800, easing = LinearEasing))
        onFinished()
    }
    Canvas(modifier) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val scale = density
        pieces.forEach { piece ->
            val t = ((p - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (t <= 0f) return@forEach
            val y = -24f * scale + t * (size.height + 48f * scale) * piece.fall
            val x = piece.x * size.width + sin(t * 7f + piece.phase) * piece.drift * scale
            val alpha = (if (t > 0.75f) ((1f - t) / 0.25f) else 1f).coerceIn(0f, 1f)
            if (piece.shaped) {
                // Hearts and stars flutter down upright instead of tumbling.
                shapeAt(favorite, Offset(x, y), piece.w * scale, piece.color, alpha, rotation = sin(t * 9f + piece.phase) * 22f)
                return@forEach
            }
            val w = piece.w * scale
            val h = piece.h * scale
            rotate(degrees = piece.phase * 57f + t * piece.spin * 360f, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = piece.color,
                    topLeft = Offset(x - w / 2, y - h / 2),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(1.5f * scale),
                    alpha = alpha,
                )
            }
        }
    }
}
