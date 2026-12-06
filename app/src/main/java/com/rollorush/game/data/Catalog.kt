package com.rollorush.game.data

import java.time.LocalDate

object Catalog {

    val TRAILS: List<TrailDef> = listOf(
        TrailDef("sakura", "Sakura Drift", 0, "coins", listOf(0xff9ad5, 0xffd0e6, 0xff6fae)),
        TrailDef("sparkle", "Stardust", 200, "coins", listOf(0xffeaa3, 0xffffff, 0xffc23c)),
        TrailDef("smoke", "Hollow Smoke", 350, "coins", listOf(0xb9a8ff, 0x8f7ad6, 0xe0d6ff)),
        TrailDef("rainbow", "Rainbow Wish", 600, "coins", listOf(0xff6f8f, 0x7ef0a0, 0x7ec8ff, 0xffd36e)),
        TrailDef("starfall", "Starfall", 950, "coins", listOf(0x8fd8ff, 0xffffff, 0x6fb0ff)),
        TrailDef("confetti", "Confetti Trail", 300, "coins", listOf(0xff6f8f, 0xffd34a, 0x7ef0a0, 0x7ec8ff, 0xc6a8ff)),
        TrailDef("fire", "Fire Trail", 450, "coins", listOf(0xff4a1c, 0xff8a2a, 0xffd34a)),
        TrailDef("pinkfire", "Pink Fire Trail", 500, "coins", listOf(0xff6fae, 0xff9ecf, 0xffc0e0)),
        TrailDef("lightning", "Lightning Trail", 550, "coins", listOf(0xfff3a8, 0xffffff, 0xffe066)),
        TrailDef("cherryblossom", "Cherry Blossom Trail", 400, "coins", listOf(0xffb3d9, 0xffd0e6, 0xff9ad5)),
        TrailDef("bubble", "Bubble Trail", 350, "coins", listOf(0x8fd8ff, 0xc6f6ff, 0xffffff)),
        TrailDef("glitch", "Glitch Trail", 700, "coins", listOf(0xc6ff4a, 0xff6fd8, 0x6ff0ff, 0xffd34a)),
        TrailDef("aurora", "Aurora Trail", 800, "coins", listOf(0xa8fff0, 0xc6b0ff, 0xff9ecf, 0x8ff0ff)),
        TrailDef("frost", "Frost Trail", 450, "coins", listOf(0xd8f6ff, 0xffffff, 0xa8f0ff)),
        TrailDef("lava", "Lava Trail", 500, "coins", listOf(0xff6a3c, 0xffa06a, 0xffd34a)),
        TrailDef("shadow", "Shadow Trail", 600, "coins", listOf(0x6f5a9c, 0x9d7bff, 0xb9a8ff)),
        TrailDef("cosmic", "Cosmic Trail", 750, "coins", listOf(0xa89aff, 0xc6b8ff, 0xffd6ff)),
        TrailDef("neon", "Neon Trail", 650, "coins", listOf(0x2ff0c8, 0x5fffd0, 0x8cffe8)),
        TrailDef("golden", "Golden Trail", 900, "blossoms", listOf(0xffd34a, 0xffe6a8, 0xfff3b0)),
        TrailDef("crystal", "Crystal Trail", 850, "coins", listOf(0x8ff0ff, 0xc6a8ff, 0xffffff)),
        TrailDef("candy", "Candy Trail", 400, "coins", listOf(0xff9ecf, 0xffd36e, 0xff6fae)),
        TrailDef("nature", "Nature Trail", 400, "coins", listOf(0x63d24a, 0x9dff7a, 0xc6ffd6)),
        TrailDef("dream", "Dream Trail", 550, "coins", listOf(0xe0d0ff, 0xc6b8e8, 0xffd6ff)),
        TrailDef("ocean", "Ocean Trail", 500, "coins", listOf(0x3fa8e0, 0x8fd8f0, 0xc6f6ff)),
        TrailDef("time", "Time Trail", 700, "coins", listOf(0xc6b8e8, 0xd8c8ff, 0xe0d6ff)),
        TrailDef("spirit", "Spirit Trail", 600, "coins", listOf(0xc8b6ff, 0xe4d8ff, 0xffffff)),
    )

    val BOARDS: List<BoardDef> = listOf(
        BoardDef("petal", "Petal Board", 0, "coins", "#ffb3d4", "#ff5f9e", "#ffd0e6"),
        BoardDef("cloud", "Cloud Board", 500, "coins", "#e6f7ff", "#8fd0ff", "#ffffff"),
        BoardDef("crystal", "Crystal Board", 1200, "coins", "#dcc4ff", "#8f5fff", "#e8d8ff"),
        BoardDef("aurora", "Aurora Board", 2500, "coins", "#a8fff0", "#3fd0d6", "#c6fff6"),
    )

    val MISSION_POOL: List<MissionTemplate> = listOf(
        MissionTemplate("blossoms", "Collect {n} crystals", listOf(30, 45, 60), RewardBundle(coins = 70)),
        MissionTemplate("coins", "Grab {n} candy stars", listOf(35, 55, 75), RewardBundle(coins = 90)),
        MissionTemplate("distance", "Roll {n} m in one run", listOf(300, 450, 600), RewardBundle(blossoms = 2)),
        MissionTemplate("gates", "Clear {n} realm portals", listOf(2, 3, 5), RewardBundle(keys = 1)),
        MissionTemplate("board", "Ride a board {n} times", listOf(1, 2, 3), RewardBundle(coins = 60)),
        MissionTemplate("boss", "Fell {n} realm bosses", listOf(1, 2, 3), RewardBundle(shards = 2)),
        MissionTemplate("wild", "Befriend {n} wild puffles", listOf(1, 2, 3), RewardBundle(dust = 2)),
        MissionTemplate("pickups", "Gather {n} stars & crystals", listOf(70, 100, 140), RewardBundle(blossoms = 1)),
    )

    val ACHIEVEMENTS: List<AchievementDef> = listOf(
        AchievementDef("highscore", "High Score", "🏆", listOf(
            AchievementTier(500, "Beginner Roller"),
            AchievementTier(1500, "Rookie Roller"),
            AchievementTier(3000, "Skilled Roller"),
            AchievementTier(6000, "Super Roller"),
            AchievementTier(10000, "Rolling Champion"),
        )),
        AchievementDef("rollos", "Puffles Owned", "🐾", listOf(
            AchievementTier(5, "Collector"),
            AchievementTier(15, "Enthusiast"),
            AchievementTier(30, "Hoarder"),
            AchievementTier(60, "Master Collector"),
            AchievementTier(100, "Puffle Whisperer"),
        )),
        AchievementDef("variants", "Variants Owned", "✨", listOf(
            AchievementTier(3, "Shiny Spotter"),
            AchievementTier(10, "Variant Hunter"),
            AchievementTier(25, "Rainbow Chaser"),
            AchievementTier(50, "Prism Master"),
            AchievementTier(100, "Variant Legend"),
        )),
        AchievementDef("specials", "Special Variants Owned", "🌟", listOf(
            AchievementTier(1, "Special Seeker"),
            AchievementTier(3, "Rare Finder"),
            AchievementTier(6, "Elite Collector"),
            AchievementTier(10, "Mythic Hunter"),
            AchievementTier(15, "Special Master"),
        )),
        AchievementDef("coins", "Coins Collected", "🪙", listOf(
            AchievementTier(1000, "Penny Pincher"),
            AchievementTier(5000, "Coin Collector"),
            AchievementTier(15000, "Treasure Hunter"),
            AchievementTier(50000, "Wealthy Roller"),
            AchievementTier(100000, "Coin Master"),
        )),
        AchievementDef("days", "Days Played", "📅", listOf(
            AchievementTier(3, "Newcomer"),
            AchievementTier(7, "Regular"),
            AchievementTier(14, "Dedicated"),
            AchievementTier(30, "Veteran"),
            AchievementTier(60, "Legend"),
        )),
    )

    fun achievementTier(ach: AchievementDef, progress: Int): Int {
        var tier = -1
        for (i in ach.tiers.indices) {
            if (progress >= ach.tiers[i].target) tier = i else break
        }
        return tier
    }

    private fun hash(str: String): Long {
        var h = 2166136261L
        for (ch in str) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }

    fun missionDateKey(date: LocalDate = LocalDate.now()): String = date.toString()

    fun makeDailyMissions(dateKey: String = missionDateKey()): List<DailyMission> {
        val seed = hash(dateKey)
        val picks = MISSION_POOL.toMutableList()
        val chosen = mutableListOf<MissionTemplate>()
        for (i in 0 until 3) {
            if (picks.isEmpty()) break
            val idx = ((seed ushr (i * 5)) % picks.size.toLong()).toInt()
            chosen.add(picks.removeAt(idx))
        }
        return chosen.mapIndexed { i, m ->
            val target = m.targets[((seed ushr (i * 3)) % m.targets.size.toLong()).toInt()]
            DailyMission(
                id = "$dateKey-${m.type}",
                type = m.type,
                label = m.label.replace("{n}", target.toString()),
                target = target,
                progress = 0,
                done = false,
                rewardCoins = m.reward.coins,
                rewardBlossoms = m.reward.blossoms,
                rewardKeys = m.reward.keys,
                rewardShards = m.reward.shards,
                rewardDust = m.reward.dust,
            )
        }
    }

    fun getTrail(id: String?): TrailDef = TRAILS.firstOrNull { it.id == id } ?: TRAILS[0]
    fun getBoard(id: String?): BoardDef = BOARDS.firstOrNull { it.id == id } ?: BOARDS[0]

    val CURRENCY_NAME = mapOf(
        "coins" to "stars",
        "blossoms" to "crystals",
        "keys" to "tokens",
        "shards" to "shards",
        "dust" to "dust",
        "fragments" to "fragments",
    )

    fun priceLabel(price: Int, currency: String): String =
        if (price == 0) "Free" else "$price ${CURRENCY_NAME[currency] ?: currency}"
}
