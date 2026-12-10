package com.bdaycal.app.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bdaycal.app.ui.theme.Kawaii
import com.bdaycal.app.ui.theme.LocalPaper
import com.bdaycal.app.ui.theme.Type
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// ---- Hand-cut shapes. Every box is cut by hand: corners jitter, radii differ, edges bow a little,
// and no two boxes share an outline. Ported from the design canvas's wonky() and wonkyPill().

/** A repeatable pseudo-random number in 0..1 for ([seed], [k]). */
private fun rnd(seed: Float, k: Int): Float {
    val x = sin(seed * 12.9898 + k * 78.233) * 43758.5453
    return (x - floor(x)).toFloat()
}

/** A closed Catmull-Rom curve through [pts], as cubic Béziers, scaled by [scale]. */
internal fun smoothPath(pts: List<Offset>, scale: Float): Path {
    val n = pts.size
    return Path().apply {
        moveTo(pts[0].x * scale, pts[0].y * scale)
        for (i in 0 until n) {
            val p0 = pts[(i - 1 + n) % n]
            val p1 = pts[i]
            val p2 = pts[(i + 1) % n]
            val p3 = pts[(i + 2) % n]
            cubicTo(
                (p1.x + (p2.x - p0.x) / 6) * scale, (p1.y + (p2.y - p0.y) / 6) * scale,
                (p2.x - (p3.x - p1.x) / 6) * scale, (p2.y - (p3.y - p1.y) / 6) * scale,
                p2.x * scale, p2.y * scale,
            )
        }
        close()
    }
}

/** A hand-cut rectangle [w] by [h] (in dp), drawn at [scale] px per dp. */
fun wonkyPath(w: Float, h: Float, seed: Float, scale: Float): Path {
    fun r(k: Int) = rnd(seed, k)
    val rmax = min(w, h) / 2 - 2
    val corners = listOf(Offset(1f, 1f), Offset(w - 1, 1f), Offset(w - 1, h - 1), Offset(1f, h - 1))
        .mapIndexed { i, p -> Offset(p.x + (r(i * 2) - 0.5f) * 4.4f, p.y + (r(i * 2 + 1) - 0.5f) * 4.4f) }
    val rad = List(4) { i -> min(rmax, 5 + r(i + 9) * 11) }
    val pts = ArrayList<Offset>()
    for (i in 0 until 4) {
        val p = corners[(i + 3) % 4]
        val a = corners[i]
        val b = corners[(i + 1) % 4]
        val ra = rad[i]
        val rb = rad[(i + 1) % 4]
        val len = hypot(b.x - a.x, b.y - a.y)
        val dx = (b.x - a.x) / len
        val dy = (b.y - a.y) / len
        val lp = hypot(a.x - p.x, a.y - p.y)
        val s = Offset(a.x + (p.x - a.x) / lp * ra, a.y + (p.y - a.y) / lp * ra)
        val e = Offset(a.x + dx * ra, a.y + dy * ra)
        for (t in floatArrayOf(0.2f, 0.5f, 0.8f)) {
            val u = 1 - t
            pts += Offset(
                u * u * s.x + 2 * u * t * a.x + t * t * e.x,
                u * u * s.y + 2 * u * t * a.y + t * t * e.y,
            )
        }
        val bulge = (r(i + 20) - 0.35f) * 4
        val wav = (r(i + 30) - 0.5f) * 1.6f
        val ph = r(i + 40) * 6.28f
        val n = max(2, ((len - ra - rb) / 16).roundToInt())
        for (k in 0..n) {
            val t = k.toFloat() / n
            val along = ra + (len - ra - rb) * t
            val o = bulge * sin(PI.toFloat() * t) + wav * sin(3 * PI.toFloat() * t + ph)
            pts += Offset(a.x + dx * along + dy * o, a.y + dy * along - dx * o)
        }
    }
    return smoothPath(pts, scale)
}

/** A hand-cut pill or circle [w] by [h] (in dp): a stadium with a gentle wobble along its edge. */
fun wonkyPillPath(w: Float, h: Float, seed: Float, scale: Float): Path {
    fun r(k: Int) = rnd(seed, k)
    val rr = h / 2 - 1.5f
    val cxL = h / 2
    val cxR = w - h / 2
    val cy = h / 2
    val amp = min(2.2f, h * 0.05f)
    val p1 = r(1) * 6.28f
    val p2 = r(2) * 6.28f
    val f1 = 2 + floor(r(3) * 2)
    val f2 = 4 + floor(r(4) * 3)
    val straight = cxR - cxL
    val total = 2 * PI.toFloat() * rr + 2 * straight
    val seg = if (straight < 1) 0 else max(1, (straight / 14).roundToInt())
    val arcN = 12
    val pts = ArrayList<Offset>()
    var s = 0f
    fun noise(at: Float) = amp * (0.65f * sin(f1 * 2 * PI.toFloat() * at / total + p1) +
        0.35f * sin(f2 * 2 * PI.toFloat() * at / total + p2))
    fun push(x: Float, y: Float, nx: Float, ny: Float, ds: Float) {
        val o = noise(s)
        pts += Offset(x + nx * o, y + ny * o)
        s += ds
    }
    for (k in 0 until seg) push(cxL + straight * k / seg, cy - rr, 0f, -1f, straight / seg)
    for (k in 0 until arcN) {
        val a = -PI.toFloat() / 2 + PI.toFloat() * k / arcN
        push(cxR + rr * kotlin.math.cos(a), cy + rr * sin(a), kotlin.math.cos(a), sin(a), PI.toFloat() * rr / arcN)
    }
    for (k in 0 until seg) push(cxR - straight * k / seg, cy + rr, 0f, 1f, straight / seg)
    for (k in 0 until arcN) {
        val a = PI.toFloat() / 2 + PI.toFloat() * k / arcN
        push(cxL + rr * kotlin.math.cos(a), cy + rr * sin(a), kotlin.math.cos(a), sin(a), PI.toFloat() * rr / arcN)
    }
    return smoothPath(pts, scale)
}

/** A hand-cut box. The same [seed] always cuts the same outline; pick a different one per box. */
@Immutable
data class WonkyShape(val seed: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val d = density.density
        return Outline.Generic(wonkyPath(size.width / d, size.height / d, seed, d))
    }
}

/** A hand-cut pill, or a circle when square. */
@Immutable
data class WonkyPillShape(val seed: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val d = density.density
        return Outline.Generic(wonkyPillPath(size.width / d, size.height / d, seed, d))
    }
}

/** A stable seed for a shape that belongs to a database row, so each person keeps their outline. */
fun seedOf(id: Long, salt: Int = 0): Float = ((id * 37 + salt * 11) % 997).toFloat() * 0.713f + 1.3f

// ---- SVG paths, for the drawn icons and doodles. Parsed once.

private val svgCache = HashMap<String, Path>()

fun svg(d: String): Path = svgCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

fun DrawScope.fillSvg(d: String, color: Color, alpha: Float = 1f) = drawPath(svg(d), color, alpha)

fun DrawScope.strokeSvg(d: String, color: Color, width: Float) =
    drawPath(svg(d), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** A small drawing on a [viewport]-unit square, like an SVG icon. */
@Composable
fun Glyph(size: Dp, modifier: Modifier = Modifier, viewport: Float = 24f, draw: DrawScope.() -> Unit) {
    Canvas(modifier.size(size)) {
        scale(this.size.width / viewport, pivot = Offset.Zero) { draw() }
    }
}

// ---- Pressing: things squish a little instead of rippling, which suits hand-cut paper.

private fun Modifier.squish(source: MutableInteractionSource): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.45f, stiffness = 700f), label = "squish")
    graphicsLayer { scaleX = scale; scaleY = scale }
}

fun Modifier.squishClick(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    squish(source).clickable(source, indication = null, enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
}

fun Modifier.squishSelect(selected: Boolean, role: Role = Role.RadioButton, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    squish(source).selectable(selected, source, indication = null, role = role, onClick = onClick)
}

fun Modifier.squishToggle(value: Boolean, enabled: Boolean = true, onToggle: (Boolean) -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    squish(source).toggleable(value, source, indication = null, enabled = enabled, role = Role.Checkbox, onValueChange = onToggle)
}

// ---- The page: pink, with one sheet of grid paper on it, shadowed down and to the left.

/** A soft shadow cast by [shape], drawn behind the content. */
fun Modifier.softShadow(shape: Shape, color: Color, dx: Dp, dy: Dp, blur: Dp): Modifier = drawBehind {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }
    drawIntoCanvas { canvas ->
        val paint = Paint().apply { this.color = color }
        paint.asFrameworkPaint().maskFilter = BlurMaskFilter(blur.toPx() * 0.8f, BlurMaskFilter.Blur.NORMAL)
        canvas.save()
        canvas.translate(dx.toPx(), dy.toPx())
        canvas.drawPath(path, paint)
        canvas.restore()
    }
}

/** Cream paper ruled in pale 40dp squares. */
fun Modifier.gridPaper(sheet: Color, grid: Color): Modifier = drawBehind {
    drawRect(sheet)
    val step = 40.dp.toPx()
    val line = 1.2.dp.toPx()
    var x = -1.dp.toPx()
    while (x < size.width) {
        drawRect(grid, Offset(x, 0f), Size(line, size.height))
        x += step
    }
    var y = -1.dp.toPx()
    while (y < size.height) {
        drawRect(grid, Offset(0f, y), Size(size.width, line))
        y += step
    }
}

private val SheetShape = RoundedCornerShape(6.dp)

/**
 * The pink page with one grid-paper sheet on it. [reserveBottom] leaves room under the sheet
 * for the tab bar. With [aboveKeyboard] the sheet shrinks to stay above the keyboard.
 */
@Composable
fun NotebookPage(
    doodles: List<Doodle>,
    modifier: Modifier = Modifier,
    reserveBottom: Dp = 0.dp,
    aboveKeyboard: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val paper = LocalPaper.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInsets = if (aboveKeyboard) WindowInsets.navigationBars.union(WindowInsets.ime) else WindowInsets.navigationBars
    val bottom = bottomInsets.asPaddingValues().calculateBottomPadding()
    // A Surface, so text and icons default to the paper's ink in both modes.
    Surface(color = paper.page, contentColor = paper.ink, modifier = modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .padding(start = 18.dp, end = 18.dp, top = top + 18.dp, bottom = bottom + 18.dp + reserveBottom)
                    .fillMaxSize()
                    .softShadow(SheetShape, paper.pageShadow, (-10).dp, 12.dp, 14.dp)
                    .clip(SheetShape)
                    .gridPaper(paper.sheet, paper.grid),
            ) {
                DoodleLayer(doodles)
                content()
            }
            overlay()
        }
    }
}

// ---- Doodles: a few flat lilac stars and pink hearts on the paper.

const val STAR = "M12 2.8l2.6 5.6 6.1.7-4.5 4.2 1.2 6-5.4-3.1-5.4 3.1 1.2-6L3.3 9.1l6.1-.7z"
const val HEART = "M12 21s-7-4.6-9.3-9A5 5 0 0 1 12 6a5 5 0 0 1 9.3 6c-2.3 4.4-9.3 9-9.3 9z"

/** A star or heart [size] dp across, [x] from the left (or the right, when [fromRight]) and [y] from the top. */
@Immutable
data class Doodle(val star: Boolean, val x: Dp, val y: Dp, val size: Dp, val rotation: Float = 0f, val fromRight: Boolean = false)

@Composable
fun DoodleLayer(doodles: List<Doodle>) {
    Box(Modifier.fillMaxSize()) {
        doodles.forEach { d ->
            Glyph(
                d.size,
                Modifier
                    .align(if (d.fromRight) Alignment.TopEnd else Alignment.TopStart)
                    .offset(x = if (d.fromRight) -d.x else d.x, y = d.y)
                    .rotate(d.rotation),
            ) {
                if (d.star) {
                    fillSvg(STAR, Kawaii.Star)
                    strokeSvg(STAR, Kawaii.Star, 1.5f)
                } else {
                    fillSvg(HEART, Kawaii.Heart)
                }
            }
        }
    }
}

// ---- The pink cloud every screen's title sits in.

private const val CLOUD = "M38 80 C16 80 8 62 20 52 C12 36 30 22 46 30 C52 12 80 8 92 24 C104 8 136 10 142 30 " +
    "C160 22 184 34 178 52 C194 60 186 82 166 80 Z"
private const val WIND = "M166 14 q6 -6 12 0 M172 22 q6 -6 12 0"

/**
 * [text] in lilac on a pink cloud. The cloud stretches for longer titles and the text shrinks
 * if it still doesn't fit, down to [minSize].
 */
@Composable
fun CloudTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.cloud,
    minWidth: Dp = 200.dp,
    height: Dp = 86.dp,
    minSize: Float = 17f,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val maxCloud = maxWidth
        // The cloud's flat middle is about 70% of its width.
        var fontSize = style.fontSize.value
        fun textWidth(size: Float): Dp = with(density) {
            measurer.measure(text, style.copy(fontSize = size.sp), maxLines = 1).size.width.toDp()
        }
        var tw = textWidth(fontSize)
        val roomy = (maxCloud * 0.72f)
        while (tw > roomy && fontSize > minSize) {
            fontSize -= 1f
            tw = textWidth(fontSize)
        }
        // On a narrow phone (360dp, or a bigger "Display size") the room can be under minWidth:
        // the cloud then fills what there is. coerceIn throws when its minimum is over its maximum.
        val cloudW = (tw / 0.66f).coerceIn(minOf(minWidth, maxCloud), maxCloud)
        Box(Modifier.width(cloudW).height(height).semantics(mergeDescendants = true) { heading() }) {
            Canvas(Modifier.fillMaxSize()) {
                scale(size.width / 200f, size.height / 90f, pivot = Offset.Zero) {
                    fillSvg(CLOUD, Kawaii.Cloud)
                }
                // The wind lines keep their proportions in the corner.
                scale(size.height / 90f, pivot = Offset(size.width, 0f)) {
                    translate(left = size.width - 200f) {
                        strokeSvg(WIND, Kawaii.Wind, 2.4f)
                    }
                }
            }
            Text(
                text,
                style = style.copy(fontSize = fontSize.sp),
                color = Kawaii.CloudInk,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = 18.dp, end = 24.dp, top = 6.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

// ---- Labels, boxes and buttons.

/** The lilac line over a box: a date, or a field's name. */
@Composable
fun BoxLabel(text: String, modifier: Modifier = Modifier, color: Color = LocalPaper.current.label) {
    Text(text, style = Type.label, color = color, textAlign = TextAlign.Center, modifier = modifier)
}

/** A hand-cut lavender box holding a row of content. */
@Composable
fun Bar(
    seed: Float,
    modifier: Modifier = Modifier,
    color: Color = LocalPaper.current.bar,
    minHeight: Dp = 46.dp,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = remember(seed) { WonkyShape(seed) }
    Row(
        modifier
            .then(if (onClick != null) Modifier.squishClick(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .background(color, shape),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A hand-cut pill button. Pink for the main action on a screen, lavender otherwise. */
@Composable
fun PillButton(
    text: String,
    seed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Kawaii.Cloud,
    textColor: Color = Kawaii.CardInk,
    height: Dp = 50.dp,
    enabled: Boolean = true,
    style: TextStyle = Type.bigButton,
    icon: (@Composable () -> Unit)? = null,
) {
    val shape = remember(seed) { WonkyPillShape(seed) }
    Row(
        modifier
            .squishClick(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .height(height)
            .background(color, shape)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(9.dp))
        }
        Text(text, style = style, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A round hand-cut button holding one icon, like back or delete. */
@Composable
fun RoundButton(
    contentDescription: String,
    seed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = LocalPaper.current.bar,
    icon: @Composable () -> Unit,
) {
    val shape = remember(seed) { WonkyPillShape(seed) }
    Box(
        modifier
            .squishClick(onClickLabel = null, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .size(size)
            .background(color, shape),
        contentAlignment = Alignment.Center,
    ) { icon() }
}

/** A small hand-cut chip that can be on or off, like a reminder option or a kind of date. */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    seed: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    toggle: Boolean = false,
    enabled: Boolean = true,
) {
    val paper = LocalPaper.current
    val shape = remember(seed) { WonkyShape(seed) }
    Box(
        modifier
            .then(
                if (toggle) Modifier.squishToggle(selected, enabled) { onClick() }
                else Modifier.squishSelect(selected, onClick = onClick),
            )
            .alpha(if (enabled) 1f else 0.5f)
            .height(36.dp)
            .background(if (selected) Kawaii.Cloud else paper.bar, shape)
            .then(if (selected) Modifier.border(2.dp, paper.label, shape) else Modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = Type.label.copy(fontSize = 14.sp),
            color = if (selected) Kawaii.CardInk else paper.barInk,
            maxLines = 1,
        )
    }
}

/** Snackbars on a hand-cut slip of deep lilac paper. */
@Composable
fun PaperSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        val shape = remember { WonkyShape(91f) }
        Row(
            Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .background(Color(0xFF4E3F86), shape)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                data.visuals.message,
                style = Type.body,
                color = Color.White,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            )
            data.visuals.actionLabel?.let { action ->
                TextButton(
                    onClick = data::performAction,
                    colors = ButtonDefaults.textButtonColors(contentColor = Kawaii.Cloud),
                ) { Text(action, style = Type.button) }
            }
        }
    }
}
