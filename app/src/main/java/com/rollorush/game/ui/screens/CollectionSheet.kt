package com.rollorush.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rollorush.game.data.Catalog
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.PuffleSpecies
import com.rollorush.game.data.SaveData
import com.rollorush.game.data.SaveRepository
import com.rollorush.game.ui.components.PuffleAvatar
import com.rollorush.game.ui.components.WalletHorizontalRow
import com.rollorush.game.ui.theme.HollowColors
import com.rollorush.game.ui.theme.parseHexColor
import kotlin.math.min

private data class SheetTabItem(val id: String, val label: String, val title: String)

private val SHEET_TABS = listOf(
    SheetTabItem("characters", "Puffles", "Puffle Collection"),
    SheetTabItem("hatchery", "Hatchery", "Puffle Hatchery"),
    SheetTabItem("variants", "Variants", "Variant Gallery"),
    SheetTabItem("realms", "Levels", "Runner Levels"),
    SheetTabItem("codex", "Codex", "Collection Codex"),
    SheetTabItem("pets", "Team", "Companion Team"),
    SheetTabItem("trails", "Trails", "Trail Gallery"),
    SheetTabItem("boards", "Boards", "Puffle Shop"),
    SheetTabItem("missions", "Daily", "Daily Missions"),
    SheetTabItem("leaderboard", "Ranks", "Leaderboard"),
    SheetTabItem("achievements", "Goals", "Achievement Gallery"),
    SheetTabItem("profile", "Profile", "Player Profile"),
)

@Composable
fun CollectionSheet(
    save: SaveData,
    saveRepo: SaveRepository,
    activeTab: String,
    detailSpeciesId: String?,
    onSelectTab: (String) -> Unit,
    onClose: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onBuyOrSelect: (String, String) -> Unit,
    onToggleTeam: (String) -> Unit,
    onEnterLevel: (Int) -> Unit,
    onOpenHatchery: (String) -> Unit,
    onIncubateEgg: (Boolean) -> Unit,
    onOpenPlinko: () -> Unit,
    onSetControlMode: (String) -> Unit,
) {
    BackHandler {
        if (detailSpeciesId != null) {
            onCloseDetail()
        } else {
            onClose()
        }
    }

    val title = SHEET_TABS.firstOrNull { it.id == activeTab }?.title ?: "The Hollow"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HollowColors.Scrim)
            .clickable(enabled = true, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = HollowColors.Paper,
            shadowElevation = 22.dp,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 22.dp)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clickable(enabled = true, onClick = {}),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        color = HollowColors.Ink,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = HollowColors.Paper3,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_sheet_button")
                            .clickable(role = Role.Button) { onClose() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close sheet",
                                tint = HollowColors.Ink2,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    WalletHorizontalRow(save = save, lightBackground = true)
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tab bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SHEET_TABS.forEach { tab ->
                        val active = tab.id == activeTab
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) HollowColors.GradPink else Brush.verticalGradient(listOf(HollowColors.Paper3, HollowColors.Paper3)))
                                .testTag("sheet_tab_${tab.id}")
                                .clickable(role = Role.Button) { onSelectTab(tab.id) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) Color.White else HollowColors.Ink2,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tab Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when (activeTab) {
                        "characters", "shop" -> {
                            if (detailSpeciesId != null) {
                                PuffleDetailView(
                                    species = HollowUniverse.getSpecies(detailSpeciesId),
                                    save = save,
                                    saveRepo = saveRepo,
                                    onClose = onCloseDetail,
                                    onOpenDetail = onOpenDetail,
                                    onBuyOrSelect = onBuyOrSelect,
                                    onToggleTeam = onToggleTeam,
                                )
                            } else {
                                PuffleCollectionTab(
                                    save = save,
                                    saveRepo = saveRepo,
                                    onOpenDetail = onOpenDetail,
                                    onBuyOrSelect = onBuyOrSelect,
                                )
                            }
                        }
                        "hatchery" -> HatcheryTab(
                            save = save,
                            saveRepo = saveRepo,
                            onHatchEgg = onOpenHatchery,
                            onIncubateEgg = onIncubateEgg,
                            onOpenPlinko = onOpenPlinko,
                        )
                        "variants" -> VariantsTab(save = save)
                        "realms" -> RealmsTab(save = save, onEnterLevel = onEnterLevel)
                        "codex" -> CodexTab()
                        "pets" -> TeamTab(save = save, saveRepo = saveRepo, onToggleTeam = onToggleTeam)
                        "trails" -> TrailsTab(save = save, saveRepo = saveRepo, onBuyOrSelect = onBuyOrSelect)
                        "boards" -> BoardsTab(save = save, saveRepo = saveRepo, onBuyOrSelect = onBuyOrSelect)
                        "missions" -> MissionsTab(save = save)
                        "leaderboard" -> LeaderboardTab(save = save)
                        "achievements" -> AchievementsTab(save = save, saveRepo = saveRepo)
                        "profile" -> ProfileTab(save = save, saveRepo = saveRepo, onSetControlMode = onSetControlMode)
                    }
                }
            }
        }
    }
}

@Composable
private fun PuffleCollectionTab(
    save: SaveData,
    saveRepo: SaveRepository,
    onOpenDetail: (String) -> Unit,
    onBuyOrSelect: (String, String) -> Unit,
) {
    var filterType by remember { mutableStateOf("all") }
    var ownedOnly by remember { mutableStateOf(false) }
    var limit by remember { mutableIntStateOf(60) }

    val filtered = remember(filterType, ownedOnly, save.species) {
        var list = HollowUniverse.SPECIES
        if (filterType != "all") {
            list = list.filter { it.type == filterType || it.id.contains(filterType) }
        }
        if (ownedOnly) {
            list = list.filter { it.id in save.species }
        }
        list
    }
    val shown = filtered.take(limit)
    val completion = saveRepo.completion(save)

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChipButton(
                label = "All types",
                selected = filterType == "all",
                onClick = {
                    filterType = "all"
                    limit = 60
                },
            )
            HollowUniverse.TYPES.forEach { t ->
                FilterChipButton(
                    label = t.name.replace(" Puffle", ""),
                    selected = filterType == t.id,
                    onClick = {
                        filterType = t.id
                        limit = 60
                    },
                )
            }
            FilterChipButton(
                label = "Owned only",
                selected = ownedOnly,
                onClick = {
                    ownedOnly = !ownedOnly
                    limit = 60
                },
            )
        }

        Text(
            text = "${filtered.size} puffles · ${HollowUniverse.SPECIES.size} in the collection · ${save.species.size} owned · ${completion.pct}% complete",
            color = HollowColors.Ink3,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 136.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(shown, key = { it.id }) { s ->
                PuffleCard(
                    species = s,
                    save = save,
                    saveRepo = saveRepo,
                    onOpenDetail = { onOpenDetail(s.id) },
                    onBuyOrSelect = { onBuyOrSelect("species", s.id) },
                )
            }

            if (filtered.size > shown.size) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.Paper3)
                            .testTag("show_more_puffles_button")
                            .clickable(role = Role.Button) { limit += 60 },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "SHOW MORE · ${filtered.size - shown.size} LEFT",
                            color = HollowColors.Ink,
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
private fun PuffleCard(
    species: PuffleSpecies,
    save: SaveData,
    saveRepo: SaveRepository,
    onOpenDetail: () -> Unit,
    onBuyOrSelect: () -> Unit,
) {
    val owned = species.id in save.species
    val inNest = species.id in save.pendingEggs
    val selected = save.selectedSpecies == species.id
    val inTeam = species.id in save.team
    val rarity = HollowUniverse.RARITIES[species.rarity] ?: HollowUniverse.RARITIES["common"]!!
    val edgeColor = parseHexColor(rarity.edge, HollowColors.Pink)
    val tintColor = parseHexColor(rarity.color, HollowColors.PinkSoft).copy(alpha = 0.14f)
    val canBuy = saveRepo.canAfford(species.price, species.currency)
    val skillIcon = HollowUniverse.SKILLS[species.skill]?.icon ?: "✦"
    val shinySuffix = HollowUniverse.SHINY_BY_ID[species.shiny]?.let { " · ${it.name}" }.orEmpty()

    Column(
        modifier = Modifier
            .alpha(if (owned || inNest) 1f else 0.85f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) HollowColors.PinkSoft else tintColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) HollowColors.Pink else edgeColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(role = Role.Button) { onOpenDetail() }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "${rarity.label}$shinySuffix",
            color = edgeColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        PuffleAvatar(species = species, size = 62.dp, animate = false)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = species.name,
            color = HollowColors.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "$skillIcon ${species.skill}",
            color = HollowColors.Ink2,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (inTeam) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "TEAM",
                color = HollowColors.Violet,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Color(0x1E8A5CF5), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SheetCtaButton(
            label = when {
                selected -> "EQUIPPED"
                inNest -> "HATCH EGG"
                owned -> "EQUIP"
                else -> Catalog.priceLabel(species.price, species.currency)
            },
            style = when {
                selected -> CtaStyle.SELECTED
                owned -> CtaStyle.OWNED
                inNest || canBuy -> CtaStyle.LOCKED_AFFORDABLE
                else -> CtaStyle.DISABLED
            },
            enabled = !selected && (owned || inNest || canBuy),
            onClick = onBuyOrSelect,
        )
    }
}

@Composable
private fun PuffleDetailView(
    species: PuffleSpecies,
    save: SaveData,
    saveRepo: SaveRepository,
    onClose: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onBuyOrSelect: (String, String) -> Unit,
    onToggleTeam: (String) -> Unit,
) {
    val owned = species.id in save.species
    val inNest = species.id in save.pendingEggs
    val selected = save.selectedSpecies == species.id
    val inTeam = species.id in save.team
    val rarity = HollowUniverse.RARITIES[species.rarity] ?: HollowUniverse.RARITIES["common"]!!
    val edgeColor = parseHexColor(rarity.edge, HollowColors.Pink)
    val type = HollowUniverse.TYPE_BY_ID[species.type] ?: HollowUniverse.TYPES[0]
    val xp = save.pets[species.id] ?: 0
    val stage = HollowUniverse.stageForXp(xp)
    val canBuy = saveRepo.canAfford(species.price, species.currency)
    val elementDef = HollowUniverse.ELEMENTS[species.element]
    val strongText = (elementDef?.strong ?: emptyList())
        .map { HollowUniverse.ELEMENTS[it]?.name ?: it }
        .joinToString(", ")
        .ifEmpty { "—" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(parseHexColor(rarity.color, HollowColors.PinkSoft).copy(alpha = 0.16f))
                .border(1.5.dp, edgeColor.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(16.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${rarity.label.uppercase()} · ${type.element.uppercase()}",
                        color = edgeColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_detail_button")
                            .clickable(role = Role.Button) { onClose() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Back to collection", tint = HollowColors.Ink2)
                        }
                    }
                }

                PuffleAvatar(species = species, size = 112.dp, animate = true)
                Spacer(modifier = Modifier.height(10.dp))
                Text(species.name, color = HollowColors.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(species.blurb, color = HollowColors.Ink2, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(14.dp))

                DetailStatBar("Speed", min(1f, (species.stats.speed * 0.62).toFloat()))
                Spacer(modifier = Modifier.height(6.dp))
                DetailStatBar("Luck", min(1f, (species.stats.luck * 0.55).toFloat()))
                Spacer(modifier = Modifier.height(6.dp))
                DetailStatBar("Charm", min(1f, (species.stats.charm * 0.48).toFloat()))

                Spacer(modifier = Modifier.height(12.dp))
                val skill = HollowUniverse.SKILLS[species.skill]
                Text(
                    text = "${skill?.icon ?: "✦"} ${species.skill} — ${skill?.blurb ?: ""}",
                    color = HollowColors.Ink,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "◈ ${elementDef?.name ?: "Candy"} element · beats $strongText",
                    color = HollowColors.Ink2,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Evolution ${stage.name} · $xp xp",
                    color = HollowColors.VioletLo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when {
                        inNest -> {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SheetCtaButton(
                                    label = "HATCH EGG IN HATCHERY",
                                    style = CtaStyle.LOCKED_AFFORDABLE,
                                    enabled = true,
                                    onClick = { onBuyOrSelect("species", species.id) },
                                )
                            }
                        }
                        owned -> {
                            Box(modifier = Modifier.weight(1f)) {
                                SheetCtaButton(
                                    label = if (selected) "EQUIPPED" else "EQUIP",
                                    style = if (selected) CtaStyle.SELECTED else CtaStyle.OWNED,
                                    enabled = !selected,
                                    onClick = { onBuyOrSelect("species", species.id) },
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                SheetCtaButton(
                                    label = if (inTeam) "LEAVE TEAM" else "ADD TO TEAM",
                                    style = CtaStyle.GHOST,
                                    enabled = true,
                                    onClick = { onToggleTeam(species.id) },
                                )
                            }
                        }
                        else -> {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SheetCtaButton(
                                    label = "HATCH · ${Catalog.priceLabel(species.price, species.currency)}",
                                    style = if (canBuy) CtaStyle.LOCKED_AFFORDABLE else CtaStyle.DISABLED,
                                    enabled = canBuy,
                                    onClick = { onBuyOrSelect("species", species.id) },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "SHINY VARIANTS",
                    color = HollowColors.Ink3,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HollowUniverse.SHINIES.forEach { sh ->
                        val vid = if (species.special) species.id else "${species.type}.${species.rarity}.${sh.id}"
                        val v = HollowUniverse.getSpecies(vid)
                        val ownVar = vid in save.species
                        FilterChipButton(
                            label = if (ownVar) sh.name else "${sh.name} · ${v.price}c",
                            selected = species.shiny == sh.id,
                            onClick = { onOpenDetail(vid) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatBar(label: String, fraction: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = HollowColors.Ink2,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(52.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(HollowColors.Paper3),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                    .background(HollowColors.GradProgress),
            )
        }
    }
}

@Composable
fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) HollowColors.Pink else HollowColors.Paper3)
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else HollowColors.Ink2,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

enum class CtaStyle { SELECTED, OWNED, LOCKED_AFFORDABLE, GHOST, DISABLED }

@Composable
fun SheetCtaButton(
    label: String,
    style: CtaStyle,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bg = when (style) {
        CtaStyle.SELECTED -> Brush.verticalGradient(listOf(HollowColors.Mint, HollowColors.MintLo))
        CtaStyle.OWNED -> HollowColors.GradPink
        CtaStyle.LOCKED_AFFORDABLE -> HollowColors.GradGold
        CtaStyle.GHOST -> Brush.verticalGradient(listOf(HollowColors.Paper3, HollowColors.Paper3))
        CtaStyle.DISABLED -> Brush.verticalGradient(listOf(Color(0xFFE7DFEE), Color(0xFFE7DFEE)))
    }
    val textCol = when (style) {
        CtaStyle.SELECTED, CtaStyle.OWNED -> Color.White
        CtaStyle.LOCKED_AFFORDABLE -> HollowColors.GoldText
        CtaStyle.GHOST -> HollowColors.Ink
        CtaStyle.DISABLED -> HollowColors.Ink3
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button) { onClick() }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textCol,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
