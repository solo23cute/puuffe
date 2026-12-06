package com.rollorush.game.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

class SaveRepository(context: Context) {

    private val prefs = context.getSharedPreferences("sprite_hollow_run_v2", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _state = MutableStateFlow(loadInitial())
    val state: StateFlow<SaveData> = _state.asStateFlow()

    val current: SaveData get() = _state.value

    init {
        ensureDaily()
    }

    private fun loadInitial(): SaveData {
        val raw = prefs.getString("save_json", null) ?: return SaveData()
        return try {
            val loaded = json.decodeFromString<SaveData>(raw)
            val validSpecies = loaded.species.filter { it.contains('.') }.ifEmpty { listOf("special.sprinklepuff") }
            val selected = if (loaded.selectedSpecies in validSpecies) loaded.selectedSpecies else validSpecies[0]
            val validTeam = loaded.team.filter { it in validSpecies }.take(5)
            val validEggs = loaded.pendingEggs.filter { it.contains('.') && it !in validSpecies }
            loaded.copy(species = validSpecies, selectedSpecies = selected, team = validTeam, pendingEggs = validEggs)
        } catch (_: Exception) {
            SaveData()
        }
    }

    private fun persist(data: SaveData) {
        _state.value = data
        prefs.edit().putString("save_json", json.encodeToString(data)).apply()
    }

    fun update(transform: (SaveData) -> SaveData) {
        persist(transform(_state.value))
    }

    fun ensureDaily() {
        val today = Catalog.missionDateKey()
        val d = _state.value
        if (d.missionsDate != today || d.missions.isEmpty()) {
            persist(d.copy(missionsDate = today, missions = Catalog.makeDailyMissions(today)))
        }
    }

    fun currencyAmount(currency: String, d: SaveData = _state.value): Int = when (currency) {
        "coins" -> d.coins
        "blossoms" -> d.blossoms
        "keys" -> d.keys
        "shards" -> d.shards
        "dust" -> d.dust
        "crystals" -> d.crystals
        "fragments" -> d.fragments
        else -> 0
    }

    fun canAfford(price: Int, currency: String): Boolean = currencyAmount(currency) >= price

    fun spend(price: Int, currency: String): Boolean {
        val d = _state.value
        if (currencyAmount(currency, d) < price) return false
        val next = when (currency) {
            "coins" -> d.copy(coins = d.coins - price)
            "blossoms" -> d.copy(blossoms = d.blossoms - price)
            "keys" -> d.copy(keys = d.keys - price)
            "shards" -> d.copy(shards = d.shards - price)
            "dust" -> d.copy(dust = d.dust - price)
            "crystals" -> d.copy(crystals = d.crystals - price)
            "fragments" -> d.copy(fragments = d.fragments - price)
            else -> return false
        }
        persist(next)
        return true
    }

    fun owns(kind: String, id: String, d: SaveData = _state.value): Boolean = when (kind) {
        "species" -> id in d.species
        "trail" -> id in d.trails
        else -> id in d.boards
    }

    fun buy(kind: String, id: String, price: Int, currency: String): Boolean {
        val d = _state.value
        if (owns(kind, id, d)) return false
        if (kind == "species" && id in d.pendingEggs) return false
        if (!spend(price, currency)) return false
        val afterSpend = _state.value
        val next = when (kind) {
            // Species unlocks enter pendingEggs so the player hatches them out in the Hatchery
            "species" -> afterSpend.copy(pendingEggs = afterSpend.pendingEggs + id)
            "trail" -> afterSpend.copy(trails = afterSpend.trails + id, selectedTrail = id)
            else -> afterSpend.copy(boards = afterSpend.boards + id, selectedBoard = id)
        }
        persist(next)
        return true
    }

    fun hatchSpecies(id: String, equip: Boolean = true): Boolean {
        val d = _state.value
        val idx = d.pendingEggs.indexOf(id)
        val nextEggs = if (idx >= 0) d.pendingEggs.toMutableList().apply { removeAt(idx) } else d.pendingEggs
        val isNew = id !in d.species
        val nextSpecies = if (isNew) d.species + id else d.species
        val nextSelected = if (equip) id else d.selectedSpecies
        persist(d.copy(pendingEggs = nextEggs, species = nextSpecies, selectedSpecies = nextSelected))
        return isNew
    }

    fun incubateEgg(rareOnly: Boolean): String? {
        val price = if (rareOnly) 8 else 120
        val currency = if (rareOnly) "blossoms" else "coins"
        if (!spend(price, currency)) return null
        val d = _state.value
        val pool = HollowUniverse.SPECIES.filter {
            it.id !in d.species && it.id !in d.pendingEggs && (!rareOnly || it.rarity != "common")
        }.ifEmpty {
            HollowUniverse.SPECIES.filter { it.id !in d.species && it.id !in d.pendingEggs }
        }.ifEmpty { HollowUniverse.SPECIES }
        val pick = pool[Random.nextInt(pool.size)]
        if (pick.id !in d.pendingEggs && pick.id !in d.species) {
            persist(d.copy(pendingEggs = d.pendingEggs + pick.id))
        }
        return pick.id
    }

    fun select(kind: String, id: String) {
        val d = _state.value
        if (!owns(kind, id, d)) return
        val next = when (kind) {
            "species" -> d.copy(selectedSpecies = id)
            "trail" -> d.copy(selectedTrail = id)
            else -> d.copy(selectedBoard = id)
        }
        persist(next)
    }

    fun grant(reward: RewardBundle) {
        val d = _state.value
        persist(
            d.copy(
                coins = d.coins + reward.coins,
                blossoms = d.blossoms + reward.blossoms,
                keys = d.keys + reward.keys,
                shards = d.shards + reward.shards,
                dust = d.dust + reward.dust,
                crystals = d.crystals + reward.crystals,
                fragments = d.fragments + reward.fragments,
            )
        )
    }

    fun catchPuffle(id: String): Boolean {
        val d = _state.value
        val isNew = id !in d.species && id !in d.pendingEggs
        val newWild = d.wild.toMutableMap().apply { put(id, (get(id) ?: 0) + 1) }
        val newEggs = if (isNew) d.pendingEggs + id else d.pendingEggs
        persist(d.copy(pendingEggs = newEggs, wild = newWild))
        return isNew
    }

    fun plinkoDrop(): PlinkoResult? {
        val specials = HollowUniverse.SPECIALS
        if (specials.isEmpty()) return null
        val d = _state.value
        val unowned = specials.filter { it.id !in d.species && it.id !in d.pendingEggs }
        val pool = unowned.ifEmpty { specials }
        val pick = pool[Random.nextInt(pool.size)]
        val isNew = pick.id !in d.species && pick.id !in d.pendingEggs
        if (isNew) {
            persist(d.copy(pendingEggs = d.pendingEggs + pick.id))
        }
        return PlinkoResult(id = pick.id, name = pick.name, isNew = isNew)
    }

    fun petXp(id: String): Int = _state.value.pets[id] ?: 0

    fun addPetXp(id: String, amount: Int): Int {
        if (amount <= 0) return petXp(id)
        val d = _state.value
        val updated = d.pets.toMutableMap()
        val nextXp = (updated[id] ?: 0) + amount
        updated[id] = nextXp
        persist(d.copy(pets = updated))
        return nextXp
    }

    fun toggleTeam(id: String): Boolean {
        val d = _state.value
        val nextTeam = d.team.toMutableList()
        if (id in nextTeam) {
            nextTeam.remove(id)
        } else if (nextTeam.size < 5) {
            nextTeam.add(id)
        } else {
            return false
        }
        persist(d.copy(team = nextTeam))
        return true
    }

    fun giftAvailable(d: SaveData = _state.value): Boolean = d.giftDate != Catalog.missionDateKey()

    fun claimGift(): RewardBundle? {
        val today = Catalog.missionDateKey()
        val d = _state.value
        if (d.giftDate == today) return null
        val season = currentSeason()
        val reward = RewardBundle(
            coins = 100,
            blossoms = 5 + (if (season != null) 3 else 0),
            keys = 1,
        )
        persist(d.copy(giftDate = today))
        grant(reward)
        return reward
    }

    fun seasonAvailable(d: SaveData = _state.value): Boolean {
        val season = currentSeason() ?: return false
        return d.seasonClaimed != season.id
    }

    fun claimSeason(): SeasonDef? {
        val season = currentSeason() ?: return null
        val d = _state.value
        if (d.seasonClaimed == season.id) return null
        persist(d.copy(seasonClaimed = season.id))
        grant(season.reward)
        return season
    }

    fun recordRun(species: String, distance: Int, score: Int, coins: Int, gates: Int) {
        val d = _state.value
        val entry = LeaderboardEntry(
            species = species,
            distance = distance,
            score = score,
            coins = coins,
            gates = gates,
            date = LocalDate.now().toString(),
        )
        val sorted = (d.leaderboards + entry)
            .sortedWith(compareByDescending<LeaderboardEntry> { it.distance }.thenByDescending { it.score })
            .take(10)
        persist(d.copy(leaderboards = sorted))
    }

    fun recordDayPlayed() {
        val today = Catalog.missionDateKey()
        val d = _state.value
        if (today !in d.daysPlayed) {
            persist(d.copy(daysPlayed = d.daysPlayed + today))
        }
    }

    fun achievementProgress(id: String, d: SaveData = _state.value): Int = when (id) {
        "highscore" -> max(d.bestScore, d.best)
        "rollos" -> ownedTypeIds(d).size
        "variants" -> d.species.count { it.contains('.') && !it.startsWith("special.") }
        "specials" -> d.species.count { it.startsWith("special.") }
        "coins" -> max(d.totalCoins, d.coins)
        "days" -> d.daysPlayed.size
        else -> 0
    }

    fun checkAchievements(): List<Pair<AchievementDef, String>> {
        val d = _state.value
        val map = d.achievements.toMutableMap()
        val completed = mutableListOf<Pair<AchievementDef, String>>()
        for (ach in Catalog.ACHIEVEMENTS) {
            val progress = achievementProgress(ach.id, d)
            val tier = Catalog.achievementTier(ach, progress)
            val prev = map[ach.id] ?: -1
            if (tier > prev) {
                map[ach.id] = tier
                for (t in (prev + 1)..tier) {
                    completed.add(ach to ach.tiers[t].label)
                }
            }
        }
        if (completed.isNotEmpty()) persist(d.copy(achievements = map))
        return completed
    }

    fun ownedTypeIds(d: SaveData = _state.value): List<String> {
        val ids = d.species
            .asSequence()
            .filter { !it.startsWith("special.") && it.contains('.') }
            .map { it.substringBefore('.') }
            .toSet()
        return ids.filter { id -> HollowUniverse.TYPES.any { it.id == id } }
    }

    fun completion(d: SaveData = _state.value): CompletionInfo {
        val typesTotal = HollowUniverse.TYPES.size
        val rollosOwned = ownedTypeIds(d).size
        val rollos = if (typesTotal > 0) rollosOwned.toDouble() / typesTotal else 0.0
        val variantsOwned = d.species.count { it.contains('.') && !it.startsWith("special.") }
        val variants = min(1.0, variantsOwned / 60.0)
        val specialsOwned = d.species.count { it.startsWith("special.") }
        val specialsTotal = HollowUniverse.SPECIALS.size
        val specials = if (specialsTotal > 0) specialsOwned.toDouble() / specialsTotal else 0.0
        val trailsTotal = Catalog.TRAILS.size
        val trails = if (trailsTotal > 0) d.trails.size.toDouble() / trailsTotal else 0.0
        val realmsTotal = HollowUniverse.BIOMES.size
        val realmsOwned = d.visitedRealms.size
        val realms = if (realmsTotal > 0) realmsOwned.toDouble() / realmsTotal else 0.0
        var tiers = 0
        for (ach in Catalog.ACHIEVEMENTS) {
            tiers += max(0, (d.achievements[ach.id] ?: -1) + 1)
        }
        val tiersTotal = Catalog.ACHIEVEMENTS.size * 5
        val achievements = if (tiersTotal > 0) tiers.toDouble() / tiersTotal else 0.0
        val pct = (((rollos + variants + specials + trails + realms + achievements) / 6.0) * 100.0).roundToInt()
        return CompletionInfo(
            pct = pct,
            groups = CompletionGroups(rollos, variants, specials, trails, realms, achievements),
            counts = CompletionCounts(
                rollos = rollosOwned,
                rollosTotal = typesTotal,
                variants = variantsOwned,
                specials = specialsOwned,
                specialsTotal = specialsTotal,
                trails = d.trails.size,
                trailsTotal = trailsTotal,
                realms = realmsOwned,
                realmsTotal = realmsTotal,
                tiers = tiers,
                tiersTotal = tiersTotal,
            ),
        )
    }

    fun checkMilestones(): List<MilestoneDef> {
        val d = _state.value
        val pct = completion(d).pct
        val table = listOf(
            MilestoneDef(10, RewardBundle(coins = 250), "10% Collection"),
            MilestoneDef(25, RewardBundle(coins = 600, blossoms = 5), "25% Collection"),
            MilestoneDef(50, RewardBundle(coins = 1200, blossoms = 12, keys = 1), "50% Collection"),
            MilestoneDef(75, RewardBundle(coins = 2500, blossoms = 25, keys = 2), "75% Collection"),
            MilestoneDef(100, RewardBundle(coins = 6000, blossoms = 60, keys = 5), "100% Collection"),
        )
        val earned = mutableListOf<MilestoneDef>()
        var next = d
        val flags = d.milestones.toMutableMap()
        for (m in table) {
            if (pct >= m.at && flags[m.at] != true) {
                flags[m.at] = true
                next = next.copy(
                    coins = next.coins + m.reward.coins,
                    totalCoins = next.totalCoins + m.reward.coins,
                    blossoms = next.blossoms + m.reward.blossoms,
                    keys = next.keys + m.reward.keys,
                    milestones = flags.toMap(),
                )
                earned.add(m)
            }
        }
        if (earned.isNotEmpty()) persist(next)
        return earned
    }

    fun visitRealm(index: Int) {
        val d = _state.value
        if (index !in d.visitedRealms) {
            persist(d.copy(visitedRealms = d.visitedRealms + index))
        }
    }

    fun setStartRealm(index: Int) {
        update { it.copy(startRealm = index.coerceIn(0, HollowUniverse.BIOMES.lastIndex)) }
    }

    fun setControl(mode: String): String {
        if (mode !in listOf("drag", "arrows", "tilt")) return _state.value.controlMode
        update { it.copy(controlMode = mode) }
        return mode
    }

    fun addPlayTime(seconds: Int) {
        if (seconds <= 0) return
        update { it.copy(timePlayed = it.timePlayed + seconds) }
    }

    fun cycleTimeOfDay(): String {
        val options = listOf("day", "sunset", "night")
        val cur = _state.value.timeOfDay
        val next = options[(options.indexOf(cur).coerceAtLeast(0) + 1) % options.size]
        update { it.copy(timeOfDay = next) }
        return next
    }

    fun missionProgress(type: String, amount: Int, maxMode: Boolean = false): List<DailyMission> {
        val d = _state.value
        val finished = mutableListOf<DailyMission>()
        var changed = false
        val updated = d.missions.map { m ->
            if (m.done || m.type != type) {
                m
            } else {
                val p = if (maxMode) max(m.progress, amount) else m.progress + amount
                val isDone = p >= m.target
                if (p != m.progress || isDone) changed = true
                val nm = m.copy(progress = p, done = isDone)
                if (isDone) finished.add(nm)
                nm
            }
        }
        if (changed) {
            persist(d.copy(missions = updated))
            for (m in finished) grant(m.rewardBundle())
        }
        return finished
    }

    companion object {
        fun currentSeason(): SeasonDef? {
            // JS getMonth() is 0-11; java.time Month.value is 1-12
            val jsMonth = LocalDate.now().monthValue - 1
            val seasons = listOf(
                SeasonDef("winter", "Winter Festival", listOf(11, 0, 1), "#cfe8ff", "#d8ecff", "#e8f4ff",
                    RewardBundle(coins = 200, blossoms = 10, keys = 1), "❄️"),
                SeasonDef("spring", "Spring Bloom", listOf(2, 3, 4), "#ffe0f4", "#f0e6ff", "#e8ffe0",
                    RewardBundle(coins = 200, blossoms = 10, keys = 1), "🌸"),
                SeasonDef("summer", "Summer Splash", listOf(5, 6, 7), "#bfe9ff", "#d0f0ff", "#e0ffe8",
                    RewardBundle(coins = 200, blossoms = 10, keys = 1), "☀️"),
                SeasonDef("autumn", "Autumn Harvest", listOf(8, 9, 10), "#ffe8d0", "#ffe0c0", "#ffe8c0",
                    RewardBundle(coins = 200, blossoms = 10, keys = 1), "🍂"),
            )
            return seasons.firstOrNull { jsMonth in it.months }
        }
    }
}
