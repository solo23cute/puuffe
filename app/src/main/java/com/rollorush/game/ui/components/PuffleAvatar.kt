package com.rollorush.game.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.PuffleSpecies
import com.rollorush.game.ui.theme.parseHexColor

private val ACCESSORY_GLYPH = mapOf(
    "leaf" to "🍃",
    "petal" to "🌸",
    "cloud" to "☁️",
    "ice" to "❄️",
    "crown" to "💎",
    "star" to "⭐",
    "halo" to "✨",
    "crescent" to "🌙",
    "antler" to "🦌",
    "prime" to "👑",
    "fin" to "🦈",
    "wing" to "🕊️",
    "collar" to "🐕",
    "horn" to "🦄",
    "skull" to "💀",
)

@Composable
fun PuffleAvatar(
    species: PuffleSpecies,
    size: Dp = 68.dp,
    animate: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val breathScale: Float
    val blinkScaleY: Float
    if (animate) {
        val transition = rememberInfiniteTransition(label = "puffle_idle")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
            label = "breath",
        )
        val blink by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 4400
                    1f at 0
                    1f at 4050
                    0.08f at 4220
                    1f at 4400
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "blink",
        )
        breathScale = breath
        blinkScaleY = blink
    } else {
        breathScale = 0f
        blinkScaleY = 1f
    }

    val colA = parseHexColor(species.bodyTop, Color(0xFFFFD9EA))
    val colB = parseHexColor(species.bodyBottom, Color(0xFFFF6FAE))
    val bellyCol = parseHexColor(species.belly, Color.White)
    val cheekCol = parseHexColor(species.cheek, Color(0xFFFF5F97))
    val crystalCol = parseHexColor(species.crystal, Color(0xFFFFD36E))
    val irisCol = parseHexColor(species.iris, Color(0xFF5C3F7A))
    val isRainbow = species.rainbow || species.shiny == "rainbow"

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            // Aura glow
            val auraBrush = if (isRainbow) {
                Brush.radialGradient(
                    colors = listOf(Color(0xD8FFD2F0), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.5f,
                )
            } else if (species.shiny == "creator") {
                Brush.radialGradient(
                    colors = listOf(Color(0xF0FFDCF0), Color(0x40FF6FB0), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.5f,
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(colA.copy(alpha = 0.62f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.5f,
                )
            }
            drawCircle(brush = auraBrush, radius = w * 0.5f, center = Offset(cx, cy))

            val bodyR = w * 0.42f
            val bx = 1f + breathScale * 0.03f
            val by = 1f - breathScale * 0.03f

            scale(scaleX = bx, scaleY = by, pivot = Offset(cx, cy)) {
                // Soft drop shadow under body
                drawCircle(
                    color = Color(0x2E461E5A),
                    radius = bodyR,
                    center = Offset(cx, cy + h * 0.03f),
                )

                // Body sphere
                val bodyBrush = when {
                    isRainbow -> Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFF9AD5), Color(0xFFFFD36E), Color(0xFFA8FFB0),
                            Color(0xFF8FE0FF), Color(0xFFC9A8FF), Color(0xFFFF9AD5),
                        ),
                        center = Offset(cx, cy),
                    )
                    species.shiny == "cosmic" -> Brush.radialGradient(
                        colors = listOf(Color(0xFF6A4FD6), Color(0xFF150C32)),
                        center = Offset(cx, h * 0.3f),
                        radius = bodyR * 1.15f,
                    )
                    else -> Brush.radialGradient(
                        colors = listOf(colA, colB),
                        center = Offset(w * 0.38f, h * 0.30f),
                        radius = bodyR * 1.3f,
                    )
                }
                drawCircle(brush = bodyBrush, radius = bodyR, center = Offset(cx, cy))

                // Glossy top highlight & bottom shade
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x55FFFFFF), Color.Transparent, Color(0x243C1446))
                    ),
                    radius = bodyR,
                    center = Offset(cx, cy),
                )

                // Belly
                drawOval(
                    color = bellyCol.copy(alpha = 0.92f),
                    topLeft = Offset(w * 0.27f, h * 0.53f),
                    size = Size(w * 0.46f, h * 0.34f),
                )

                // Blush cheeks
                drawOval(
                    color = cheekCol.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.09f, h * 0.58f),
                    size = Size(w * 0.17f, h * 0.10f),
                )
                drawOval(
                    color = cheekCol.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.74f, h * 0.58f),
                    size = Size(w * 0.17f, h * 0.10f),
                )

                // Eyes (left & right)
                val eyeW = w * 0.21f
                val eyeH = h * 0.23f
                val eyeTop = h * 0.42f
                val eyeCentersX = listOf(w * 0.21f + eyeW * 0.5f, w * 0.79f - eyeW * 0.5f)
                for (ex in eyeCentersX) {
                    val eyeCenter = Offset(ex, eyeTop + eyeH * 0.5f)
                    scale(scaleX = 1f, scaleY = blinkScaleY, pivot = eyeCenter) {
                        // Sclera
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(ex - eyeW * 0.5f, eyeTop),
                            size = Size(eyeW, eyeH),
                        )
                        // Iris
                        val irisL = ex - eyeW * 0.36f
                        val irisT = eyeTop + eyeH * 0.16f
                        val irisW = eyeW * 0.72f
                        val irisH = eyeH * 0.62f
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(irisCol, Color(0xFF26192F)),
                                center = Offset(irisL + irisW * 0.34f, irisT + irisH * 0.28f),
                                radius = irisW * 0.75f,
                            ),
                            topLeft = Offset(irisL, irisT),
                            size = Size(irisW, irisH),
                        )
                        // Specular glint
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(irisL + irisW * 0.14f, irisT + irisH * 0.12f),
                            size = Size(irisW * 0.36f, irisH * 0.36f),
                        )
                    }
                }
            }

            // Forehead crystal diamond
            val crW = w * 0.15f
            val crH = h * 0.19f
            val crCenter = Offset(cx, h * 0.12f)
            scale(scaleX = 1f, scaleY = 1f, pivot = crCenter) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, crystalCol, Color.White),
                        start = Offset(crCenter.x - crW, crCenter.y - crH),
                        end = Offset(crCenter.x + crW, crCenter.y + crH),
                    ),
                    topLeft = Offset(crCenter.x - crW * 0.5f, crCenter.y - crH * 0.5f),
                    size = Size(crW, crH),
                    cornerRadius = CornerRadius(crW * 0.3f, crW * 0.3f),
                )
            }
        }

        // Accessory glyph badge at bottom-right
        val glyph = ACCESSORY_GLYPH[species.accessory] ?: "✦"
        Text(
            text = glyph,
            fontSize = (size.value * 0.25f).sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-size.value * 0.02f).dp, y = (-size.value * 0.02f).dp)
                .rotate(0f),
        )
    }
}
