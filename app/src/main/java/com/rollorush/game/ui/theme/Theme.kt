package com.rollorush.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rollorush.game.R

val FredokaFontFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.Light),
    Font(R.font.fredoka, FontWeight.Normal),
    Font(R.font.fredoka, FontWeight.Medium),
    Font(R.font.fredoka, FontWeight.SemiBold),
    Font(R.font.fredoka, FontWeight.Bold),
)

object HollowColors {
    val Ink = Color(0xFF2C1A3C)
    val Ink2 = Color(0xFF6B5A80)
    val Ink3 = Color(0xFF9B8CAE)
    val White = Color(0xFFFFFFFF)

    val Paper = Color(0xFFFFFFFF)
    val Paper2 = Color(0xFFFCF8FD)
    val Paper3 = Color(0xFFF5EEF8)
    val Line = Color(0xFFEEE5F3)
    val Line2 = Color(0xFFDCCDE6)
    val Glass = Color(0xF0FFFFFF)
    val Scrim = Color(0x851C0C28)
    val DarkChip = Color(0x66261238)

    val Pink = Color(0xFFEF5C9D)
    val PinkHi = Color(0xFFFF8CC4)
    val PinkLo = Color(0xFFD63C85)
    val PinkSoft = Color(0xFFFDE9F3)

    val Violet = Color(0xFF8A5CF5)
    val VioletHi = Color(0xFFB08BFF)
    val VioletLo = Color(0xFF6A3FD0)

    val Gold = Color(0xFFFFC247)
    val GoldLo = Color(0xFFE8922A)
    val GoldText = Color(0xFF5A3200)

    val Mint = Color(0xFF2FBF93)
    val MintLo = Color(0xFF1D8F6C)
    val MintSoft = Color(0xFFE3F8F1)

    val GradPink = Brush.verticalGradient(listOf(Color(0xFFFF8CC4), Color(0xFFEF5C9D), Color(0xFFE03D8A)))
    val GradPinkSoft = Brush.verticalGradient(listOf(Color(0xFFFF8CC4), Color(0xFFEF5C9D)))
    val GradGold = Brush.verticalGradient(listOf(Color(0xFFFFD463), Color(0xFFF5A524)))
    val GradViolet = Brush.verticalGradient(listOf(Color(0xFFA684FF), Color(0xFF7A4EF0)))
    val GradMint = Brush.verticalGradient(listOf(Color(0xFF5FD9AE), Color(0xFF27B384)))
    val GradProgress = Brush.horizontalGradient(listOf(Color(0xFFFF9CCB), Color(0xFF8A5CF5)))
    val GradSeason = Brush.verticalGradient(listOf(Color(0xFFC6ECFF), Color(0xFF6FC2F5)))
    val GradPlinko = Brush.verticalGradient(listOf(Color(0xFFFFE0EF), Color(0xFFFF9CCB)))
}

fun parseHexColor(hex: String, fallback: Color = Color.White): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

private val LightScheme = lightColorScheme(
    primary = HollowColors.Pink,
    onPrimary = HollowColors.White,
    primaryContainer = HollowColors.PinkSoft,
    onPrimaryContainer = HollowColors.Ink,
    secondary = HollowColors.Violet,
    onSecondary = HollowColors.White,
    tertiary = HollowColors.Mint,
    background = Color(0xFFFFD6EA),
    onBackground = HollowColors.Ink,
    surface = HollowColors.Paper,
    onSurface = HollowColors.Ink,
    surfaceVariant = HollowColors.Paper3,
    onSurfaceVariant = HollowColors.Ink2,
    outline = HollowColors.Line2,
)

val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 50.sp),
    headlineMedium = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FredokaFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp),
)

@Composable
fun PufflesRushTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        typography = AppTypography,
        content = content,
    )
}
