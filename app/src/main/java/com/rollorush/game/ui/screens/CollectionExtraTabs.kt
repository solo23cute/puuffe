package com.rollorush.game.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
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
import com.rollorush.game.ui.theme.HollowColors
import com.rollorush.game.ui.theme.parseHexColor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun VariantsTab(save: SaveData) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader("Special Variants")
        HollowUniverse.SPECIALS.forEach { sp ->
            val has = sp.id in save.species
            val r = HollowUniverse.RARITIES[sp.rarity] ?: HollowUniverse.RARITIES["special"] ?: HollowUniverse.RARITIES.values.first()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (has) 1f else 0.7f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (has) HollowColors.MintSoft else HollowColors.Paper2)
                    .border(1.dp, HollowColors.Line, RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PuffleAvatar(species = sp, size = 46.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(sp.name, color = HollowColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${r.label} · ${if (has) "COLLECTED" else "PLINKO REWARD"}",
                        color = if (has) HollowColors.MintLo else HollowColors.Ink3,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = if (has) "✓" else "?",
                    color = if (has) HollowColors.MintLo else HollowColors.Ink3,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        SectionHeader("Variant Progress by Puffle")
        HollowUniverse.TYPES.forEach { t ->
            val total = 14
            val have = HollowUniverse.SPECIES.count { it.type == t.id && it.id in save.species }
            ProgressLineRow(label = t.name, valueText = "$have/$total", fraction = have.toFloat() / total)
        }
        SheetNote("Special variants drop from Plinko. Colour and rarity variants are in the Puffle Collection.")
    }
}

@Composable
fun RealmsTab(save: SaveData, onEnterLevel: (Int) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(HollowUniverse.BIOMES.size) { i ->
            val b = HollowUniverse.BIOMES[i]
            val clears = save.mastery[b.id] ?: 0
            val bossKey = if (clears > 0 && b.bossAlt != null) b.bossAlt else b.boss
            val boss = HollowUniverse.BOSSES[bossKey]
            val isStart = i == save.startRealm
            val cGrass = parseHexColor(b.grass, HollowColors.Mint)
            val cRock = parseHexColor(b.rock, HollowColors.Violet)
            val cCrystal = parseHexColor(b.crystal, HollowColors.Gold)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isStart) HollowColors.PinkSoft else HollowColors.Paper2)
                    .border(
                        width = if (isStart) 1.5.dp else 1.dp,
                        color = if (isStart) HollowColors.Pink else HollowColors.Line,
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable(role = Role.Button) { onEnterLevel(i) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(cGrass, cRock, cCrystal)))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("LEVEL ${i + 1}", color = HollowColors.PinkLo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(b.name, color = HollowColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("${b.biome} · ${b.weather.joinToString(" / ")}", color = HollowColors.Ink2, fontSize = 11.5.sp)
                    Text(
                        text = "${boss?.let { "BOSS · ${it.name}" } ?: "no guardian"}${if (clears > 0) " · CLEARED ×$clears" else ""}",
                        color = HollowColors.Ink3,
                        fontSize = 11.sp,
                    )
                }
                Box(modifier = Modifier.width(104.dp)) {
                    SheetCtaButton(
                        label = if (isStart) "PLAY AGAIN" else "PLAY LEVEL",
                        style = if (isStart) CtaStyle.SELECTED else CtaStyle.OWNED,
                        enabled = true,
                        onClick = { onEnterLevel(i) },
                    )
                }
            }
        }
        item {
            SheetNote("Click any level to jump straight in — every click generates a fresh endless path that evolves as you run.")
        }
    }
}

@Composable
fun CodexTab() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader("Elements")
        HollowUniverse.ELEMENTS.values.forEach { e ->
            val strong = e.strong.joinToString(", ") { HollowUniverse.ELEMENTS[it]?.name ?: it }
            val weak = e.weak.joinToString(", ") { HollowUniverse.ELEMENTS[it]?.name ?: it }
            CodexRowCard(e.name, "beats $strong · loses to $weak", parseHexColor(e.color, HollowColors.Pink))
        }
        SectionHeader("Puffle Types")
        HollowUniverse.TYPES.forEach { t ->
            CodexRowCard(t.name, "${t.element} · ${t.skill}", parseHexColor(t.pal.b, HollowColors.Pink))
        }
        SectionHeader("Rarities")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HollowUniverse.RARITIES.values.forEach { r ->
                CodexPill("${r.label} · ${r.weight}%", parseHexColor(r.edge, HollowColors.Pink))
            }
        }
        SectionHeader("Weather")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HollowUniverse.WEATHERS.values.forEach { w ->
                CodexPill("${w.icon} ${w.name}", parseHexColor(w.color, HollowColors.Violet))
            }
        }
        SectionHeader("Bosses")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HollowUniverse.BOSSES.values.forEach { b ->
                CodexPill("☠ ${b.name}", parseHexColor(b.color, HollowColors.Pink))
            }
        }
        SectionHeader("Evolution")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HollowUniverse.STAGES.forEach { s ->
                CodexPill("${s.name} · ${s.xp}xp", HollowColors.Violet)
            }
        }
        SectionHeader("Skills")
        HollowUniverse.SKILLS.values.forEach { s ->
            CodexRowCard("${s.icon} ${s.name}", s.blurb, HollowColors.Violet)
        }
        SectionHeader("Collectibles")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HollowUniverse.CURRENCIES.forEach { c ->
                CodexPill("${c.icon} ${c.name}", parseHexColor(c.color, HollowColors.Gold))
            }
        }
    }
}

@Composable
fun TeamTab(save: SaveData, saveRepo: SaveRepository, onToggleTeam: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (i in 0 until 5) {
                val id = save.team.getOrNull(i)
                if (id == null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(142.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(HollowColors.Paper2)
                            .border(1.dp, HollowColors.Line, RoundedCornerShape(16.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("+", color = HollowColors.Ink3, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("empty", color = HollowColors.Ink3, fontSize = 11.sp)
                    }
                } else {
                    val s = HollowUniverse.getSpecies(id)
                    val xp = saveRepo.petXp(id)
                    val stage = HollowUniverse.stageForXp(xp)
                    val rarity = HollowUniverse.RARITIES[s.rarity]
                    val edge = parseHexColor(rarity?.edge ?: "#ef5c9d", HollowColors.Pink)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(142.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(HollowColors.Paper2)
                            .border(1.5.dp, edge.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PuffleAvatar(species = s, size = 48.dp)
                        Text(stage.name, color = HollowColors.Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("$xp xp", color = HollowColors.Ink3, fontSize = 10.sp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(HollowColors.Paper3)
                                .clickable(role = Role.Button) { onToggleTeam(id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("OUT", color = HollowColors.Ink2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        SheetNote("5 active companions fight alongside you · 20 reserve slots · they orbit, boost pickups and evolve as they travel.")
        SectionHeader("Reserve")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val rows = save.species.take(60).chunked(2)
            rows.forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { id ->
                        val s = HollowUniverse.getSpecies(id)
                        val inTeam = id in save.team
                        Box(modifier = Modifier.weight(1f)) {
                            FilterChipButton(
                                label = s.name,
                                selected = inTeam,
                                onClick = { onToggleTeam(id) },
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun TrailsTab(save: SaveData, saveRepo: SaveRepository, onBuyOrSelect: (String, String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(Catalog.TRAILS, key = { it.id }) { t ->
            val owned = t.id in save.trails
            val selected = save.selectedTrail == t.id
            val canBuy = saveRepo.canAfford(t.price, t.currency)
            Column(
                modifier = Modifier
                    .alpha(if (owned) 1f else 0.85f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected) HollowColors.PinkSoft else Color(0xFFFFF4FA))
                    .border(if (selected) 2.dp else 1.dp, if (selected) HollowColors.Pink else Color(0xFFFFB3D9), RoundedCornerShape(20.dp))
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("TRAIL", color = Color(0xFFC2457E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2A1838), Color(0xFF5B3B72)))),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    t.colors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(12.dp)
                                .background(Color((0xFF000000L or c.toLong()).toInt()), CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(t.name, color = HollowColors.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Leaves a ribbon behind you.", color = HollowColors.Ink2, fontSize = 10.5.sp, textAlign = TextAlign.Center, maxLines = 2)
                Spacer(modifier = Modifier.height(8.dp))
                SheetCtaButton(
                    label = when {
                        selected -> "SELECTED"
                        owned -> "SELECT"
                        else -> Catalog.priceLabel(t.price, t.currency)
                    },
                    style = when {
                        selected -> CtaStyle.SELECTED
                        owned -> CtaStyle.OWNED
                        canBuy -> CtaStyle.LOCKED_AFFORDABLE
                        else -> CtaStyle.DISABLED
                    },
                    enabled = !selected && (owned || canBuy),
                    onClick = { onBuyOrSelect("trail", t.id) },
                )
            }
        }
    }
}

@Composable
fun BoardsTab(save: SaveData, saveRepo: SaveRepository, onBuyOrSelect: (String, String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(Catalog.BOARDS, key = { it.id }) { b ->
            val owned = b.id in save.boards
            val selected = save.selectedBoard == b.id
            val canBuy = saveRepo.canAfford(b.price, b.currency)
            val deck = parseHexColor(b.deck, HollowColors.PinkSoft)
            val rim = parseHexColor(b.rim, HollowColors.Pink)
            Column(
                modifier = Modifier
                    .alpha(if (owned) 1f else 0.85f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected) Color(0xFFF0E6FF) else HollowColors.Paper2)
                    .border(if (selected) 2.dp else 1.dp, if (selected) HollowColors.Violet else Color(0xFFC6A8FF), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("BOARD", color = Color(0xFF7A52C9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(34.dp)
                        .shadow(6.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.verticalGradient(listOf(deck, rim)))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(b.name, color = HollowColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Ride 12 s and shrug off one crash.", color = HollowColors.Ink2, fontSize = 11.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(10.dp))
                SheetCtaButton(
                    label = when {
                        selected -> "SELECTED"
                        owned -> "SELECT"
                        else -> Catalog.priceLabel(b.price, b.currency)
                    },
                    style = when {
                        selected -> CtaStyle.SELECTED
                        owned -> CtaStyle.OWNED
                        canBuy -> CtaStyle.LOCKED_AFFORDABLE
                        else -> CtaStyle.DISABLED
                    },
                    enabled = !selected && (owned || canBuy),
                    onClick = { onBuyOrSelect("board", b.id) },
                )
            }
        }
    }
}

@Composable
fun MissionsTab(save: SaveData) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        save.missions.forEach { m ->
            val pct = min(1f, m.progress.toFloat() / max(1, m.target).toFloat())
            val rewardText = when {
                m.rewardCoins > 0 -> "${m.rewardCoins} stars"
                m.rewardBlossoms > 0 -> "${m.rewardBlossoms} crystals"
                m.rewardKeys > 0 -> "${m.rewardKeys} token"
                m.rewardShards > 0 -> "${m.rewardShards} shards"
                else -> "${m.rewardDust} dust"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (m.done) HollowColors.MintSoft else HollowColors.Paper2)
                    .border(1.dp, HollowColors.Line, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(if (m.done) HollowColors.Mint else HollowColors.PinkSoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (m.done) "✓" else "✦", color = if (m.done) Color.White else HollowColors.PinkLo, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${m.label} (${min(m.progress, m.target)}/${m.target})", color = HollowColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.Paper3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(pct)
                                .background(if (m.done) Brush.horizontalGradient(listOf(HollowColors.Mint, HollowColors.MintLo)) else HollowColors.GradProgress),
                        )
                    }
                }
                Text(
                    text = if (m.done) "CLAIMED" else rewardText,
                    color = if (m.done) HollowColors.MintLo else HollowColors.GoldLo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        SheetNote("Missions refresh every day. Rewards land the moment you finish one.")
    }
}

@Composable
fun LeaderboardTab(save: SaveData) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (save.leaderboards.isEmpty()) {
            SheetNote("No runs recorded yet. Play a run to claim a spot!")
        } else {
            save.leaderboards.forEachIndexed { idx, entry ->
                val sp = HollowUniverse.getSpecies(entry.species)
                val medal = when (idx) {
                    0 -> "1st"
                    1 -> "2nd"
                    2 -> "3rd"
                    else -> "#${idx + 1}"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (idx < 3) HollowColors.PinkSoft else HollowColors.Paper2)
                        .border(1.dp, HollowColors.Line, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(medal, color = HollowColors.PinkLo, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                    Text(sp.name, color = HollowColors.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("${entry.distance} m", color = HollowColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${entry.score} pts", color = HollowColors.Ink2, fontSize = 12.sp)
                }
            }
        }
        SheetNote("Top 10 runs by distance. New runs are recorded automatically.")
    }
}

@Composable
fun AchievementsTab(save: SaveData, saveRepo: SaveRepository) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Catalog.ACHIEVEMENTS.forEach { ach ->
            val progress = saveRepo.achievementProgress(ach.id, save)
            val tier = Catalog.achievementTier(ach, progress)
            val nextTarget = if (tier < 4) ach.tiers[tier + 1].target else ach.tiers[4].target
            val pct = min(1f, progress.toFloat() / max(1, nextTarget).toFloat())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (tier >= 0) HollowColors.MintSoft else HollowColors.Paper2)
                    .border(1.dp, HollowColors.Line, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(ach.icon, fontSize = 24.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(ach.name, color = HollowColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(if (tier >= 0) ach.tiers[tier].label else "Locked", color = HollowColors.Ink2, fontSize = 11.5.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HollowColors.Paper3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(pct)
                                .background(HollowColors.GradProgress),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text("$progress / $nextTarget", color = HollowColors.Ink3, fontSize = 11.sp)
                }
            }
        }
        SheetNote("Complete achievements for bragging rights and milestones.")
    }
}

@Composable
fun ProfileTab(save: SaveData, saveRepo: SaveRepository, onSetControlMode: (String) -> Unit) {
    val c = saveRepo.completion(save)
    val statRows = listOf(
        "Highest Score" to max(save.bestScore, save.best).toString(),
        "Total Stars Collected" to max(save.totalCoins, save.coins).toString(),
        "Total Runs" to save.runs.toString(),
        "Total Time Played" to formatPlayTime(save.timePlayed),
        "Total Distance" to "${save.totalDistance} m",
        "Puffles Collected" to "${c.counts.rollos} / ${c.counts.rollosTotal}",
        "Variants Collected" to c.counts.variants.toString(),
        "Special Variants" to "${c.counts.specials} / ${c.counts.specialsTotal}",
        "Trails Unlocked" to "${c.counts.trails} / ${c.counts.trailsTotal}",
        "Biomes Discovered" to "${c.counts.realms} / ${c.counts.realmsTotal}",
        "Achievements Earned" to "${c.counts.tiers} / ${c.counts.tiersTotal}",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Completion Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(HollowColors.PinkSoft)
                .border(1.dp, HollowColors.Line2, RoundedCornerShape(20.dp))
                .padding(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("COLLECTION COMPLETE", color = HollowColors.PinkLo, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Text("${c.pct}%", color = HollowColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((c.pct / 100f).coerceIn(0f, 1f))
                        .background(HollowColors.GradProgress),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(10, 25, 50, 75, 100).forEach { at ->
                    val done = save.milestones[at] == true
                    Text(
                        text = "${if (done) "✓" else "○"} $at%",
                        color = if (done) HollowColors.MintLo else HollowColors.Ink3,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Lifetime stats
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(HollowColors.Paper2)
                .border(1.dp, HollowColors.Line, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            statRows.forEachIndexed { i, (k, v) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(k, color = HollowColors.Ink2, fontSize = 12.5.sp)
                    Text(v, color = HollowColors.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                if (i < statRows.lastIndex) HorizontalDivider(color = HollowColors.Line)
            }
        }

        SheetNote("Completion grows with every Puffle, variant, trail, biome and achievement.")

        // Group Breakdown
        val groups = listOf(
            "Puffles" to c.groups.rollos,
            "Variants" to c.groups.variants,
            "Specials" to c.groups.specials,
            "Trails" to c.groups.trails,
            "Biomes" to c.groups.realms,
            "Achievements" to c.groups.achievements,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            groups.forEach { (k, v) ->
                val pct = (v * 100.0).roundToInt()
                ProgressLineRow(label = k, valueText = "$pct%", fraction = v.toFloat())
            }
        }

        // Control Style Selector
        SectionHeader("Control Style")
        val modes = listOf(
            Triple("drag", "Drag", "Swipe left / right anywhere to steer"),
            Triple("arrows", "Arrows", "On-screen left / right buttons"),
            Triple("tilt", "Tilt", "Tilt your phone to steer"),
        )
        modes.forEach { (id, label, blurb) ->
            val active = save.controlMode == id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) HollowColors.PinkSoft else HollowColors.Paper2)
                    .border(if (active) 2.dp else 1.dp, if (active) HollowColors.Pink else HollowColors.Line, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { onSetControlMode(id) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, color = HollowColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(blurb, color = HollowColors.Ink2, fontSize = 11.5.sp)
                }
                Text(if (active) "ACTIVE" else "USE", color = if (active) HollowColors.PinkLo else HollowColors.Ink3, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = HollowColors.Ink3,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun SheetNote(text: String) {
    Text(
        text = text,
        color = HollowColors.Ink3,
        fontSize = 11.5.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    )
}

@Composable
private fun ProgressLineRow(label: String, valueText: String, fraction: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, color = HollowColors.Ink2, fontSize = 12.sp, modifier = Modifier.width(108.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(HollowColors.GradProgress),
            )
        }
        Text(valueText, color = HollowColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(42.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun CodexRowCard(title: String, desc: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HollowColors.Paper2)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.size(10.dp).background(accent, CircleShape))
        Column {
            Text(title, color = HollowColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = HollowColors.Ink2, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun CodexPill(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(text, color = HollowColors.Ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun formatPlayTime(seconds: Int): String {
    val s = max(0, seconds)
    val h = s / 3600
    val m = (s % 3600) / 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s % 60}s"
        else -> "${s}s"
    }
}
