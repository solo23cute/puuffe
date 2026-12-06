package com.rollorush.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.SaveData
import com.rollorush.game.data.SaveRepository
import com.rollorush.game.ui.components.PuffleAvatar
import com.rollorush.game.ui.theme.HollowColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

private data class PlinkoPeg(val x: Float, val y: Float, var flash: Float = 0f)

enum class PlinkoBucketKind(val label: String, val sub: String, val color: Color) {
    SPECIAL("★ SPECIAL", "Special Char", Color(0xFFFFB84D)),
    PUFFLE("EGG", "Puffle", Color(0xFFFF78B4)),
    RARE("RARE EGG", "Rare+", Color(0xFF9D7BFF)),
    JACKPOT("★ MYTHIC", "Special Char", Color(0xFF56D8C8)),
}

@Composable
fun PlinkoGameDialog(
    save: SaveData,
    saveRepo: SaveRepository,
    onPlayPegSound: (Float) -> Unit,
    onBucketLanded: (bucket: PlinkoBucketKind, specialBoost: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val buckets = remember {
        listOf(
            PlinkoBucketKind.SPECIAL,
            PlinkoBucketKind.PUFFLE,
            PlinkoBucketKind.RARE,
            PlinkoBucketKind.JACKPOT,
            PlinkoBucketKind.RARE,
            PlinkoBucketKind.PUFFLE,
            PlinkoBucketKind.SPECIAL,
        )
    }

    val pegs = remember {
        mutableStateListOf<PlinkoPeg>().apply {
            val rows = 7
            for (r in 0 until rows) {
                val py = 0.20f + r * 0.088f
                val count = if (r % 2 == 0) 7 else 6
                val span = if (r % 2 == 0) 0.80f else 0.68f
                val startX = 0.5f - span * 0.5f
                for (c in 0 until count) {
                    val px = startX + (c.toFloat() / max(1, count - 1)) * span
                    add(PlinkoPeg(px, py))
                }
            }
        }
    }

    var aimX by remember { mutableFloatStateOf(0.5f) }
    var dropping by remember { mutableStateOf(false) }
    var specialMode by remember { mutableStateOf(false) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.08f) }
    var vx by remember { mutableFloatStateOf(0f) }
    var vy by remember { mutableFloatStateOf(0f) }
    var landedBucket by remember { mutableIntStateOf(-1) }
    val trail = remember { mutableStateListOf<Offset>() }

    val canStarDrop = save.coins >= 25
    val canCrystalDrop = save.blossoms >= 3

    fun startDrop(isSpecial: Boolean) {
        if (dropping) return
        if (isSpecial && !saveRepo.spend(3, "blossoms")) return
        if (!isSpecial && canStarDrop) {
            saveRepo.spend(25, "coins")
        }
        specialMode = isSpecial
        landedBucket = -1
        trail.clear()
        ballX = aimX.coerceIn(0.10f, 0.90f)
        ballY = 0.08f
        vx = (Random.nextFloat() - 0.5f) * 0.14f
        vy = 0.08f
        dropping = true
        onPlayPegSound(1.25f)
    }

    LaunchedEffect(dropping) {
        if (!dropping) return@LaunchedEffect
        var lastNs = 0L
        while (dropping) {
            withFrameNanos { ns ->
                if (lastNs == 0L) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = ((ns - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.032f)
                lastNs = ns

                vy += 1.55f * dt
                ballX += vx * dt
                ballY += vy * dt

                // Wall bounce
                if (ballX < 0.05f) {
                    ballX = 0.05f
                    vx = abs(vx) * 0.72f + 0.04f
                } else if (ballX > 0.95f) {
                    ballX = 0.95f
                    vx = -abs(vx) * 0.72f - 0.04f
                }

                // Peg collisions
                val minDist = 0.043f
                for (i in pegs.indices) {
                    val peg = pegs[i]
                    if (peg.flash > 0f) {
                        pegs[i] = peg.copy(flash = max(0f, peg.flash - dt * 3.5f))
                    }
                    val dx = ballX - peg.x
                    val dy = ballY - peg.y
                    val d2 = dx * dx + dy * dy
                    if (d2 < minDist * minDist && d2 > 1e-6f) {
                        val d = sqrt(d2)
                        val nx = dx / d
                        val ny = dy / d
                        ballX = peg.x + nx * (minDist + 0.002f)
                        ballY = peg.y + ny * (minDist + 0.002f)
                        val dot = vx * nx + vy * ny
                        if (dot < 0f) {
                            vx = (vx - 1.65f * dot * nx) * 0.78f
                            vy = (vy - 1.65f * dot * ny) * 0.72f
                            if (abs(nx) < 0.12f) {
                                vx += (if (Random.nextBoolean()) 1f else -1f) * 0.12f
                            }
                            pegs[i] = peg.copy(flash = 1f)
                            onPlayPegSound(0.95f + (peg.y * 0.6f))
                        }
                    }
                }

                // Bucket divider walls near bottom
                if (ballY > 0.81f) {
                    val slotW = 0.92f / buckets.size
                    val rel = ((ballX - 0.04f) / slotW)
                    val nearestDivider = kotlin.math.round(rel).toInt().coerceIn(1, buckets.size - 1)
                    val divX = 0.04f + nearestDivider * slotW
                    if (abs(ballX - divX) < 0.018f) {
                        ballX = if (ballX < divX) divX - 0.019f else divX + 0.019f
                        vx = -vx * 0.45f
                    }
                }

                trail.add(Offset(ballX, ballY))
                if (trail.size > 14) trail.removeAt(0)

                if (ballY >= 0.90f) {
                    val slotW = 0.92f / buckets.size
                    val idx = ((ballX - 0.04f) / slotW).toInt().coerceIn(0, buckets.lastIndex)
                    landedBucket = idx
                    dropping = false
                    onPlayPegSound(1.45f)
                    onBucketLanded(buckets[idx], specialMode)
                }
            }
        }
    }

    val specialPreview = remember { HollowUniverse.SPECIALS.take(5) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HollowColors.Scrim)
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = HollowColors.Paper,
            shadowElevation = 22.dp,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("PLINKO PRIZE BOARD", color = HollowColors.PinkLo, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("Unlock Characters & Specials!", color = HollowColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = CircleShape,
                        color = HollowColors.Paper3,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("close_plinko_button")
                            .clickable(role = Role.Button) { onDismiss() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Plinko", tint = HollowColors.Ink2)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Special Characters Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(HollowColors.PinkSoft)
                        .border(1.dp, HollowColors.Line2, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "★ SPECIAL\nCHARACTERS",
                        color = HollowColors.PinkLo,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 12.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        specialPreview.forEach { sp ->
                            PuffleAvatar(species = sp, size = 30.dp, animate = false)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Plinko Peg Board
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.02f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2B183E), Color(0xFF472560), Color(0xFF2B183E))
                            )
                        )
                        .border(2.dp, Color(0x66FFD6EC), RoundedCornerShape(20.dp))
                        .pointerInput(dropping) {
                            detectTapGestures { offset ->
                                if (!dropping) {
                                    aimX = (offset.x / size.width).coerceIn(0.10f, 0.90f)
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Top aim guide rail & preview orb
                        if (!dropping) {
                            drawLine(
                                color = Color(0x44FFFFFF),
                                start = Offset(w * 0.08f, h * 0.08f),
                                end = Offset(w * 0.92f, h * 0.08f),
                                strokeWidth = 4f,
                            )
                            drawLine(
                                color = Color(0x55FFD36E),
                                start = Offset(w * aimX, h * 0.08f),
                                end = Offset(w * aimX, h * 0.17f),
                                strokeWidth = 3f,
                            )
                            drawCircle(
                                color = if (specialMode) Color(0xFFFFD36E) else Color(0xFFFF8FC2),
                                radius = w * 0.028f,
                                center = Offset(w * aimX, h * 0.08f),
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = w * 0.011f,
                                center = Offset(w * aimX - w * 0.008f, h * 0.072f),
                            )
                        }

                        // Pegs with hit ripple
                        pegs.forEach { peg ->
                            val cx = peg.x * w
                            val cy = peg.y * h
                            if (peg.flash > 0.05f) {
                                drawCircle(
                                    color = Color(0xFFFFE27A).copy(alpha = peg.flash * 0.6f),
                                    radius = w * (0.025f + (1f - peg.flash) * 0.022f),
                                    center = Offset(cx, cy),
                                )
                            }
                            drawCircle(
                                color = if (peg.flash > 0.2f) Color(0xFFFFF3B0) else Color(0xFFE6C8FF),
                                radius = w * 0.016f,
                                center = Offset(cx, cy),
                            )
                        }

                        // Bottom prize buckets
                        val slotW = (w * 0.92f) / buckets.size
                        buckets.forEachIndexed { idx, b ->
                            val bx = w * 0.04f + idx * slotW
                            val isLit = landedBucket == idx
                            drawRoundRect(
                                color = b.color.copy(alpha = if (isLit) 0.92f else 0.42f),
                                topLeft = Offset(bx + 3f, h * 0.83f),
                                size = Size(slotW - 6f, h * 0.14f),
                                cornerRadius = CornerRadius(12f, 12f),
                            )
                        }

                        // Ball trail & active ball
                        if (dropping) {
                            trail.forEachIndexed { i, pt ->
                                val a = ((i + 1).toFloat() / trail.size) * 0.35f
                                drawCircle(
                                    color = Color(0xFFFFE27A).copy(alpha = a),
                                    radius = w * 0.018f,
                                    center = Offset(pt.x * w, pt.y * h),
                                )
                            }
                            drawCircle(
                                color = Color(0xFFFFD34A),
                                radius = w * 0.027f,
                                center = Offset(ballX * w, ballY * h),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.010f,
                                center = Offset(ballX * w - w * 0.008f, ballY * h - w * 0.008f),
                            )
                        }
                    }

                    // Bucket Labels Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp),
                    ) {
                        buckets.forEach { b ->
                            Text(
                                text = when (b) {
                                    PlinkoBucketKind.SPECIAL -> "★\nSPEC"
                                    PlinkoBucketKind.JACKPOT -> "★\nMYTH"
                                    PlinkoBucketKind.RARE -> "RARE\nEGG"
                                    PlinkoBucketKind.PUFFLE -> "PUFF\nEGG"
                                },
                                color = Color.White,
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (dropping) "Bouncing toward an egg..." else "Tap the board to aim, then drop to hatch a character!",
                    color = HollowColors.Ink3,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))

                val mutedBrush = Brush.verticalGradient(listOf(Color(0xFFD5CBE0), Color(0xFFBEB2CC)))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .shadow(6.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (dropping) mutedBrush else HollowColors.GradPink)
                            .testTag("plinko_drop_button")
                            .clickable(enabled = !dropping, role = Role.Button) { startDrop(isSpecial = false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (canStarDrop) "DROP · 25 ★" else "FREE DROP!",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .shadow(6.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (!dropping && canCrystalDrop) HollowColors.GradGold else mutedBrush)
                            .testTag("plinko_special_drop_button")
                            .clickable(enabled = !dropping && canCrystalDrop, role = Role.Button) { startDrop(isSpecial = true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "★ SPECIAL · 3 ❁",
                            color = if (!dropping && canCrystalDrop) HollowColors.GoldText else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
