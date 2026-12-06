package com.rollorush.game.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.engine.GamePhase
import com.rollorush.game.engine.HudUiState
import com.rollorush.game.engine.PowerTimerUi
import com.rollorush.game.ui.components.BlossomIcon
import com.rollorush.game.ui.components.StarCoinIcon
import com.rollorush.game.ui.components.WalletChip
import com.rollorush.game.ui.theme.FredokaFontFamily
import com.rollorush.game.ui.theme.HollowColors
import com.rollorush.game.ui.theme.parseHexColor

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

@Composable
fun HudOverlay(
    hud: HudUiState,
    controlMode: String,
    onPause: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onBoard: () -> Unit,
    onSlide: () -> Unit,
    onJump: () -> Unit,
    onJumpPress: () -> Unit,
    onJumpRelease: () -> Unit,
) {
    val showBottomControls = hud.phase == GamePhase.PLAYING

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        // Top HUD row: Hearts | Score + Multiplier + Distance | Mini Wallet + Pause
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Hearts
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until 3) {
                    val active = i < hud.hearts
                    val scale by animateFloatAsState(if (active) 1f else 0.86f, label = "heart_$i")
                    HeartIcon(
                        active = active,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(scale),
                    )
                }
            }

            // Center Score & Distance
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = hud.score.toString(),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 36.sp,
                    style = TextStyle(
                        fontFamily = FredokaFontFamily,
                        shadow = Shadow(Color(0x4D280A32), Offset(0f, 3f), 8f),
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .background(HollowColors.GradGold, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "x${hud.mult}",
                            color = HollowColors.GoldText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text("•", color = Color(0x99FFFFFF), fontSize = 12.sp)
                    Text(
                        text = "${hud.dist} m",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(
                            fontFamily = FredokaFontFamily,
                            shadow = Shadow(Color(0x4D280A32), Offset(0f, 1f), 4f),
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "LVL ${hud.levelIndex + 1} · ${hud.levelName.uppercase()} · ${hud.patternName.uppercase()}",
                    color = Color(0xEBFFFFFF),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier
                        .background(HollowColors.DarkChip, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }

            // Mini Wallet + Pause Button
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    WalletChip(value = hud.runCoins.toString(), mini = true) { StarCoinIcon(16.dp) }
                    WalletChip(value = hud.runBlossoms.toString(), mini = true) { BlossomIcon(16.dp) }
                }

                Surface(
                    shape = CircleShape,
                    color = HollowColors.DarkChip,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pause_button")
                        .clickable(role = Role.Button) { onPause() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Pause run",
                            tint = Color.White,
                        )
                    }
                }
            }
        }

        // Active power-up timers on left
        if (hud.powers.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 74.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                hud.powers.forEach { p -> PowerTimerPill(p) }
            }
        }

        // Corner Turn Hint
        if (hud.turnHintDir != 0) {
            TurnHintBanner(
                dir = hud.turnHintDir,
                near = hud.turnHintNear,
                armed = hud.turnHintArmed,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 124.dp),
            )
        }

        // Bottom Controls
        if (showBottomControls) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Left/Right arrow buttons when Arrows control mode is selected
                if (controlMode == "arrows") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xEBFFFFFF),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("steer_left_button")
                                .clickable(role = Role.Button) { onLeft() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Steer left",
                                    tint = HollowColors.Ink,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xEBFFFFFF),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("steer_right_button")
                                .clickable(role = Role.Button) { onRight() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Steer right",
                                    tint = HollowColors.Ink,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                // Right action cluster: BOARD, SLIDE, JUMP
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val boardAlpha = if (hud.boardStatus == "used") 0.45f else 1f
                    Row(
                        modifier = Modifier
                            .alpha(boardAlpha)
                            .height(48.dp)
                            .shadow(6.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.GradPinkSoft)
                            .testTag("board_button")
                            .clickable(enabled = hud.boardStatus == "ready", role = Role.Button) { onBoard() }
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.White, CircleShape)
                        )
                        Text(
                            text = if (hud.boardStatus == "active") "RIDING" else "BOARD",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .shadow(6.dp, RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .background(HollowColors.GradViolet)
                                .testTag("slide_button")
                                .clickable(role = Role.Button) { onSlide() }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "SLIDE",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .shadow(10.dp, CircleShape, ambientColor = Color(0x6BE8922A), spotColor = Color(0x6BE8922A))
                                .clip(CircleShape)
                                .background(HollowColors.GradGold)
                                .testTag("jump_button")
                                .semantics {
                                    role = Role.Button
                                    onClick {
                                        onJump()
                                        true
                                    }
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        onJumpPress()
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) {
                                                onJumpRelease()
                                                break
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "JUMP",
                                color = HollowColors.GoldText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeartIcon(active: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.88f)
            cubicTo(w * 0.14f, h * 0.65f, w * 0.04f, h * 0.42f, w * 0.14f, h * 0.26f)
            cubicTo(w * 0.23f, h * 0.12f, w * 0.42f, h * 0.15f, w * 0.5f, h * 0.30f)
            cubicTo(w * 0.58f, h * 0.15f, w * 0.77f, h * 0.12f, w * 0.86f, h * 0.26f)
            cubicTo(w * 0.96f, h * 0.42f, w * 0.86f, h * 0.65f, w * 0.5f, h * 0.88f)
            close()
        }
        drawPath(
            path = path,
            color = if (active) Color(0xFFFF6FA8) else Color(0x2EFFFFFF),
        )
        drawPath(
            path = path,
            color = if (active) Color.White else Color(0x8CFFFFFF),
            style = Stroke(width = 2.6f),
        )
    }
}

@Composable
private fun PowerTimerPill(p: PowerTimerUi) {
    val c = parseHexColor(p.colorHex, Color.White)
    Row(
        modifier = Modifier
            .background(HollowColors.DarkChip, RoundedCornerShape(999.dp))
            .border(1.dp, Color(0x29FFFFFF), RoundedCornerShape(999.dp))
            .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(c, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(p.icon, color = HollowColors.Ink, fontSize = 10.sp)
        }
        Text(
            text = p.label.uppercase(),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x42FFFFFF)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(p.fraction)
                    .background(c),
            )
        }
    }
}

@Composable
private fun TurnHintBanner(
    dir: Int,
    near: Boolean,
    armed: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "turn_pulse")
    val animScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (near) 1.08f else 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "turn_scale",
    )
    val bg = if (armed) Color(0xC7EF5C9D) else Color(0x6B1C0C28)
    Row(
        modifier = modifier
            .scale(animScale)
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "‹",
            color = Color(0xFFFFE9A8).copy(alpha = if (dir < 0) 1f else 0.16f),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = if (dir < 0) "TURN LEFT" else "TURN RIGHT",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
        )
        Text(
            text = "›",
            color = Color(0xFFFFE9A8).copy(alpha = if (dir > 0) 1f else 0.16f),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
