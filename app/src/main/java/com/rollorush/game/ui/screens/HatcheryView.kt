package com.rollorush.game.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.PuffleSpecies
import com.rollorush.game.data.SaveData
import com.rollorush.game.data.SaveRepository
import com.rollorush.game.ui.components.PuffleAvatar
import com.rollorush.game.ui.theme.HollowColors
import com.rollorush.game.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

data class HatchTarget(
    val speciesId: String,
    val source: String, // "NEW CHARACTER", "PLINKO PRIZE", "SPECIAL PRIZE", "WILD EGG", "INCUBATOR"
)

@Composable
fun EggDesignCanvas(
    species: PuffleSpecies,
    cracks: Int,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
) {
    val topCol = parseHexColor(species.bodyTop, HollowColors.PinkSoft)
    val botCol = parseHexColor(species.bodyBottom, HollowColors.Pink)
    val accentCol = parseHexColor(species.crystal, HollowColors.Gold)
    val earCol = parseHexColor(species.aura, HollowColors.Violet)
    val bellyCol = parseHexColor(species.belly, Color.White)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.52f

        // Warm nest base
        drawOval(
            color = Color(0xFFD9B38C),
            topLeft = Offset(w * 0.14f, h * 0.77f),
            size = Size(w * 0.72f, h * 0.19f),
        )
        drawOval(
            color = Color(0xFFF3D5B5),
            topLeft = Offset(w * 0.18f, h * 0.75f),
            size = Size(w * 0.64f, h * 0.14f),
        )

        // Soft aura behind egg matching species aura
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accentCol.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.52f,
            ),
            radius = w * 0.52f,
            center = Offset(cx, cy),
        )

        // Egg silhouette path (tapered crown, rounded base)
        val eggPath = Path().apply {
            moveTo(cx, h * 0.12f)
            cubicTo(w * 0.78f, h * 0.14f, w * 0.84f, h * 0.62f, w * 0.76f, h * 0.78f)
            cubicTo(w * 0.68f, h * 0.88f, w * 0.32f, h * 0.88f, w * 0.24f, h * 0.78f)
            cubicTo(w * 0.16f, h * 0.62f, w * 0.22f, h * 0.14f, cx, h * 0.12f)
            close()
        }

        val shellBrush = if (species.rainbow) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFFFF8FC2),
                    Color(0xFFFFE27A),
                    Color(0xFF8FF0A8),
                    Color(0xFF8FE0FF),
                    Color(0xFFC6A8FF),
                )
            )
        } else {
            Brush.verticalGradient(listOf(topCol, botCol))
        }
        drawPath(path = eggPath, brush = shellBrush)

        // Character-inspired shell markings (spots, band & belly crest)
        drawOval(
            color = bellyCol.copy(alpha = 0.45f),
            topLeft = Offset(w * 0.30f, h * 0.48f),
            size = Size(w * 0.40f, h * 0.30f),
        )
        drawCircle(color = accentCol.copy(alpha = 0.78f), radius = w * 0.065f, center = Offset(w * 0.36f, h * 0.36f))
        drawCircle(color = earCol.copy(alpha = 0.72f), radius = w * 0.052f, center = Offset(w * 0.64f, h * 0.41f))
        drawCircle(color = accentCol.copy(alpha = 0.68f), radius = w * 0.045f, center = Offset(w * 0.56f, h * 0.25f))

        // Glossy specular highlight
        drawOval(
            color = Color.White.copy(alpha = 0.48f),
            topLeft = Offset(w * 0.31f, h * 0.20f),
            size = Size(w * 0.13f, h * 0.20f),
        )

        // Egg outline
        drawPath(
            path = eggPath,
            color = Color(0x38280A32),
            style = Stroke(width = 3.5f),
        )

        // Progressive glowing hatch cracks
        if (cracks >= 1) {
            val c1 = Path().apply {
                moveTo(w * 0.35f, h * 0.42f)
                lineTo(w * 0.46f, h * 0.37f)
                lineTo(w * 0.54f, h * 0.45f)
                lineTo(w * 0.64f, h * 0.39f)
            }
            drawPath(c1, Color(0xFFFFF6B8), style = Stroke(width = 6f, cap = StrokeCap.Round))
            drawPath(c1, Color(0xFF42214D), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
        }
        if (cracks >= 2) {
            val c2 = Path().apply {
                moveTo(w * 0.26f, h * 0.56f)
                lineTo(w * 0.41f, h * 0.51f)
                lineTo(w * 0.51f, h * 0.59f)
                lineTo(w * 0.63f, h * 0.51f)
                lineTo(w * 0.74f, h * 0.57f)
                moveTo(w * 0.46f, h * 0.37f)
                lineTo(w * 0.49f, h * 0.25f)
            }
            drawPath(c2, accentCol.copy(alpha = 0.9f), style = Stroke(width = 7f, cap = StrokeCap.Round))
            drawPath(c2, Color(0xFF351940), style = Stroke(width = 3.0f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun HatcheryDialog(
    target: HatchTarget,
    onPlayChime: (Float) -> Unit,
    onHatchComplete: (speciesId: String, equip: Boolean) -> Unit,
) {
    val sp = HollowUniverse.getSpecies(target.speciesId)
    val r = HollowUniverse.RARITIES[sp.rarity] ?: HollowUniverse.RARITIES["common"]!!
    val rarityCol = parseHexColor(r.edge, HollowColors.Pink)
    var taps by remember(target.speciesId) { mutableIntStateOf(0) }
    val hatched = taps >= 3

    val wobble = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    val glowPulse = rememberInfiniteTransition(label = "hatch_glow")
    val haloScale by glowPulse.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "hatch_halo",
    )

    LaunchedEffect(hatched) {
        if (hatched) {
            popScale.snapTo(0.4f)
            popScale.animateTo(1.12f, tween(240, easing = FastOutSlowInEasing))
            popScale.animateTo(1f, tween(160))
        }
    }

    fun tapEgg() {
        if (hatched) return
        val next = taps + 1
        taps = next
        onPlayChime(0.92f + next * 0.2f)
        scope.launch {
            wobble.snapTo(if (next % 2 == 1) -12f else 12f)
            wobble.animateTo(if (next % 2 == 1) 9f else -9f, tween(70))
            wobble.animateTo(0f, tween(130))
        }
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
            shadowElevation = 22.dp,
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 340.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(rarityCol.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (hatched) "HATCHED! · ${r.label.uppercase()}" else "HATCHERY · ${target.source}",
                        color = rarityCol,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(if (hatched) popScale.value else haloScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(rarityCol.copy(alpha = 0.24f), Color.Transparent)
                            )
                        )
                        .testTag("hatch_egg_button")
                        .clickable(enabled = !hatched, role = Role.Button) { tapEgg() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!hatched) {
                        EggDesignCanvas(
                            species = sp,
                            cracks = taps,
                            size = 138.dp,
                            modifier = Modifier.rotate(wobble.value),
                        )
                    } else {
                        // Popped shell celebration + Hatched Puffle
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            for (i in 0 until 10) {
                                val a = (i / 10f) * 6.283f
                                val rDist = size.width * 0.42f
                                drawCircle(
                                    color = if (i % 2 == 0) HollowColors.Gold else rarityCol,
                                    radius = 5.5f,
                                    center = Offset(cx + cos(a) * rDist, cy + sin(a) * rDist),
                                )
                            }
                        }
                        PuffleAvatar(species = sp, size = 118.dp, animate = true)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!hatched) {
                    Text(
                        text = "${r.label} Design Egg",
                        color = HollowColors.Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (taps) {
                            0 -> "Tap the egg to begin hatching out its design!"
                            1 -> "It's wiggling! Tap again to crack the shell..."
                            else -> "One more tap — it's ready to hatch!"
                        },
                        color = HollowColors.Ink2,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(8.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.GradGold)
                            .testTag("tap_to_hatch_button")
                            .clickable(role = Role.Button) { tapEgg() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "TAP TO HATCH (${taps}/3)",
                            color = HollowColors.GoldText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                    }
                } else {
                    Text(
                        text = sp.name,
                        color = HollowColors.Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${sp.element} · ${sp.skill}",
                        color = rarityCol,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = sp.blurb,
                        color = HollowColors.Ink2,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(8.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.GradPink)
                            .testTag("hatch_equip_button")
                            .clickable(role = Role.Button) { onHatchComplete(sp.id, true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "EQUIP & PLAY!",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.Paper3)
                            .testTag("hatch_keep_button")
                            .clickable(role = Role.Button) { onHatchComplete(sp.id, false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "KEEP IN HOLLOW",
                            color = HollowColors.Ink2,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HatcheryTab(
    save: SaveData,
    saveRepo: SaveRepository,
    onHatchEgg: (String) -> Unit,
    onIncubateEgg: (rareOnly: Boolean) -> Unit,
    onOpenPlinko: () -> Unit,
) {
    val unhatched = save.pendingEggs
    val canStars = saveRepo.canAfford(120, "coins")
    val canCrystals = saveRepo.canAfford(8, "blossoms")

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(HollowColors.PinkSoft)
                    .border(1.dp, HollowColors.Line2, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PUFFLE HATCHERY", color = HollowColors.PinkLo, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(
                            text = if (unhatched.isEmpty()) "Incubate a Mystery Egg or play Plinko!" else "${unhatched.size} egg${if (unhatched.size == 1) "" else "s"} ready to hatch!",
                            color = HollowColors.Ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.GradPlinko)
                            .clickable(role = Role.Button) { onOpenPlinko() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("PLINKO", color = Color(0xFF6A1D4A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SheetCtaButton(
                            label = "EGG · 120 ★",
                            style = if (canStars) CtaStyle.LOCKED_AFFORDABLE else CtaStyle.DISABLED,
                            enabled = canStars,
                            onClick = { onIncubateEgg(false) },
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SheetCtaButton(
                            label = "RARE+ · 8 ❁",
                            style = if (canCrystals) CtaStyle.OWNED else CtaStyle.DISABLED,
                            enabled = canCrystals,
                            onClick = { onIncubateEgg(true) },
                        )
                    }
                }
            }
        }

        if (unhatched.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Every new Puffle you buy, catch wild, or win in Plinko creates its own custom egg here to tap and hatch out!",
                    color = HollowColors.Ink3,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                )
            }
        } else {
            items(unhatched) { eggId ->
                val sp = HollowUniverse.getSpecies(eggId)
                val r = HollowUniverse.RARITIES[sp.rarity] ?: HollowUniverse.RARITIES["common"]!!
                val edge = parseHexColor(r.edge, HollowColors.Pink)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(HollowColors.Paper2)
                        .border(1.5.dp, edge.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .clickable(role = Role.Button) { onHatchEgg(eggId) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(r.label.uppercase(), color = edge, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    EggDesignCanvas(species = sp, cracks = 0, size = 76.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Ready Egg", color = HollowColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(6.dp))
                    SheetCtaButton(
                        label = "HATCH!",
                        style = CtaStyle.LOCKED_AFFORDABLE,
                        enabled = true,
                        onClick = { onHatchEgg(eggId) },
                    )
                }
            }
        }
    }
}
