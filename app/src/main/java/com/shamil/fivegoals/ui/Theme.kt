package com.shamil.fivegoals.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shamil.fivegoals.data.Goal

@Immutable
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val outline: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val gold: Color,
    val danger: Color,
)

val DarkPalette = Palette(true, Color(0xFF0D0E13), Color(0xFF161821), Color(0xFF1F2230), Color(0xFF2A2E3F), Color(0xFFF4F1EA), Color(0xFFB4B2BF), Color(0xFF7D7B8A), Color(0xFFE9C46A), Color(0xFFFF6B6B))
val LightPalette = Palette(false, Color(0xFFF6F3EE), Color(0xFFFFFFFF), Color(0xFFEFEAE2), Color(0xFFE2DCD2), Color(0xFF17161C), Color(0xFF5B5866), Color(0xFF8E8A97), Color(0xFFB8860B), Color(0xFFD64545))

/** Фирменные цвета целей: основной, вторичный (для градиента) и мягкий фон. */
data class GoalColors(val main: Color, val deep: Color, val soft: Color) {
    val brush: Brush get() = Brush.linearGradient(listOf(main, deep))
}

fun goalColors(goal: Goal, dark: Boolean): GoalColors = when (goal) {
    Goal.SPEECH -> GoalColors(Color(0xFF8B7CF6), Color(0xFF5B4BDB), if (dark) Color(0xFF221F3A) else Color(0xFFEDEAFE))
    Goal.FITNESS -> GoalColors(Color(0xFF2DD4A0), Color(0xFF0E8F6E), if (dark) Color(0xFF14302A) else Color(0xFFE2F7EF))
    Goal.INCOME -> GoalColors(Color(0xFFF5B54A), Color(0xFFD9822B), if (dark) Color(0xFF33281A) else Color(0xFFFCF0DC))
    Goal.FAITH -> GoalColors(Color(0xFF3FB8D9), Color(0xFF1C6E8C), if (dark) Color(0xFF142A33) else Color(0xFFE0F2F8))
    Goal.ENGLISH -> GoalColors(Color(0xFFF2709C), Color(0xFFC23B6E), if (dark) Color(0xFF331A26) else Color(0xFFFDE6EE))
}

val LocalPalette = staticCompositionLocalOf { DarkPalette }

object P { val c: Palette @Composable get() = LocalPalette.current }

private val Sans = FontFamily.SansSerif

private fun typography(p: Palette) = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp, color = p.text),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp, color = p.text),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, color = p.text),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp, color = p.text),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp, color = p.text),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 17.sp, lineHeight = 25.sp, color = p.text),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 22.sp, color = p.textDim),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, letterSpacing = 0.3.sp, color = p.textDim),
)

@Composable
fun FiveGoalsTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) darkColorScheme(
        primary = Color(0xFF8B7CF6), onPrimary = Color.White, background = p.bg, onBackground = p.text,
        surface = p.surface, onSurface = p.text, surfaceVariant = p.surface2, onSurfaceVariant = p.textDim, outline = p.outline,
        secondaryContainer = p.surface2,
    ) else lightColorScheme(
        primary = Color(0xFF5B4BDB), onPrimary = Color.White, background = p.bg, onBackground = p.text,
        surface = p.surface, onSurface = p.text, surfaceVariant = p.surface2, onSurfaceVariant = p.textDim, outline = p.outline,
        secondaryContainer = p.surface2,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = typography(p), content = content)
    }
}
