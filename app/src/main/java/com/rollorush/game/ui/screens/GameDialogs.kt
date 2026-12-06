package com.rollorush.game.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.DailyMission
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.PlinkoResult
import com.rollorush.game.engine.GameOverInfo
import com.rollorush.game.engine.RealmShiftEvent
import com.rollorush.game.engine.ToastEvent
import com.rollorush.game.ui.components.PuffleAvatar
import com.rollorush.game.ui.theme.FredokaFontFamily
import com.rollorush.game.ui.theme.HollowColors
import com.rollorush.game.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ToastBanner(toast: ToastEvent?, modifier: Modifier = Modifier) {
    if (toast == null) return
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.75f) }
    val offsetY = remember { Animatable(24f) }

    LaunchedEffect(toast.seq) {
        alpha.snapTo(0f)
        scale.snapTo(0.75f)
        offsetY.snapTo(24f)
        alpha.animateTo(1f, tween(180))
        scale.animateTo(1.04f, tween(180))
        offsetY.animateTo(0f, tween(180))
        delay(420)
        alpha.animateTo(0f, tween(280))
    }

    val col = when (toast.tone) {
        "good" -> Color(0xFFFFF6C2)
        "bad" -> Color(0xFFFFD1E0)
        else -> Color.White
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = toast.message,
            color = col,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = FredokaFontFamily,
                shadow = Shadow(Color(0x73280A32), Offset(0f, 3f), 10f),
            ),
            modifier = Modifier
                .alpha(alpha.value)
                .scale(scale.value)
                .offset { IntOffset(0, offsetY.value.roundToInt()) },
        )
    }
}

@Composable
fun DamageFlashOverlay(flashSeq: Long) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(flashSeq) {
        if (flashSeq > 0L) {
            alpha.snapTo(0.95f)
            delay(110)
            alpha.animateTo(0f, tween(200))
        }
    }
    if (alpha.value > 0.01f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha.value)
                .background(
                    Brush.radialGradient(
                        0.36f to Color.Transparent,
                        1.0f to Color(0x99FF286E),
                    )
                )
        )
    }
}

@Composable
fun RealmShiftBanner(event: RealmShiftEvent?) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(event?.seq) {
        if (event != null) {
            visible = true
            delay(2700)
            visible = false
        }
    }
    if (!visible || event == null) return
    val cA = parseHexColor(event.colorA, Color(0xFFFFB3E0))
    val cB = parseHexColor(event.colorB, Color(0xFF8FF0FF))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    0f to Color(0x42FFFFFF),
                    0.62f to Color.Transparent,
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(cA, cB)))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "REALM ${event.realmNumber}",
                    color = HollowColors.Ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp,
                )
            }
            Text(
                text = event.name,
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = FredokaFontFamily,
                    shadow = Shadow(Color(0x59280A3C), Offset(0f, 3f), 14f),
                ),
            )
        }
    }
}

@Composable
fun PauseDialog(
    missions: List<DailyMission>,
    onResume: () -> Unit,
    onQuit: () -> Unit,
) {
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
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Paused", color = HollowColors.Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "CATCH YOUR BREATH",
                    color = HollowColors.Ink3,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                missions.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${if (m.done) "✓ " else ""}${m.label}",
                            color = HollowColors.Ink2,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${minOf(m.progress, m.target)}/${m.target}",
                            color = HollowColors.GoldLo,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    HorizontalDivider(color = HollowColors.Line)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(HollowColors.GradPink)
                        .testTag("resume_button")
                        .clickable(role = Role.Button) { onResume() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("RESUME", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(HollowColors.Paper3)
                        .testTag("quit_run_button")
                        .clickable(role = Role.Button) { onQuit() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("QUIT RUN", color = HollowColors.Ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                }
            }
        }
    }
}

@Composable
fun GameOverDialog(
    info: GameOverInfo,
    onRevive: () -> Unit,
    onAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val title = when {
        info.deathReason == "fall" -> "GAME OVER"
        info.newBest -> "New best!"
        else -> "Run ended"
    }
    val sub = when {
        info.deathReason == "fall" -> "You fell off the cliff!"
        info.newBest -> "the hollow remembers you"
        else -> "petals for the next run"
    }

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
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, color = HollowColors.Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(sub.uppercase(), color = HollowColors.Ink3, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatCell("DISTANCE", "${info.distance} m", Modifier.weight(1f))
                    StatCell("CRYSTALS", info.blossoms.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatCell("STARS", info.coins.toString(), Modifier.weight(1f))
                    StatCell("SCORE", info.score.toString(), Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${info.gates} Hollow Gate${if (info.gates == 1) "" else "s"} passed",
                    color = HollowColors.Ink3,
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (info.canRevive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(8.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.GradMint)
                            .testTag("revive_button")
                            .clickable(role = Role.Button) { onRevive() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "REVIVE · ${info.keys} KEY",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(HollowColors.GradPink)
                        .testTag("run_again_button")
                        .clickable(role = Role.Button) { onAgain() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("RUN AGAIN", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(HollowColors.Paper3)
                        .testTag("home_button")
                        .clickable(role = Role.Button) { onHome() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("HOME", color = HollowColors.Ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(HollowColors.Paper2, RoundedCornerShape(16.dp))
            .border(1.dp, HollowColors.Line, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = HollowColors.Ink3, fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
        Text(value, color = HollowColors.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PlinkoResultDialog(
    result: PlinkoResult,
    onDismiss: () -> Unit,
) {
    val sp = HollowUniverse.getSpecies(result.id)
    val r = HollowUniverse.RARITIES[sp.rarity] ?: HollowUniverse.RARITIES["special"] ?: HollowUniverse.RARITIES.values.first()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HollowColors.Scrim)
            .clickable(enabled = true, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = HollowColors.Paper,
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 310.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (result.isNew) "NEW SPECIAL PUFFLE!" else "PLINKO DROP",
                    color = HollowColors.PinkLo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                PuffleAvatar(species = sp, size = 96.dp, animate = true)
                Spacer(modifier = Modifier.height(10.dp))
                Text(sp.name, color = HollowColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${r.label} · ${if (result.isNew) "Added to Hollow" else "Already owned"}",
                    color = parseHexColor(r.edge, HollowColors.Ink2),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(sp.blurb, color = HollowColors.Ink2, fontSize = 12.5.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(HollowColors.GradPink)
                        .testTag("plinko_dismiss_button")
                        .clickable(role = Role.Button) { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("NICE!", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                }
            }
        }
    }
}
