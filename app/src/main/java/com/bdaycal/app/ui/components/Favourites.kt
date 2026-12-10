package com.bdaycal.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdaycal.app.data.Favorite
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// ---- Favourites come in two kinds. Star friends get a gold star sticker on a butter paper layer and
// a starry party on their day. Heart friends get a pink box with a heart sticker, a heart party, and
// reminders they can't miss. Each kind draws its own little shape: hearts or stars.

/** A heart [width] px across, centred on [center]. Uses the same outline as the doodle hearts. */
fun DrawScope.heartAt(center: Offset, width: Float, color: Color, alpha: Float = 1f, rotation: Float = 0f) {
    // HEART spans x 2.7..21.3 and y 4.4..21 of its 24-unit square.
    val s = width / 18.6f
    rotate(rotation, pivot = center) {
        translate(center.x - 12f * s, center.y - 12.7f * s) {
            scale(s, pivot = Offset.Zero) { drawPath(svg(HEART), color, alpha) }
        }
    }
}

/** A soft-cornered star [width] px across, centred on [center], like the doodle stars. */
fun DrawScope.starAt(center: Offset, width: Float, color: Color, alpha: Float = 1f, rotation: Float = 0f) {
    // STAR spans x 3.3..20.7 and y 2.8..20.3; the stroke rounds its points.
    val s = width / 19f
    rotate(rotation, pivot = center) {
        translate(center.x - 12f * s, center.y - 11.8f * s) {
            scale(s, pivot = Offset.Zero) {
                drawPath(svg(STAR), color, alpha)
                drawPath(svg(STAR), color, alpha, style = Stroke(1.6f, join = StrokeJoin.Round))
            }
        }
    }
}

/** [favorite]'s shape: a heart for a heart friend, a star for a star friend. */
fun DrawScope.shapeAt(favorite: Favorite, center: Offset, width: Float, color: Color, alpha: Float = 1f, rotation: Float = 0f) {
    if (favorite == Favorite.STAR) starAt(center, width, color, alpha, rotation)
    else heartAt(center, width, color, alpha, rotation)
}

/** The colours [favorite]'s little shapes come in, strongest first. */
fun shapeColors(favorite: Favorite): List<Color> =
    if (favorite == Favorite.STAR) listOf(Kawaii.Gold, Kawaii.Star, Kawaii.Sun)
    else listOf(Kawaii.Rose, Kawaii.Flame, Kawaii.Heart)

/** The little white shine on a filled sticker, in its 24-unit square. */
private fun DrawScope.shine(at: Offset) {
    rotate(-35f, pivot = at) {
        drawOval(Color.White, Offset(at.x - 2f, at.y - 1.2f), Size(4f, 2.5f), alpha = 0.85f)
    }
}

/** A filled heart or star with a shine, on a 24-unit square. */
private fun DrawScope.filledShape(favorite: Favorite) {
    if (favorite == Favorite.STAR) {
        fillSvg(STAR, Kawaii.Gold)
        strokeSvg(STAR, Kawaii.Gold, 1.8f)
        shine(Offset(9.6f, 9.8f))
    } else {
        fillSvg(HEART, Kawaii.Rose)
        shine(Offset(7.4f, 9.6f))
    }
}

/** A heart or star stuck on at an angle, like a sticker on the corner of a box. Nothing for [Favorite.NONE]. */
@Composable
fun FavoriteSticker(favorite: Favorite, modifier: Modifier = Modifier, size: Dp = 22.dp, rotation: Float = 14f) {
    if (!favorite.isFavorite) return
    Glyph(size, modifier.rotate(rotation).clearAndSetSemantics {}) { filledShape(favorite) }
}

/** A heart or star icon: filled when [filled], otherwise a [stroke] outline. */
@Composable
fun FavoriteIcon(favorite: Favorite, filled: Boolean, stroke: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) =
    Glyph(size, modifier) {
        when {
            filled -> filledShape(favorite)
            favorite == Favorite.STAR -> strokeSvg(STAR, stroke, 2f)
            else -> strokeSvg(HEART, stroke, 2.2f)
        }
    }

@Composable
fun HeartIcon(filled: Boolean, stroke: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) =
    FavoriteIcon(Favorite.HEART, filled, stroke, modifier, size)

/** Three little hearts or stars floating round the edges of whatever this fills, such as a face or its halo. */
@Composable
fun FavoriteFloaters(favorite: Favorite, modifier: Modifier = Modifier, scale: Float = 1f) {
    if (!favorite.isFavorite) return
    val colors = shapeColors(favorite)
    Canvas(modifier.clearAndSetSemantics {}) {
        val u = density * scale
        shapeAt(favorite, Offset(size.width * 0.04f, size.height * 0.16f), 15 * u, colors[0], rotation = -18f)
        shapeAt(favorite, Offset(size.width * 0.99f, size.height * 0.34f), 19 * u, colors[1], rotation = 14f)
        shapeAt(favorite, Offset(size.width * 0.1f, size.height * 0.86f), 11 * u, colors[0], rotation = 10f)
    }
}

/** Turning on makes [pop] bounce and runs [ring] from 0 to 1 while little shapes fly out; turning off just bounces. */
@Composable
private fun rememberPop(on: Boolean): Pair<Animatable<Float, AnimationVector1D>, Animatable<Float, AnimationVector1D>> {
    val pop = remember { Animatable(1f) }
    val ring = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(on) }
    LaunchedEffect(on) {
        if (on == shown) return@LaunchedEffect
        shown = on
        if (on) {
            launch {
                ring.snapTo(0f)
                ring.animateTo(1f, tween(durationMillis = 720, easing = LinearOutSlowInEasing))
            }
            pop.snapTo(0.6f)
            pop.animateTo(1f, spring(dampingRatio = 0.32f, stiffness = 520f))
        } else {
            pop.snapTo(0.85f)
            pop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 700f))
        }
    }
    return pop to ring
}

/** Draws the ring of little shapes flying out of the middle, [t] of the way out. */
private fun Modifier.burst(favorite: Favorite, t: () -> Float, reach: Float = 1f): Modifier = drawWithContent {
    drawContent()
    val p = t()
    if (p >= 1f) return@drawWithContent
    val c = Offset(size.width / 2, size.height / 2)
    val colors = shapeColors(favorite)
    val r0 = size.height * 0.42f
    for (i in 0 until 7) {
        val a = Math.toRadians((i * 360.0 / 7) - 90 + (i % 2) * 12)
        val rx = (size.width / 2 - r0) * reach + r0 + size.height * 0.62f * p
        val ry = r0 + size.height * 0.62f * p
        val at = Offset(c.x + cos(a).toFloat() * rx, c.y + sin(a).toFloat() * ry)
        shapeAt(favorite, at, (9f - 3f * p) * density, colors[i % 3], alpha = (1f - p * p).coerceIn(0f, 1f), rotation = (i - 3) * 9f)
    }
}

/** A round hand-cut button with a heart that can be on or off, like the favourites filter. */
@Composable
fun HeartToggle(
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    contentDescription: String,
    seed: Float,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    offColor: Color = LocalPaper.current.bar,
    burst: Boolean = true,
) {
    val paper = LocalPaper.current
    val shape = remember(seed) { WonkyPillShape(seed) }
    val (pop, ring) = rememberPop(on)
    Box(
        modifier
            .squishToggle(on) { onToggle(it) }
            .semantics { this.contentDescription = contentDescription }
            .size(size)
            .then(if (burst) Modifier.burst(Favorite.HEART, { ring.value }) else Modifier)
            .background(if (on) Kawaii.Cloud else offColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        HeartIcon(
            filled = on,
            stroke = paper.label,
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        )
    }
}

/** What being a star or heart friend means, under the picker. */
fun Favorite.promise(): String = when (this) {
    Favorite.STAR -> "Star friends stand out in your lists and get a starry party on their day."
    Favorite.HEART -> "Heart friends are never forgotten: reminders a week, 3 days and a day ahead, " +
        "then twice on the day, even with reminders off."
    Favorite.NONE -> "Make them a star friend to stand out, or a heart friend so you never miss their day."
}

/**
 * Star friend or heart friend: two hand-cut pills, at most one on. Tapping the one that's on turns
 * it off. The choice's [Favorite.promise] is spelled out underneath.
 */
@Composable
fun FriendPicker(value: Favorite, onChange: (Favorite) -> Unit, modifier: Modifier = Modifier) {
    val paper = LocalPaper.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FriendChip(Favorite.STAR, value == Favorite.STAR, seed = 58f) {
                onChange(if (value == Favorite.STAR) Favorite.NONE else Favorite.STAR)
            }
            FriendChip(Favorite.HEART, value == Favorite.HEART, seed = 59f) {
                onChange(if (value == Favorite.HEART) Favorite.NONE else Favorite.HEART)
            }
        }
        Text(
            value.promise(),
            style = Type.small,
            color = paper.ink.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, start = 8.dp, end = 8.dp),
        )
    }
}

@Composable
private fun FriendChip(kind: Favorite, on: Boolean, seed: Float, onClick: () -> Unit) {
    val paper = LocalPaper.current
    val shape = remember(seed) { WonkyPillShape(seed) }
    val (pop, ring) = rememberPop(on)
    Row(
        Modifier
            .squishToggle(on) { onClick() }
            .height(44.dp)
            .burst(kind, { ring.value }, reach = 0.35f)
            .background(if (!on) paper.bar else if (kind == Favorite.STAR) Kawaii.Butter else Kawaii.Cloud, shape)
            .then(if (on) Modifier.border(2.dp, paper.label, shape) else Modifier)
            .padding(start = 13.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FavoriteIcon(
            kind,
            filled = on,
            stroke = paper.label,
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        )
        Spacer(Modifier.width(8.dp))
        Text(
            kind.label,
            style = Type.label.copy(fontSize = 15.sp),
            color = if (on) Kawaii.CardInk else paper.barInk,
            maxLines = 1,
        )
    }
}
