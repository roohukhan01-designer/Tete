package com.roohu.ludonight

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.roohu.ludonight.engine.PlayerColor

object Palette {
    val bg0 = Color(0xFF080C1A)
    val bg1 = Color(0xFF16204A)
    val surface = Color(0xFF1C2650)
    val surfaceHi = Color(0xFF2A376E)
    val accent = Color(0xFFFFC145)
    val text = Color(0xFFEEF1FA)
    val muted = Color(0xFF8F99C2)
}

val screenBrush = Brush.verticalGradient(listOf(Palette.bg1, Palette.bg0))

fun PlayerColor.main(): Color = when (this) {
    PlayerColor.RED -> Color(0xFFE5393F)
    PlayerColor.GREEN -> Color(0xFF2EAD5A)
    PlayerColor.YELLOW -> Color(0xFFF5C518)
    PlayerColor.BLUE -> Color(0xFF2F7DE1)
}
fun PlayerColor.light(): Color = lerp(main(), Color.White, 0.45f)
fun PlayerColor.deep(): Color = lerp(main(), Color.Black, 0.4f)

val LocalFx = staticCompositionLocalOf<Fx> { error("Fx not provided") }
val LocalPrefs = staticCompositionLocalOf<Prefs> { error("Prefs not provided") }

@Composable
fun LudoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.accent, onPrimary = Color(0xFF2B1B00),
            background = Palette.bg0, surface = Palette.surface, onSurface = Palette.text,
            onBackground = Palette.text, surfaceVariant = Palette.surfaceHi, onSurfaceVariant = Palette.muted
        ),
        content = content
    )
}

data class BoardTheme(
    val name: String, val frameHi: Color, val frameLo: Color, val cell: Color, val border: Color,
    val lightYard: Boolean, val yardInner: Color, val socket: Color, val star: Color
)

val BoardThemes = listOf(
    BoardTheme("Classic", Color(0xFFE2D8CC), Color(0xFF8F8276), Color(0xFFFBF3DF), Color(0xFFCDBB94),
        true, Color(0xFFFFFFFF), Color(0xFF9E9488), Color(0xFFD9B35A)),
    BoardTheme("Midnight", Color(0xFF3B4780), Color(0xFF0E1530), Color(0xFFE9ECF5), Color(0xFF9AA3C2),
        false, Color(0xFF0B1126), Color(0xFF39426E), Color(0xFF8A93B5)),
    BoardTheme("Emerald", Color(0xFF2E8A66), Color(0xFF0B3D2E), Color(0xFFE5F2EA), Color(0xFF8DB8A2),
        false, Color(0xFF0A2A20), Color(0xFF2F6B55), Color(0xFF6E9C86))
)

/** Blue radial backdrop with a faint dice pattern (static, drawn once). */
fun Modifier.gameBackground(): Modifier = this.drawBehind {
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFF2B4FA8), Color(0xFF16286B), Color(0xFF080E2E)),
            center = Offset(size.width / 2f, size.height * 0.4f), radius = size.maxDimension * 0.85f
        )
    )
    val step = size.width / 4.5f
    var row = 0
    var y = -step / 2f
    while (y < size.height + step) {
        var x = if (row % 2 == 0) 0f else step / 2f
        while (x < size.width + step) {
            drawRoundRect(Color(0x0CFFFFFF), Offset(x - step * 0.22f, y - step * 0.22f), Size(step * 0.44f, step * 0.44f), CornerRadius(step * 0.08f))
            drawCircle(Color(0x10FFFFFF), step * 0.045f, Offset(x, y))
            x += step
        }
        y += step * 0.9f
        row++
    }
}
