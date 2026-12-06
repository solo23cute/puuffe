package com.rollorush.game.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.Catalog
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.SaveData
import com.rollorush.game.data.SaveRepository
import com.rollorush.game.ui.components.PuffleAvatar
import com.rollorush.game.ui.components.WalletColumn
import com.rollorush.game.ui.theme.FredokaFontFamily
import com.rollorush.game.ui.theme.HollowColors

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import com.rollorush.game.ui.theme.parseHexColor

@Composable
fun TitleOverlay(
    save: SaveData,
    saveRepo: SaveRepository,
    currentLevelIndex: Int,
    onPlay: () -> Unit,
    onFeaturedTap: () -> Unit,
    onOpenPanel: (String) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onHatchery: () -> Unit,
    onClaimGift: () -> Unit,
    onClaimSeason: () -> Unit,
    onCycleTod: () -> Unit,
    onPlinko: () -> Unit,
) {
    val featured = HollowUniverse.getSpecies(save.selectedSpecies)
    val ownedFeatured = saveRepo.owns("species", featured.id, save)
    val pendingFeatured = featured.id in save.pendingEggs
    val giftAvailable = saveRepo.giftAvailable(save)
    val seasonAvailable = saveRepo.seasonAvailable(save)
    val season = SaveRepository.currentSeason()
    val completion = saveRepo.completion(save)
    val eggCount = save.pendingEggs.size

    val giftPulse = rememberInfiniteTransition(label = "gift_pulse")
    val giftScale by giftPulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "gift_scale",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0x293C1446),
                    0.32f to Color.Transparent,
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top bar: wallet on left, scrollable action chips on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WalletColumn(save)

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("shop_icon_button")
                        .clickable(role = Role.Button) { onOpenPanel("characters") },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("🛍", fontSize = 20.sp)
                    }
                }

                if (giftAvailable) {
                    ActionPill(
                        label = "DAILY GIFT",
                        brush = HollowColors.GradGold,
                        textColor = HollowColors.GoldText,
                        modifier = Modifier
                            .scale(giftScale)
                            .testTag("daily_gift_button"),
                        onClick = onClaimGift,
                    )
                }

                if (seasonAvailable && season != null) {
                    ActionPill(
                        label = "${season.emoji} ${season.name.uppercase()}",
                        brush = HollowColors.GradSeason,
                        textColor = Color(0xFF123F66),
                        modifier = Modifier.testTag("season_gift_button"),
                        onClick = onClaimSeason,
                    )
                }

                ActionPill(
                    label = save.timeOfDay.uppercase(),
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFDF8FF))),
                    textColor = HollowColors.Ink,
                    modifier = Modifier.testTag("time_of_day_button"),
                    onClick = onCycleTod,
                )

                ActionPill(
                    label = if (eggCount > 0) "HATCHERY ($eggCount)" else "HATCHERY",
                    brush = if (eggCount > 0) HollowColors.GradGold else Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF0F7))),
                    textColor = if (eggCount > 0) HollowColors.GoldText else HollowColors.PinkLo,
                    modifier = Modifier.testTag("hatchery_button"),
                    onClick = onHatchery,
                )

                ActionPill(
                    label = "PLINKO",
                    brush = HollowColors.GradPlinko,
                    textColor = Color(0xFF6A1D4A),
                    modifier = Modifier.testTag("plinko_button"),
                    onClick = onPlinko,
                )
            }
        }

        // Center Brand Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "EVERY ROLL COUNTS",
                color = Color(0xF5FFFFFF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 4.sp,
                style = TextStyle(
                    fontFamily = FredokaFontFamily,
                    shadow = Shadow(Color(0x73461446), Offset(0f, 2f), 8f),
                ),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sprite Hollows",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 46.sp,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = FredokaFontFamily,
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD6EC))),
                    shadow = Shadow(Color(0x5978185A), Offset(0f, 6f), 14f),
                ),
            )
            Text(
                text = "Puffles Rush",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = FredokaFontFamily,
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD6EC))),
                    shadow = Shadow(Color(0x5978185A), Offset(0f, 4f), 10f),
                ),
            )
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // Equipped Puffle Plate
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = HollowColors.Glass,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .testTag("featured_puffle_plate")
                    .clickable(role = Role.Button) { onFeaturedTap() },
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PuffleAvatar(species = featured, size = 44.dp, animate = true)
                    Column {
                        Text(
                            text = featured.name,
                            color = HollowColors.Ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                pendingFeatured -> "EGG READY · TAP TO HATCH"
                                ownedFeatured -> "EQUIPPED · TAP TO EQUIP"
                                else -> "FEATURED PUFFLE · ${Catalog.priceLabel(featured.price, featured.currency)}"
                            },
                            color = HollowColors.Ink2,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
            }

            // Live Level Switcher Strip (tapping switches level & generates a fresh endless path)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HollowUniverse.BIOMES.forEachIndexed { idx, b ->
                    val active = idx == currentLevelIndex
                    val swatch = parseHexColor(b.grass, HollowColors.Mint)
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) HollowColors.Pink else Color(0xD9FFFFFF))
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) Color.White else Color(0x44FFFFFF),
                                shape = RoundedCornerShape(999.dp),
                            )
                            .testTag("level_chip_$idx")
                            .clickable(role = Role.Button) { onSelectLevel(idx) }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(swatch, CircleShape)
                                .border(1.dp, Color.White, CircleShape)
                        )
                        Text(
                            text = "L${idx + 1} · ${b.name}",
                            color = if (active) Color.White else HollowColors.Ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Primary PLAY button
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(58.dp)
                    .shadow(10.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x6BE03D8A), spotColor = Color(0x6BE03D8A))
                    .clip(RoundedCornerShape(999.dp))
                    .background(HollowColors.GradPink)
                    .testTag("play_button")
                    .clickable(role = Role.Button) { onPlay() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "PLAY",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.5.sp,
                )
            }

            // 4-button Menu Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuTile("✦", "PUFFLES", Modifier.weight(1f).testTag("menu_puffles_button")) {
                    onOpenPanel("characters")
                }
                MenuTile("❁", "LEVELS", Modifier.weight(1f).testTag("menu_realms_button")) {
                    onOpenPanel("realms")
                }
                MenuTile("❥", "TEAM", Modifier.weight(1f).testTag("menu_team_button")) {
                    onOpenPanel("pets")
                }
                MenuTile("✓", "DAILY", Modifier.weight(1f).testTag("menu_daily_button")) {
                    onOpenPanel("missions")
                }
            }

            // Best stats pill
            Row(
                modifier = Modifier
                    .background(HollowColors.DarkChip, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("BEST", color = Color(0xBFFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
                Text("${save.best} m", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Box(modifier = Modifier.size(4.dp).background(Color(0x99FFFFFF), CircleShape))
                Text(save.bestScore.toString(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            // Collection % pill
            Text(
                text = "COLLECTION ${completion.pct}% · ${completion.counts.rollos}/${completion.counts.rollosTotal} PUFFLES · ${completion.counts.specials} SPECIALS",
                color = HollowColors.Ink2,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color(0xCCFFFFFF), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .clickable(role = Role.Button) { onOpenPanel("profile") },
            )
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    brush: Brush,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(6.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(brush)
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun MenuTile(
    icon: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HollowColors.Glass,
        shadowElevation = 6.dp,
        modifier = modifier
            .height(54.dp)
            .clickable(role = Role.Button) { onClick() },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(icon, color = HollowColors.PinkLo, fontSize = 15.sp, lineHeight = 16.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, color = HollowColors.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        }
    }
}
