package com.roohu.ludonight

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.roohu.ludonight.engine.Board
import com.roohu.ludonight.engine.PlayerColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val PAD_FRAC = 0.025f

private data class TokenDraw(val key: TokenKey, val base: Offset, val progress: Int)

private fun stackOffset(k: Int, n: Int): Offset = when {
    n <= 1 -> Offset.Zero
    n == 2 -> Offset(if (k == 0) -0.2f else 0.2f, 0f)
    n == 3 -> listOf(Offset(-0.2f, -0.15f), Offset(0.2f, -0.15f), Offset(0f, 0.2f))[k]
    else -> listOf(Offset(-0.2f, -0.2f), Offset(0.2f, -0.2f), Offset(-0.2f, 0.2f), Offset(0.2f, 0.2f))[k % 4]
}

@Composable
fun BoardView(
    ui: GameUi,
    theme: BoardTheme,
    stepMs: Int,
    onTokenTap: (PlayerColor, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokenStyle = LocalPrefs.current.tokenStyle.value
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p"
    )
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(if (shown) 1f else 0.9f, spring(dampingRatio = 0.6f, stiffness = 300f), label = "pop")

    BoxWithConstraints(
        modifier
            .graphicsLayer { scaleX = pop; scaleY = pop; alpha = ((pop - 0.9f) * 10f).coerceIn(0f, 1f) }
            .shadow(18.dp, RoundedCornerShape(16.dp))
    ) {
        val sizePx = constraints.maxWidth.toFloat()
        val pad = sizePx * PAD_FRAC
        val cell = (sizePx - 2 * pad) / 15f
        val density = LocalDensity.current

        BoardBackdrop(theme)

        val draws = ArrayList<TokenDraw>()
        for (seat in ui.seats) {
            val list = ui.shown[seat.color] ?: continue
            list.forEachIndexed { i, p ->
                draws += TokenDraw(TokenKey(seat.color, i), BoardLayout.center(seat.color, p, i), p)
            }
        }
        val groups = draws.filter { it.progress in 0 until Board.FINISH }
            .groupBy { (it.base.x * 100).roundToInt() to (it.base.y * 100).roundToInt() }
        for (t in draws) {
            var off = Offset.Zero
            var scale = 1f
            val g = groups[(t.base.x * 100).roundToInt() to (t.base.y * 100).roundToInt()]
            if (g != null && t.progress in 0 until Board.FINISH && g.size > 1) {
                off = stackOffset(g.indexOf(t), g.size)
                scale = 0.8f
            }
            val legal = ui.legal.contains(t.key.index) && ui.current == t.key.color && !ui.rolling && ui.winner == null
            val box = cell * 1.4f
            val target = Offset(pad + (t.base.x + off.x) * cell - box / 2f, pad + (t.base.y + off.y) * cell - box / 2f)
            key(t.key) {
                TokenView(
                    color = t.key.color, target = target, boxPx = box, scale = scale, legal = legal,
                    returning = ui.returning.contains(t.key), pulse = pulse, stepMs = stepMs,
                    density = density.density, style = tokenStyle, onClick = { onTokenTap(t.key.color, t.key.index) }
                )
            }
        }

        ui.burst?.let { b ->
            key(b.id) { BurstFx(Offset(pad + b.pos.x * cell, pad + b.pos.y * cell), cell, b.color) }
        }
    }
}

@Composable
private fun BoardBackdrop(theme: BoardTheme) {
    Canvas(Modifier.fillMaxSize()) { drawBoard(theme) }
}

@Composable
private fun TokenView(
    color: PlayerColor, target: Offset, boxPx: Float, scale: Float, legal: Boolean, returning: Boolean,
    pulse: Float, stepMs: Int, density: Float, style: Int, onClick: () -> Unit
) {
    val pos by animateOffsetAsState(
        target,
        if (returning) tween(520, easing = FastOutSlowInEasing) else tween(stepMs, easing = LinearEasing),
        label = "tok"
    )
    // Every cell step is a little hop (bigger arc when sent back to the yard).
    val hop = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(target) {
        if (first) first = false
        else {
            hop.snapTo(0f)
            hop.animateTo(1f, tween(if (returning) 520 else stepMs, easing = LinearEasing))
        }
    }
    val arc = if (returning) 0.9f else 0.34f
    val s = scale * (if (legal) 1f + 0.14f * pulse else 1f)
    Canvas(
        Modifier
            .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
            .size((boxPx / density).dp)
            .zIndex(if (legal) 3f else if (returning) 2f else 1f)
            .graphicsLayer {
                val h = sin(PI * hop.value).toFloat()
                translationY = -h * boxPx * arc
                scaleX = s * (1f + 0.1f * h); scaleY = s * (1f + 0.1f * h)
            }
            .then(
                if (legal) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
                else Modifier
            )
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * (if (style == 2) 0.34f else 0.30f)
        if (legal) {
            drawCircle(Color.White.copy(alpha = 0.35f + 0.45f * pulse), r * 1.4f, c, style = Stroke(r * 0.18f))
        }
        drawTokenArt(color.main(), c, r, style)
    }
}

@Composable
private fun BurstFx(center: Offset, cell: Float, color: PlayerColor) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    Canvas(Modifier.fillMaxSize()) {
        val v = p.value
        val a = (1f - v).coerceIn(0f, 1f)
        val rad = cell * (0.4f + 1.9f * v)
        drawCircle(color.light().copy(alpha = a), rad, center, style = Stroke(cell * 0.2f * (1f - v) + 1f))
        drawCircle(Color.White.copy(alpha = a * 0.35f), rad * 0.7f, center)
        for (i in 0 until 14) {
            val ang = i * (2 * PI / 14).toFloat()
            val d0 = rad * 0.5f
            val d1 = rad * 1.05f
            drawLine(
                (if (i % 2 == 0) Color.White else color.light()).copy(alpha = a),
                Offset(center.x + cos(ang) * d0, center.y + sin(ang) * d0),
                Offset(center.x + cos(ang) * d1, center.y + sin(ang) * d1),
                strokeWidth = cell * 0.1f
            )
        }
    }
}

// ---------------- board painting ----------------

private fun DrawScope.drawBoard(theme: BoardTheme) {
    val w = size.width
    val pad = w * PAD_FRAC
    val cs = (w - 2 * pad) / 15f
    // stone frame with bevel
    drawRoundRect(Brush.verticalGradient(listOf(theme.frameHi, theme.frameLo)), size = size, cornerRadius = CornerRadius(cs * 0.7f))
    drawRoundRect(Color(0x66FFFFFF), Offset(cs * 0.05f, cs * 0.05f), Size(w - cs * 0.1f, w - cs * 0.1f), CornerRadius(cs * 0.66f), style = Stroke(cs * 0.05f))
    // playing surface
    val surface = if (theme.lightYard) theme.cell else theme.frameLo
    drawRoundRect(surface, Offset(pad, pad), Size(w - 2 * pad, w - 2 * pad), CornerRadius(cs * 0.35f))
    drawRoundRect(Color(0x55000000), Offset(pad, pad), Size(w - 2 * pad, w - 2 * pad), CornerRadius(cs * 0.35f), style = Stroke(cs * 0.08f))
    translate(pad, pad) { drawGrid(cs, theme) }
}

private fun DrawScope.drawGrid(cs: Float, theme: BoardTheme) {
    // yards
    for (color in PlayerColor.values()) {
        val o = BoardLayout.yardOrigin.getValue(color)
        val tl = Offset(o.first * cs, o.second * cs)
        drawRoundRect(
            Brush.verticalGradient(listOf(lerp(color.main(), Color.White, 0.18f), color.main()), tl.y, tl.y + 6 * cs),
            tl, Size(6 * cs, 6 * cs), CornerRadius(cs * 0.3f)
        )
        val innerFill = if (theme.lightYard) lerp(color.main(), Color.White, 0.82f) else theme.yardInner
        val itl = Offset(tl.x + cs, tl.y + cs)
        drawRoundRect(Color(0x33000000), itl + Offset(0f, cs * 0.07f), Size(4 * cs, 4 * cs), CornerRadius(cs * 0.5f))
        drawRoundRect(innerFill, itl, Size(4 * cs, 4 * cs), CornerRadius(cs * 0.5f))
        drawRoundRect(
            color.main().copy(alpha = 0.55f), itl + Offset(cs * 0.12f, cs * 0.12f),
            Size(4 * cs - cs * 0.24f, 4 * cs - cs * 0.24f), CornerRadius(cs * 0.4f), style = Stroke(cs * 0.05f)
        )
        for (s in BoardLayout.yardSlots) {
            val c = Offset(tl.x + s.first * cs, tl.y + s.second * cs)
            drawCircle(Color(0x33000000), cs * 0.56f, c + Offset(0f, cs * 0.06f))
            drawCircle(if (theme.lightYard) lerp(color.main(), Color.White, 0.55f) else theme.socket, cs * 0.52f, c)
            drawCircle(Color(0x30000000), cs * 0.52f, c, style = Stroke(cs * 0.06f))
        }
    }

    // ring + home columns + start cells
    val inset = cs * 0.035f
    val corner = CornerRadius(cs * 0.1f)
    fun cellRect(c: Int, r: Int, fill: Color, border: Color) {
        val tl = Offset(c * cs + inset, r * cs + inset)
        val sz = Size(cs - 2 * inset, cs - 2 * inset)
        drawRoundRect(fill, tl, sz, corner)
        drawRoundRect(border, tl, sz, corner, style = Stroke(cs * 0.03f))
    }
    for ((c, r) in BoardLayout.ring) cellRect(c, r, theme.cell, theme.border)
    for (color in PlayerColor.values()) {
        for ((c, r) in BoardLayout.homeColumn.getValue(color)) cellRect(c, r, color.main(), color.deep().copy(alpha = 0.6f))
        val (sc, sr) = BoardLayout.ring[color.startOffset]
        cellRect(sc, sr, color.main(), color.deep().copy(alpha = 0.6f))
    }

    // entry arrows (where each colour turns into its home column)
    for (color in PlayerColor.values()) {
        val (c, r) = BoardLayout.ring[(color.startOffset + Board.LAST_TRACK_PROGRESS) % Board.TRACK_LENGTH]
        val (dx, dy) = when (color) {
            PlayerColor.RED -> 1f to 0f
            PlayerColor.GREEN -> 0f to 1f
            PlayerColor.YELLOW -> -1f to 0f
            PlayerColor.BLUE -> 0f to -1f
        }
        drawArrow(Offset((c + 0.5f) * cs, (r + 0.5f) * cs), dx, dy, cs, color.main())
    }

    // stars on safe cells, soft star on start cells
    for (i in Board.STAR_CELLS) drawStar(BoardLayout.ringCenter(i) * cs, cs * 0.36f, theme.star)
    for (color in PlayerColor.values()) drawStar(BoardLayout.ringCenter(color.startOffset) * cs, cs * 0.3f, Color.White.copy(alpha = 0.85f))

    // centre
    fun tri(a: Offset, b: Offset, c: Offset, color: Color) {
        val p = Path().apply { moveTo(a.x * cs, a.y * cs); lineTo(b.x * cs, b.y * cs); lineTo(c.x * cs, c.y * cs); close() }
        drawPath(p, color)
        drawPath(p, Color.Black.copy(alpha = 0.3f), style = Stroke(cs * 0.04f))
    }
    val m = Offset(7.5f, 7.5f)
    tri(Offset(6f, 6f), Offset(6f, 9f), m, PlayerColor.RED.main())
    tri(Offset(6f, 6f), Offset(9f, 6f), m, PlayerColor.GREEN.main())
    tri(Offset(9f, 6f), Offset(9f, 9f), m, PlayerColor.YELLOW.main())
    tri(Offset(6f, 9f), Offset(9f, 9f), m, PlayerColor.BLUE.main())
    drawCircle(Color(0x55000000), cs * 0.46f, m * cs + Offset(0f, cs * 0.05f))
    drawCircle(Color.White, cs * 0.42f, m * cs)
    drawCircle(theme.star, cs * 0.2f, m * cs)
}

private fun DrawScope.drawArrow(c: Offset, dx: Float, dy: Float, cs: Float, color: Color) {
    val tip = Offset(c.x + dx * cs * 0.34f, c.y + dy * cs * 0.34f)
    val tail = Offset(c.x - dx * cs * 0.32f, c.y - dy * cs * 0.32f)
    drawLine(color, tail, Offset(c.x + dx * cs * 0.1f, c.y + dy * cs * 0.1f), strokeWidth = cs * 0.12f)
    val px = -dy
    val py = dx
    val base = Offset(c.x + dx * cs * 0.04f, c.y + dy * cs * 0.04f)
    val p = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(base.x + px * cs * 0.2f, base.y + py * cs * 0.2f)
        lineTo(base.x - px * cs * 0.2f, base.y - py * cs * 0.2f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = -PI / 2 + i * PI / 5
        val x = c.x + (rad * cos(a)).toFloat()
        val y = c.y + (rad * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
    drawPath(p, Color(0x30000000), style = Stroke(r * 0.08f))
}
