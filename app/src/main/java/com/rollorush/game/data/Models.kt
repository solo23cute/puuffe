package com.rollorush.game.data

import kotlinx.serialization.Serializable

data class PufflePalette(
    val a: String,
    val b: String,
    val fluff: String,
    val belly: String,
    val cheek: String,
    val iris: String,
    val crystal: String,
    val aura: String,
)

data class PuffleType(
    val id: String,
    val name: String,
    val element: String,
    val accessory: String,
    val skill: String,
    val blurb: String,
    val pal: PufflePalette,
)

data class RarityDef(
    val key: String,
    val label: String,
    val color: String,
    val edge: String,
    val tier: Int,
    val weight: Double,
    val mul: Double,
)

data class ShinyDef(
    val id: String,
    val name: String,
    val mul: Double,
    val tintH: Double = 0.0,
    val tintS: Double = 0.0,
    val tintL: Double = 0.0,
    val hasTint: Boolean = true,
    val rainbow: Boolean = false,
    val blurb: String,
)

data class EvolutionStage(
    val id: String,
    val name: String,
    val scale: Float,
    val aura: Float,
    val xp: Int,
)

data class ElementDef(
    val id: String,
    val name: String,
    val color: String,
    val strong: List<String>,
    val weak: List<String>,
)

data class SkillDef(
    val name: String,
    val icon: String,
    val blurb: String,
)

data class BiomeDef(
    val id: String,
    val name: String,
    val biome: String,
    val grass: String,
    val grassAlt: String,
    val dirt: String,
    val rock: String,
    val rockDark: String,
    val leaf: String,
    val leafDark: String,
    val blossom: String,
    val crystal: String,
    val sky: String,
    val fog: String,
    val weather: List<String>,
    val boss: String,
    val blurb: String,
    val bossAlt: String? = null,
)

data class WeatherDef(
    val name: String,
    val color: String,
    val accent: String,
    val speed: Float,
    val density: Float,
    val icon: String,
)

data class PowerUpDef(
    val id: String,
    val name: String,
    val color: String,
    val icon: String,
    val duration: Float,
)

data class BossDef(
    val id: String,
    val name: String,
    val color: String,
    val reward: Int,
    val blurb: String,
    val element: String,
    val phases: Int,
)

data class CurrencyDef(
    val id: String,
    val name: String,
    val icon: String,
    val color: String,
)

data class PuffleStats(
    val speed: Double,
    val luck: Double,
    val charm: Double,
)

data class PuffleSpecies(
    val id: String,
    val name: String,
    val rarity: String,
    val type: String,
    val shiny: String,
    val skill: String,
    val accessory: String,
    val blurb: String,
    val price: Int,
    val currency: String,
    val element: String,
    val rainbow: Boolean = false,
    val magnetised: Boolean = false,
    val starter: Boolean = false,
    val special: Boolean = false,
    val bodyTop: String,
    val bodyBottom: String,
    val fluff: String,
    val belly: String,
    val cheek: String,
    val iris: String,
    val crystal: String,
    val aura: String,
    val stats: PuffleStats,
)

data class TrailDef(
    val id: String,
    val name: String,
    val price: Int,
    val currency: String,
    val colors: List<Int>,
)

data class BoardDef(
    val id: String,
    val name: String,
    val price: Int,
    val currency: String,
    val deck: String,
    val rim: String,
    val glow: String,
)

data class RewardBundle(
    val coins: Int = 0,
    val blossoms: Int = 0,
    val keys: Int = 0,
    val shards: Int = 0,
    val dust: Int = 0,
    val crystals: Int = 0,
    val fragments: Int = 0,
)

data class MissionTemplate(
    val type: String,
    val label: String,
    val targets: List<Int>,
    val reward: RewardBundle,
)

@Serializable
data class DailyMission(
    val id: String,
    val type: String,
    val label: String,
    val target: Int,
    val progress: Int = 0,
    val done: Boolean = false,
    val rewardCoins: Int = 0,
    val rewardBlossoms: Int = 0,
    val rewardKeys: Int = 0,
    val rewardShards: Int = 0,
    val rewardDust: Int = 0,
) {
    fun rewardBundle(): RewardBundle = RewardBundle(
        coins = rewardCoins,
        blossoms = rewardBlossoms,
        keys = rewardKeys,
        shards = rewardShards,
        dust = rewardDust,
    )
}

@Serializable
data class LeaderboardEntry(
    val species: String,
    val distance: Int,
    val score: Int,
    val coins: Int,
    val gates: Int,
    val date: String,
)

data class AchievementTier(
    val target: Int,
    val label: String,
)

data class AchievementDef(
    val id: String,
    val name: String,
    val icon: String,
    val tiers: List<AchievementTier>,
)

data class SeasonDef(
    val id: String,
    val name: String,
    val months: List<Int>,
    val sky: String,
    val fog: String,
    val grass: String,
    val reward: RewardBundle,
    val emoji: String,
)

@Serializable
data class SaveData(
    val v: Int = 3,
    val coins: Int = 0,
    val blossoms: Int = 0,
    val keys: Int = 1,
    val shards: Int = 0,
    val dust: Int = 0,
    val crystals: Int = 0,
    val fragments: Int = 0,
    val prestige: Int = 0,
    val best: Int = 0,
    val bestScore: Int = 0,
    val runs: Int = 0,
    val gates: Int = 0,
    val bosses: Int = 0,
    val mastery: Map<String, Int> = emptyMap(),
    val realm: Int = 0,
    val startRealm: Int = 0,
    val team: List<String> = emptyList(),
    val pets: Map<String, Int> = emptyMap(),
    val wild: Map<String, Int> = emptyMap(),
    val species: List<String> = listOf("special.sprinklepuff", "nature.common", "candy.common"),
    val selectedSpecies: String = "special.sprinklepuff",
    val trails: List<String> = listOf("sakura"),
    val selectedTrail: String = "sakura",
    val boards: List<String> = listOf("petal"),
    val selectedBoard: String = "petal",
    val giftDate: String = "",
    val missionsDate: String = "",
    val missions: List<DailyMission> = emptyList(),
    val leaderboards: List<LeaderboardEntry> = emptyList(),
    val seasonClaimed: String = "",
    val achievements: Map<String, Int> = emptyMap(),
    val daysPlayed: List<String> = emptyList(),
    val timeOfDay: String = "day",
    val controlMode: String = "drag",
    val timePlayed: Int = 0,
    val totalCoins: Int = 0,
    val totalDistance: Int = 0,
    val visitedRealms: List<Int> = listOf(0),
    val milestones: Map<Int, Boolean> = emptyMap(),
    val pendingEggs: List<String> = emptyList(),
)

data class CompletionGroups(
    val rollos: Double,
    val variants: Double,
    val specials: Double,
    val trails: Double,
    val realms: Double,
    val achievements: Double,
)

data class CompletionCounts(
    val rollos: Int,
    val rollosTotal: Int,
    val variants: Int,
    val specials: Int,
    val specialsTotal: Int,
    val trails: Int,
    val trailsTotal: Int,
    val realms: Int,
    val realmsTotal: Int,
    val tiers: Int,
    val tiersTotal: Int,
)

data class CompletionInfo(
    val pct: Int,
    val groups: CompletionGroups,
    val counts: CompletionCounts,
)

data class PlinkoResult(
    val id: String,
    val name: String,
    val isNew: Boolean,
)

data class MilestoneDef(
    val at: Int,
    val reward: RewardBundle,
    val label: String,
)
