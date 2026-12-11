package com.bdaycal.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bdaycal.app.data.Birthday
import com.bdaycal.app.data.Face
import com.bdaycal.app.data.Kind
import com.bdaycal.app.domain.faceOrDefault
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.avatarColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---- Avatars: a soft pastel blob with a little face drawn on it. Drawn on a 100-unit square.

private val blobCache = HashMap<Float, Path>()

/** A slightly lumpy circle; each [seed] gives its own lumps. */
private fun blobPath(seed: Float): Path = blobCache.getOrPut(seed) {
    val pts = List(24) { i ->
        val t = i / 24f * 2 * PI.toFloat()
        val r = 46 * (1 + 0.035f * sin(2 * t + seed) + 0.025f * sin(3 * t + seed * 2))
        Offset(50 + r * cos(t), 50 + r * sin(t))
    }
    smoothPath(pts, 1f)
}

/** Just the blob, filling the canvas: for colour swatches. */
fun DrawScope.blob(seed: Float, color: Color) =
    scale(size.width / 100f, pivot = Offset.Zero) { drawPath(blobPath(seed), color) }

private const val SMILE = "M33,58 Q50,74 67,58"
private const val HAPPY_EYES = "M31,47 Q38,37 45,47 M55,47 Q62,37 69,47"
private const val GRIN_MOUTH = "M32,56 Q50,58 68,56 Q66,78 50,78 Q34,78 32,56 Z"
private const val OPEN_SMILE = "M38,58 Q50,60 62,58 Q60,73 50,73 Q40,73 38,58 Z"

/** Over the crown and down both sides, leaving the face clear. Reaches a little past the blob. */
private const val VEIL =
    "M7,78 C-1,44 18,1 50,1 C82,1 101,44 93,78 C88,62 86,42 78,30 C68,18 32,18 22,30 C14,42 12,62 7,78 Z"
private const val BOW_TIE = "M50,83 L35,75.5 Q32,83 35,90.5 Z M50,83 L65,75.5 Q68,83 65,90.5 Z"
private const val TEARS =
    "M25,47 C27.5,51 30,54 30,57 A5,5 0 0 1 20,57 C20,54 22.5,51 25,47 Z " +
        "M75,47 C77.5,51 80,54 80,57 A5,5 0 0 1 70,57 C70,54 72.5,51 75,47 Z"
private const val DIAMOND = "M69.5,60 L80.5,60 L85,65.5 L75,75 L65,65.5 Z"

/** A four-pointed twinkle, [r] units from the middle to each point. */
private fun twinkle(cx: Int, cy: Int, r: Int): String {
    val k = r / 5f
    return "M$cx,${cy - r} Q${cx + k},${cy - k} ${cx + r},$cy Q${cx + k},${cy + k} $cx,${cy + r} " +
        "Q${cx - k},${cy + k} ${cx - r},$cy Q${cx - k},${cy - k} $cx,${cy - r} Z"
}

private val Tear = Color(0xFF74BCEF)
private val Gold = Color(0xFFE9AA3C)

/** Two five-pointed star eyes, filled. */
private val starEyes: Path by lazy {
    Path().apply {
        for (cx in listOf(38f, 62f)) {
            for (i in 0 until 10) {
                val a = (-90 + i * 36) * PI.toFloat() / 180
                val r = if (i % 2 == 0) 10f else 4.6f
                val x = cx + r * cos(a)
                val y = 45f + r * sin(a)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }
}

private fun loveHeart(x: Int) = "M$x,66 c-4,-3 -7,-5 -7,-8 a3.5,3.5 0 0,1 7,-1 a3.5,3.5 0 0,1 7,1 c0,3 -3,5 -7,8z"

/** The 24-unit [HEART] icon, centred on ([cx], [cy]) and [w] units wide. */
private fun DrawScope.heart(cx: Float, cy: Float, w: Float, color: Color = Kawaii.Rose) {
    val s = w / 18.6f
    translate(cx - 12f * s, cy - 12.5f * s) {
        scale(s, pivot = Offset.Zero) { fillSvg(HEART, color) }
    }
}

/** [skin] is the blob's colour, for little hands. */
private fun DrawScope.drawFace(face: Face, stroke: Float, skin: Color) {
    val ink = Kawaii.FaceInk
    fun dot(x: Float) = drawOval(ink, Offset(x - 4.2f, 44f - 5.6f), Size(8.4f, 11.2f))
    fun leftCheek() = drawOval(Kawaii.Blush, Offset(20f, 55.5f), Size(14f, 9f), alpha = 0.55f)
    fun cheeks() {
        leftCheek()
        drawOval(Kawaii.Blush, Offset(66f, 55.5f), Size(14f, 9f), alpha = 0.55f)
    }
    fun sweet() {
        dot(38f); dot(62f)
        strokeSvg(SMILE, ink, stroke)
        cheeks()
    }
    when (face) {
        Face.SWEET -> {
            dot(38f); dot(62f)
            strokeSvg(SMILE, ink, stroke)
            cheeks()
        }
        Face.HAPPY -> {
            strokeSvg("M31,47 Q38,37 45,47 M55,47 Q62,37 69,47 $SMILE", ink, stroke)
            cheeks()
        }
        Face.WINK -> {
            dot(38f)
            strokeSvg("M56,40 L67,44.5 L56,49 $SMILE", ink, stroke)
        }
        Face.LASHES -> strokeSvg(
            "M31,42 Q38,50 45,42 M55,42 Q62,50 69,42 M31,42 l-3,-3 M34.5,39.5 l-1,-4 M69,42 l3,-3 M65.5,39.5 l1,-4 $SMILE",
            ink, stroke,
        )
        Face.GRIN -> {
            dot(38f); dot(62f)
            fillSvg("M32,56 Q50,58 68,56 Q66,78 50,78 Q34,78 32,56 Z", ink)
        }
        Face.LOVE -> {
            dot(38f); dot(62f)
            strokeSvg(SMILE, ink, stroke)
            fillSvg(loveHeart(25) + " " + loveHeart(75), Kawaii.Blush, 0.55f)
        }

        // Weddings.
        Face.BRIDE -> {
            sweet()
            fillSvg(VEIL, Color.White, 0.9f)
            drawCircle(Kawaii.Blush, 3.4f, Offset(36f, 12.5f))
            drawCircle(Kawaii.Blush, 4f, Offset(50f, 10f))
            drawCircle(Kawaii.Blush, 3.4f, Offset(64f, 12.5f))
        }
        Face.KISS -> {
            strokeSvg(HAPPY_EYES, ink, stroke)
            strokeSvg("M46,56 Q55,56.5 50,61.5 Q55,66.5 46,67", ink, stroke)
            cheeks()
            heart(78f, 75f, 16f)
        }
        Face.GROOM -> {
            dot(38f); dot(62f)
            strokeSvg("M38,57 Q50,69 62,57", ink, stroke)
            cheeks()
            fillSvg(BOW_TIE, ink)
            strokeSvg(BOW_TIE, ink, 3f)
            drawCircle(ink, 4.6f, Offset(50f, 83f))
        }
        Face.HEART_EYES -> {
            heart(38f, 44f, 18f)
            heart(62f, 44f, 18f)
            fillSvg(OPEN_SMILE, ink)
            cheeks()
        }
        Face.HAPPY_TEARS -> {
            strokeSvg(HAPPY_EYES, ink, stroke)
            fillSvg(GRIN_MOUTH, ink)
            fillSvg(TEARS, Tear)
        }
        Face.HUG -> {
            dot(38f); dot(62f)
            strokeSvg("M41,57 Q50,66 59,57", ink, stroke)
            cheeks()
            heart(50f, 81f, 30f)
            // Little paws, a paler shade of the blob, holding the heart's sides.
            val paw = lerp(skin, Color.White, 0.5f)
            drawOval(paw, Offset(29f, 75.5f), Size(12f, 11f))
            drawOval(paw, Offset(59f, 75.5f), Size(12f, 11f))
        }

        // Engagements.
        Face.RING -> {
            dot(38f); dot(62f)
            strokeSvg("M34,57 Q44,70 54,57", ink, stroke)
            leftCheek()
            drawCircle(Gold, 9.5f, Offset(75f, 83f), style = Stroke(5.5f))
            fillSvg(DIAMOND, Color.White)
            strokeSvg("M65.5,65.5 H84.5", Tear, 2f)
            fillSvg(twinkle(89, 53, 6), Color.White)
        }
        Face.STARRY -> {
            drawPath(starEyes, ink)
            drawPath(starEyes, ink, style = Stroke(2.5f, join = StrokeJoin.Round))
            fillSvg(OPEN_SMILE, ink)
            drawOval(Kawaii.Blush, Offset(45f, 66f), Size(10f, 5.5f))
            cheeks()
        }
        Face.SPARKLE -> {
            for (x in listOf(38f, 62f)) {
                drawOval(ink, Offset(x - 6f, 36f), Size(12f, 15f))
                drawCircle(Color.White, 2.8f, Offset(x + 2f, 40f))
                drawCircle(Color.White, 1.4f, Offset(x - 2.5f, 47f))
            }
            strokeSvg("M43,59 Q50,66 57,59", ink, stroke)
            cheeks()
            fillSvg(twinkle(80, 22, 9) + " " + twinkle(22, 28, 5), Color.White)
        }
        Face.SWOON -> {
            strokeSvg("M31,42 Q38,50 45,42 M55,42 Q62,50 69,42 $SMILE", ink, stroke)
            cheeks()
            heart(29f, 19f, 11f)
            heart(50f, 11f, 13f)
            heart(71f, 19f, 11f)
        }
        Face.GASP -> {
            dot(38f); dot(62f)
            strokeSvg("M31,31 Q38,26 45,31 M55,31 Q62,26 69,31", ink, stroke * 0.8f)
            drawOval(ink, Offset(44f, 57f), Size(12f, 14f))
            cheeks()
        }
        Face.SHY -> {
            strokeSvg("M32,38 L43,44 L32,50 M68,38 L57,44 L68,50", ink, stroke)
            strokeSvg("M41,62 Q45.5,58 50,62 Q54.5,66 59,62", ink, stroke)
            drawOval(Kawaii.Blush, Offset(17f, 53f), Size(18f, 12f), alpha = 0.7f)
            drawOval(Kawaii.Blush, Offset(65f, 53f), Size(18f, 12f), alpha = 0.7f)
            strokeSvg("M22,55 l-2.5,7 M27,55 l-2.5,7 M32,55 l-2.5,7 M70,55 l-2.5,7 M75,55 l-2.5,7 M80,55 l-2.5,7", Kawaii.Rose, 1.8f)
        }
    }
}

/** Five white petals round a yellow middle: remembrance, instead of a face. */
private fun DrawScope.drawFlower() {
    repeat(5) { i ->
        val g = (i * 72 - 90) * PI.toFloat() / 180
        drawCircle(Color.White, 10f, Offset(50 + 14 * cos(g), 50 + 14 * sin(g)))
    }
    drawCircle(Kawaii.Sun, 7f, Offset(50f, 50f))
}

/** Thicker lines on small faces, so they stay readable. In 100-unit terms. */
private fun strokeFor(size: Dp) = when {
    size >= 64.dp -> 4f
    size >= 40.dp -> 5f
    size >= 30.dp -> 6f
    else -> 8f
}

/** A face on a blob. [face] null draws the remembrance flower instead. */
@Composable
fun FaceAvatar(
    face: Face?,
    color: Color,
    size: Dp,
    seed: Float,
    modifier: Modifier = Modifier,
    hat: Boolean = false,
) {
    Box(modifier.size(size).clearAndSetSemantics {}) {
        Canvas(Modifier.size(size)) {
            scale(this.size.width / 100f, pivot = Offset.Zero) {
                drawPath(blobPath(seed), color)
                if (face == null) drawFlower() else drawFace(face, strokeFor(size), color)
            }
        }
        if (hat) {
            PartyHat(
                Modifier
                    .offset(x = size * 0.42f, y = size * -0.5f)
                    .size(size * 0.56f, size * 0.66f)
                    .rotate(18f),
            )
        }
    }
}

/** Someone's avatar: their face and colour, or the flower for a remembrance. */
@Composable
fun PersonFace(
    birthday: Birthday,
    size: Dp,
    modifier: Modifier = Modifier,
    hat: Boolean = false,
    face: Face = birthday.faceOrDefault,
) {
    if (birthday.kind == Kind.DEATH) {
        FaceAvatar(null, Kawaii.Remembrance, size, seedOf(birthday.id), modifier)
    } else {
        FaceAvatar(face, avatarColor(birthday.colorIndex), size, seedOf(birthday.id), modifier, hat = hat)
    }
}

/** A striped party hat with a scalloped trim and a pompom. */
@Composable
fun PartyHat(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        scale(size.width / 44f, size.height / 52f, pivot = Offset.Zero) {
            fillSvg("M5 48 L39 48 L22 8 Z", Color(0xFFA9CFF2))
            strokeSvg("M5 48 L39 48 L22 8 Z", Color(0xFFA9CFF2), 3f)
            strokeSvg("M13.5 28 L30.5 28 M9.5 38 L34.5 38", Color.White, 3.2f)
            val trim = "M3 49 q4.75 -5 9.5 0 q4.75 -5 9.5 0 q4.75 -5 9.5 0 q4.75 -5 9.5 0"
            fillSvg(trim, Color(0xFFF6A9C1))
            strokeSvg(trim, Color(0xFFF6A9C1), 3f)
            drawCircle(Kawaii.Sun, 6f, Offset(22f, 7f))
        }
    }
}

/** A little heart, ring or star after a name, for anything that isn't a birthday or a remembrance. */
@Composable
fun KindBadge(kind: Kind, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    when (kind) {
        Kind.MARRIAGE -> Glyph(size, modifier) { fillSvg(HEART, Kawaii.Rose) }
        Kind.ENGAGEMENT -> Glyph(size, modifier) {
            fillSvg("M7.5 4.5h9l4 5L12 20.5 3.5 9.5z", Kawaii.Rose)
            strokeSvg("M3.8 9.5h16.4", Color.White, 1.4f)
        }
        Kind.OTHER -> Glyph(size, modifier) {
            val star = "M12 2.8l2.6 5.6 6.1.7-4.5 4.2 1.2 6-5.4-3.1-5.4 3.1 1.2-6L3.3 9.1l6.1-.7z"
            fillSvg(star, Kawaii.Rose)
            strokeSvg(star, Kawaii.Rose, 1.5f)
        }
        Kind.BIRTHDAY, Kind.DEATH -> Unit
    }
}

// ---- Icons, drawn to match: filled pastel shapes, round line ends. All on a 24-unit square.

object Drawn {
    @Composable
    fun Cake(active: Boolean, stroke: Color, size: Dp = 22.dp) = Glyph(size) {
        fillSvg("M12 2.2c1.2 1.3 1.6 2.4 0 3.7-1.6-1.3-1.2-2.4 0-3.7z", Kawaii.Flame)
        if (active) {
            drawRoundRect(stroke, Offset(11f, 6.5f), Size(2f, 4f), CornerRadius(1f))
            drawRoundRect(Kawaii.Star, Offset(3.5f, 10f), Size(17f, 11f), CornerRadius(4f))
            strokeSvg("M4 14.4c1.6 1.4 3.3 1.4 4.6 0 1.2 1.4 2.9 1.4 3.4 0 .8 1.4 2.5 1.4 3.4 0 1.2 1.4 3 1.4 4.6 0", Color.White, 1.8f)
        } else {
            drawRoundRect(Kawaii.Star, Offset(11f, 6.5f), Size(2f, 4f), CornerRadius(1f))
            drawRoundRect(
                Kawaii.Star, Offset(3.5f, 10f), Size(17f, 11f), CornerRadius(4f),
                style = Stroke(2.2f),
            )
            strokeSvg("M4.5 14.4c1.6 1.4 3.3 1.4 4.6 0 1.2 1.4 2.9 1.4 3.4 0 .8 1.4 2.5 1.4 3.4 0 1.2 1.4 2.6 1.4 3.6 0", Kawaii.Star, 1.8f)
        }
    }

    @Composable
    fun Calendar(active: Boolean, stroke: Color, size: Dp = 22.dp) = Glyph(size) {
        val heart = "M12 17.6c-2.6-1.7-4-3.1-4-4.7 0-1.1.9-2 2-2 .8 0 1.5.4 2 1.1.5-.7 1.2-1.1 2-1.1 1.1 0 2 .9 2 2 0 1.6-1.4 3-4 4.7z"
        if (active) {
            drawRoundRect(Kawaii.Star, Offset(3f, 5f), Size(18f, 16f), CornerRadius(5f))
            strokeSvg("M8 3v4M16 3v4", stroke, 2.2f)
            fillSvg(heart, Color.White)
        } else {
            drawRoundRect(
                Kawaii.Star, Offset(3f, 5f), Size(18f, 16f), CornerRadius(5f),
                style = Stroke(2.2f),
            )
            strokeSvg("M8 3v4M16 3v4", Kawaii.Star, 2.2f)
            fillSvg(heart, Kawaii.Flame)
        }
    }

    @Composable
    fun Plus(color: Color, size: Dp = 22.dp) = Glyph(size) { strokeSvg("M12 5v14M5 12h14", color, 3.2f) }

    @Composable
    fun Gear(hole: Color, size: Dp = 22.dp) = Glyph(size) {
        drawCircle(
            Kawaii.Star, 7.4f, Offset(12f, 12f),
            style = Stroke(4.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.3f, 2.5f))),
        )
        drawCircle(Kawaii.Star, 6.2f, Offset(12f, 12f))
        drawCircle(hole, 2.6f, Offset(12f, 12f))
    }

    @Composable
    fun Chevron(left: Boolean, color: Color, size: Dp = 18.dp) =
        Glyph(size) { strokeSvg(if (left) "M15 5l-7 7 7 7" else "M9 5l7 7-7 7", color, 3f) }

    @Composable
    fun Back(color: Color, size: Dp = 18.dp) = Glyph(size) { strokeSvg("M19 12H6M11 6l-6 6 6 6", color, 3f) }

    @Composable
    fun Pencil(fill: Color, stroke: Color, size: Dp = 18.dp) = Glyph(size) {
        val d = "M4 20l1-5L15.5 4.5a2.1 2.1 0 013 3L8 18z"
        fillSvg(d, fill)
        strokeSvg(d, stroke, 2f)
    }

    @Composable
    fun Trash(color: Color, size: Dp = 20.dp) = Glyph(size) { strokeSvg("M4 7h16M9 7V4.5h6V7M6.5 7l1 13h9l1-13", color, 2.2f) }

    @Composable
    fun Sparkle(size: Dp = 20.dp) =
        Glyph(size) { fillSvg("M12 2c.6 5 2.4 7.4 8 8-5.6.6-7.4 3-8 8-.6-5-2.4-7.4-8-8 5.6-.6 7.4-3 8-8z", Kawaii.Sun) }

    @Composable
    fun Bell(on: Boolean, stroke: Color, size: Dp = 22.dp) = Glyph(size) {
        fillSvg(
            "M12 3.2c3.4 0 5.6 2.6 5.6 6v3.6l1.8 2.9c.4.7-.1 1.5-.9 1.5H5.5c-.8 0-1.3-.8-.9-1.5l1.8-2.9V9.2c0-3.4 2.2-6 5.6-6z",
            Kawaii.Star,
        )
        fillSvg("M9.6 18.6a2.5 2.5 0 0 0 4.8 0z", Kawaii.Flame)
        if (!on) strokeSvg("M4 3.5l16 17", stroke, 2.2f)
    }

    @Composable
    fun Clock(hands: Color, size: Dp = 22.dp) = Glyph(size) {
        drawCircle(Kawaii.Star, 8.6f, Offset(12f, 12.5f))
        drawPath(svg("M12 8v4.6l3 1.8"), hands, style = Stroke(2.2f, cap = StrokeCap.Round))
    }

    /** A down arrow into a tray on a blob. [fresh] adds a sparkle: a new version is waiting. */
    @Composable
    fun Update(arrow: Color, fill: Color = Kawaii.Star, fresh: Boolean = false, size: Dp = 22.dp) = Glyph(size) {
        drawCircle(fill, 9.2f, Offset(12f, 12.6f))
        strokeSvg("M12 7.8v6.4M9 11.3l3 3 3-3M8.7 17.4h6.6", arrow, 2.2f)
        if (fresh) fillSvg("M20.3 .6c.3 2.2 1.1 3.1 3.4 3.4-2.3.3-3.1 1.2-3.4 3.4-.3-2.2-1.1-3.1-3.4-3.4 2.3-.3 3.1-1.2 3.4-3.4z", Kawaii.Sun)
    }

    @Composable
    fun Contacts(size: Dp = 22.dp) = Glyph(size) {
        drawCircle(Kawaii.Star, 3.7f, Offset(11f, 8.6f))
        fillSvg("M4.2 19.5c.8-3.7 3.4-5.6 6.8-5.6s6 1.9 6.8 5.6z", Kawaii.Star)
        fillSvg("M19 9.4c-1.3-.8-2-1.5-2-2.3a1 1 0 0 1 2-.35 1 1 0 0 1 2 .35c0 .8-.7 1.5-2 2.3z", Kawaii.Flame)
    }
}
