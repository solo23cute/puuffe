package com.rollorush.game.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object HollowUniverse {

    /* ── palette helper ── */

    private fun toHsl(hex: String): Triple<Double, Double, Double> {
        val n = hex.removePrefix("#").toInt(16)
        val r = ((n shr 16) and 255) / 255.0
        val g = ((n shr 8) and 255) / 255.0
        val b = (n and 255) / 255.0
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) / 2.0
        val d = mx - mn
        var h = 0.0
        var s = 0.0
        if (d > 0.0001) {
            s = if (l > 0.5) d / (2.0 - mx - mn) else d / (mx + mn)
            h = when (mx) {
                r -> ((g - b) / d + (if (g < b) 6.0 else 0.0)) / 6.0
                g -> ((b - r) / d + 2.0) / 6.0
                else -> ((r - g) / d + 4.0) / 6.0
            }
        }
        return Triple(h, s, l)
    }

    private fun hue2rgb(p: Double, q: Double, t: Double): Double {
        var tt = t
        if (tt < 0.0) tt += 1.0
        if (tt > 1.0) tt -= 1.0
        if (tt < 1.0 / 6.0) return p + (q - p) * 6.0 * tt
        if (tt < 1.0 / 2.0) return q
        if (tt < 2.0 / 3.0) return p + (q - p) * (2.0 / 3.0 - tt) * 6.0
        return p
    }

    private fun hslToHex(h: Double, s: Double, l: Double): String {
        val nr: Double
        val ng: Double
        val nb: Double
        if (s > 0.0) {
            val q = if (l < 0.5) l * (1.0 + s) else l + s - l * s
            val p = 2.0 * l - q
            nr = hue2rgb(p, q, h + 1.0 / 3.0)
            ng = hue2rgb(p, q, h)
            nb = hue2rgb(p, q, h - 1.0 / 3.0)
        } else {
            nr = l; ng = l; nb = l
        }
        fun toHex(v: Double) = max(0, min(255, (v * 255.0).roundToInt())).toString(16).padStart(2, '0')
        return "#${toHex(nr)}${toHex(ng)}${toHex(nb)}"
    }

    fun vivid(hex: String, sat: Double = 0.08, dark: Double = 0.06): String {
        val (h, s, l) = toHsl(hex)
        val ns = min(1.0, s + sat)
        val nl = if (l >= 0.985 || l < 0.2) l else l - dark
        return hslToHex(h, ns, nl)
    }

    fun hslHex(hex: String, dh: Double = 0.0, ds: Double = 0.0, dl: Double = 0.0): String {
        val (h, s, l) = toHsl(hex)
        val nh = (h + dh + 1.0) % 1.0
        val ns = max(0.0, min(1.0, s + ds))
        val nl = max(0.04, min(0.98, l + dl))
        return hslToHex(nh, ns, nl)
    }

    /* ── 25 puffle types ── */

    val TYPES: List<PuffleType> = listOf(
        PuffleType("candy", "Candy Puffle", "Sugar", "petal", "Coin Burst",
            "A walking sweet shop. Smells of strawberry fizz.",
            PufflePalette("#ffd9ea", "#ff6fae", "#ffa8d0", "#fff5fb", "#ff5f97", "#c93f78", "#ffd36e", "#ffb3d9")),
        PuffleType("radioactive", "Radioactive Puffle", "Toxin", "leaf", "Toxic Nova",
            "Glows gently. Do not lick. It has strong opinions about licking.",
            PufflePalette("#e6ffb0", "#7ce02a", "#b6f45c", "#f6ffe0", "#ffb03c", "#4f8f1a", "#c6ff4a", "#b6ff6a")),
        PuffleType("crystal", "Crystal Puffle", "Prism", "crown", "Crystal Vision",
            "Chimes when the light hits its crown.",
            PufflePalette("#eaf6ff", "#6fd0ff", "#a8e6ff", "#ffffff", "#ffa3d0", "#2f8fc4", "#c6a8ff", "#9fe4ff")),
        PuffleType("shadow", "Shadow Puffle", "Umbra", "crescent", "Speed Dash",
            "Steps between one heartbeat and the next.",
            PufflePalette("#6f5a9c", "#241a45", "#6a55a8", "#2a1d4d", "#ff7fb0", "#ffd6a8", "#9d7bff", "#8a6ad6")),
        PuffleType("celestial", "Celestial Puffle", "Star", "halo", "Celestial Flight",
            "Carries a little of every sky it has crossed.",
            PufflePalette("#fffbe0", "#ffd15c", "#ffe9a0", "#fffdf0", "#ff9f6a", "#c98a12", "#fff3a8", "#ffe066")),
        PuffleType("nature", "Nature Puffle", "Bloom", "leaf", "Air Glide",
            "Flowers open when it laughs.",
            PufflePalette("#eaffc9", "#63d24a", "#a8ee7c", "#fbfff0", "#ff9fc4", "#3f8f3a", "#9dff7a", "#bfff92")),
        PuffleType("frost", "Frost Puffle", "Ice", "ice", "Frost Shield",
            "Leaves tiny snowprints on warm afternoons.",
            PufflePalette("#eefcff", "#8fdcff", "#c4f0ff", "#ffffff", "#ffb8e4", "#3f8fc4", "#a8f0ff", "#c8f4ff")),
        PuffleType("lava", "Lava Puffle", "Ember", "star", "Magma Dash",
            "Lava lamps are its lullabies.",
            PufflePalette("#ffe0a8", "#ff6a3c", "#ffa06a", "#ffe9c9", "#ff4f7a", "#a8341a", "#ffd36e", "#ff8a4a")),
        PuffleType("lightning", "Lightning Puffle", "Spark", "star", "Lightning Warp",
            "Static clings to its fluff on dry days.",
            PufflePalette("#fffbd0", "#ffd02a", "#ffe86a", "#fffdf0", "#ff7fd0", "#a86a12", "#fff3a8", "#ffe066")),
        PuffleType("ocean", "Ocean Puffle", "Tide", "leaf", "Air Glide",
            "Smells of salt and naps on warm rocks.",
            PufflePalette("#d8f6ff", "#3fa8e0", "#8fd8f0", "#f4feff", "#ffa8c4", "#1f6fa8", "#c6f6ff", "#8fe8ff")),
        PuffleType("time", "Time Puffle", "Chronos", "halo", "Celestial Flight",
            "Always early. Always late. Never on time.",
            PufflePalette("#f0e8ff", "#7a6ab0", "#c6b8e8", "#fbf8ff", "#ffb3d9", "#5a4a8a", "#e0d6ff", "#c6b8e8")),
        PuffleType("cosmic", "Cosmic Puffle", "Cosmos", "crescent", "Star Storm",
            "Keeps a tiny galaxy in its belly fluff.",
            PufflePalette("#b0a8ff", "#2a2a6a", "#8f8fe0", "#2f2f66", "#ffb3f0", "#e0d6ff", "#fff0ff", "#a8a8ff")),
        PuffleType("dream", "Dream Puffle", "Slumber", "crescent", "Star Storm",
            "Half awake, half made of clouds.",
            PufflePalette("#f3e8ff", "#b48cff", "#d8c0ff", "#fdf6ff", "#ffa8da", "#7a52c9", "#ffd6ff", "#dfc4ff")),
        PuffleType("neon", "Neon Puffle", "Spark", "prime", "Lightning Warp",
            "Buzzes at a frequency only parties understand.",
            PufflePalette("#d9fff6", "#2ff0c8", "#8cffe8", "#f2fffd", "#ff5fb0", "#1f9f8c", "#ff6fd8", "#5fffd0")),
        PuffleType("galaxy", "Galaxy Puffle", "Cosmos", "star", "Magnet Aura",
            "A pocket of night sky with a heartbeat.",
            PufflePalette("#8f7ae6", "#2e2160", "#9b82ec", "#342058", "#ff8fd6", "#c9a8ff", "#ffd6ff", "#9a7bff")),
        PuffleType("spirit", "Spirit Puffle", "Soul", "halo", "Double Jump",
            "Guards the gateways between hollows.",
            PufflePalette("#ffffff", "#c8b6ff", "#e4d8ff", "#ffffff", "#ffb3d9", "#7a5fd6", "#d9c6ff", "#cbb6ff")),
        PuffleType("cyber", "Cyber Puffle", "Circuit", "prime", "Speed Dash",
            "Runs on bubblegum and bandwidth.",
            PufflePalette("#dff2ff", "#5f8fd6", "#9fc4f0", "#f4f9ff", "#ff7fd0", "#2f5fc4", "#6ff0ff", "#8fc8ff")),
        PuffleType("ancient", "Ancient Puffle", "Rune", "antler", "Hollow Shield",
            "Older than the first gate, younger than the first joke.",
            PufflePalette("#ffeccb", "#c98a52", "#e8c08a", "#fff8ec", "#ff9a8a", "#7a4a2a", "#5fe6cf", "#ffd9a8")),
        PuffleType("royal", "Royal Puffle", "Crown", "crown", "Magnet Aura",
            "Expects a red carpet. Accepts a golden path.",
            PufflePalette("#fff2c9", "#b06ae0", "#e0b0ff", "#fff8ff", "#ff7fbf", "#6a2fa0", "#ffd36e", "#d8a8ff")),
        PuffleType("redkin", "Redkin", "Harvest", "leaf", "Coin Burst",
            "Half pumpkin, half radish, all heart. Rolls like a dream.",
            PufflePalette("#ff9a5a", "#d83a22", "#ffb284", "#fff2dc", "#ff6f8f", "#9a2a10", "#ffd36e", "#ffb284")),
        PuffleType("shark", "Smallfin", "Tide", "fin", "Magnet Aura",
            "Small but fierce. Smells of salt and ambition.",
            PufflePalette("#b0d8ff", "#3a8fd6", "#8fc4f0", "#e8f4ff", "#ff8fc4", "#1f6fa8", "#8ff0ff", "#6fc8ff")),
        PuffleType("pigeon", "Pigeon", "Wind", "wing", "Air Glide",
            "Coos at the moon. Navigates by instinct and breadcrumbs.",
            PufflePalette("#d8d0c8", "#8a8078", "#c0b8b0", "#f0ece8", "#ff9fc4", "#4a4038", "#c8c0b8", "#b0a8a0")),
        PuffleType("dog", "Barkin", "Loyalty", "collar", "Frost Shield",
            "Loyal to the bone. Fetches stars, crystals, and compliments.",
            PufflePalette("#d4a87a", "#8a6038", "#c49868", "#f0e4d4", "#ff8fc4", "#5a3818", "#ffd36e", "#e0b888")),
        PuffleType("unicorn", "Dreaming", "Dream", "horn", "Celestial Flight",
            "Half awake, half made of rainbows and wishes.",
            PufflePalette("#ffc8e8", "#d888ff", "#e8b0ff", "#fff0fa", "#ff9fd4", "#8a4fc4", "#ffd6ff", "#e8c0ff")),
        PuffleType("skull", "Sugar Skull", "Spirit", "skull", "Toxic Nova",
            "Sweet to the bone. Celebrates every day like it is the last.",
            PufflePalette("#ffffff", "#ff8fc2", "#ffc8e0", "#ffffff", "#ff4f8f", "#c93f78", "#ffffff", "#ffb3d9")),
    )

    val TYPE_BY_ID: Map<String, PuffleType> = TYPES.associateBy { it.id }

    val TYPE_ELEMENT: Map<String, String> = mapOf(
        "candy" to "candy", "radioactive" to "toxic", "crystal" to "crystal", "shadow" to "dark",
        "celestial" to "celestial", "nature" to "nature", "frost" to "frost", "lava" to "lava",
        "dream" to "dream", "neon" to "electric", "galaxy" to "cosmic", "spirit" to "spirit",
        "cyber" to "cyber", "ancient" to "time", "royal" to "light", "lightning" to "electric",
        "ocean" to "water", "time" to "time", "cosmic" to "cosmic",
        "shark" to "water", "pigeon" to "wind", "dog" to "light", "unicorn" to "dream",
        "skull" to "spirit", "redkin" to "nature",
    )

    fun elementOfType(typeId: String): String = TYPE_ELEMENT[typeId] ?: "candy"

    /* ── 13 rarities ── */

    val RARITIES: Map<String, RarityDef> = linkedMapOf(
        "common" to RarityDef("common", "Common", "#a8e0b0", "#4f8f5f", 0, 30.0, 1.0),
        "uncommon" to RarityDef("uncommon", "Uncommon", "#8fe0c8", "#2f8f77", 1, 22.0, 1.1),
        "rare" to RarityDef("rare", "Rare", "#8fd0ff", "#2f6fbf", 2, 16.0, 1.25),
        "epic" to RarityDef("epic", "Epic", "#c7a4ff", "#6a3fc0", 3, 11.0, 1.45),
        "legendary" to RarityDef("legendary", "Legendary", "#ffd36e", "#b8791a", 4, 7.0, 1.7),
        "mythic" to RarityDef("mythic", "Mythic", "#ff9ab8", "#b02f5c", 5, 4.5, 2.0),
        "ancient" to RarityDef("ancient", "Ancient", "#d6b98f", "#7d5a2a", 6, 3.0, 2.35),
        "divine" to RarityDef("divine", "Divine", "#fff2b8", "#b8912a", 7, 2.0, 2.75),
        "cosmic" to RarityDef("cosmic", "Cosmic", "#a8b8ff", "#3f4fc0", 8, 1.3, 3.2),
        "celestial" to RarityDef("celestial", "Celestial", "#c6fff6", "#2f9f9a", 9, 0.9, 3.7),
        "hollowborn" to RarityDef("hollowborn", "Hollowborn", "#bfa8ff", "#5b3b9c", 10, 0.5, 4.6),
        "eternal" to RarityDef("eternal", "Eternal", "#ffe6a8", "#a86fd6", 11, 0.24, 5.4),
        "creator" to RarityDef("creator", "Creator", "#ffffff", "#ff6fb0", 12, 0.08, 7.0),
    )

    val RARITY_KEYS: List<String> = RARITIES.keys.toList()

    /* ── shiny variants ── */

    val SHINIES: List<ShinyDef> = listOf(
        ShinyDef("shiny", "Shiny", 1.15, tintS = 0.12, tintL = 0.04, blurb = "Sparkles under any light."),
        ShinyDef("rainbow", "Rainbow", 1.3, hasTint = false, rainbow = true, blurb = "Every hair a different colour."),
        ShinyDef("crystal", "Crystal", 1.45, tintH = 0.02, tintS = 0.06, tintL = 0.1, blurb = "Fur like cut glass."),
        ShinyDef("neon", "Neon", 1.55, tintH = 0.1, tintS = 0.3, tintL = 0.1, blurb = "Glows at a frequency only parties understand."),
        ShinyDef("cosmic", "Cosmic", 1.7, tintH = 0.03, tintS = 0.18, tintL = -0.14, blurb = "Bottled starlight in every curl."),
        ShinyDef("celestial", "Celestial", 1.85, tintS = 0.1, tintL = 0.16, blurb = "Carries a halo of its own dawn."),
        ShinyDef("prism", "Prism", 2.0, tintH = 0.12, tintS = 0.2, tintL = 0.06, blurb = "Refracts into seven puffles."),
        ShinyDef("eternal", "Eternal", 2.3, tintS = 0.22, tintL = 0.12, blurb = "Will outlive the hollow itself."),
        ShinyDef("creator", "Creator", 2.8, tintS = 0.3, tintL = 0.18, blurb = "Signed by whoever wrote the stars."),
    )

    val SHINY_BY_ID: Map<String, ShinyDef> = SHINIES.associateBy { it.id }

    /* ── evolution ── */

    val STAGES: List<EvolutionStage> = listOf(
        EvolutionStage("baby", "Baby", 0.8f, 0.5f, 0),
        EvolutionStage("young", "Young", 0.9f, 0.7f, 120),
        EvolutionStage("adult", "Adult", 1.0f, 0.95f, 320),
        EvolutionStage("elder", "Elder", 1.08f, 1.2f, 700),
        EvolutionStage("legendary", "Legendary", 1.15f, 1.5f, 1200),
        EvolutionStage("divine", "Divine", 1.22f, 1.85f, 1900),
        EvolutionStage("cosmic", "Cosmic", 1.3f, 2.3f, 2800),
        EvolutionStage("eternal", "Eternal", 1.4f, 3.0f, 4000),
    )

    fun stageForXp(xp: Int = 0): EvolutionStage {
        var stage = STAGES[0]
        for (s in STAGES) if (xp >= s.xp) stage = s
        return stage
    }

    /* ── elements ── */

    val ELEMENTS: Map<String, ElementDef> = linkedMapOf(
        "candy" to ElementDef("candy", "Candy", "#ff8fc2", listOf("nature", "dream"), listOf("toxic", "lava")),
        "frost" to ElementDef("frost", "Frost", "#8fdcff", listOf("nature", "water"), listOf("lava", "crystal")),
        "lava" to ElementDef("lava", "Lava", "#ff6a3c", listOf("frost", "crystal"), listOf("water", "toxic")),
        "crystal" to ElementDef("crystal", "Crystal", "#8ff0ff", listOf("frost", "light"), listOf("lava", "time")),
        "toxic" to ElementDef("toxic", "Toxic", "#c6ff4a", listOf("candy", "nature"), listOf("light", "frost")),
        "nature" to ElementDef("nature", "Nature", "#63d24a", listOf("water", "spirit"), listOf("lava", "frost")),
        "water" to ElementDef("water", "Water", "#3fa8e0", listOf("lava", "dark"), listOf("electric", "frost")),
        "light" to ElementDef("light", "Light", "#fff3b0", listOf("dark", "spirit"), listOf("cosmic", "crystal")),
        "dark" to ElementDef("dark", "Darkness", "#6f5a9c", listOf("dream", "light"), listOf("light", "water")),
        "spirit" to ElementDef("spirit", "Spirit", "#c6ffd6", listOf("dark", "dream"), listOf("light", "cosmic")),
        "electric" to ElementDef("electric", "Electric", "#ffe86a", listOf("water", "cyber"), listOf("nature", "crystal")),
        "cosmic" to ElementDef("cosmic", "Cosmic", "#a89aff", listOf("light", "spirit"), listOf("time", "dark")),
        "dream" to ElementDef("dream", "Dream", "#e0d0ff", listOf("time", "spirit"), listOf("dark", "electric")),
        "time" to ElementDef("time", "Time", "#c6b8e8", listOf("cosmic", "crystal"), listOf("dream", "chaos")),
        "celestial" to ElementDef("celestial", "Celestial", "#fff0a8", listOf("dark", "toxic"), listOf("time", "cosmic")),
        "cyber" to ElementDef("cyber", "Circuit", "#8fc8ff", listOf("electric", "dream"), listOf("nature", "toxic")),
        "chaos" to ElementDef("chaos", "Chaos", "#ff7fd0", listOf("time", "cosmic"), listOf("celestial", "light")),
    )

    fun elementEdge(mine: String, theirs: String): Int {
        val a = ELEMENTS[mine] ?: return 0
        ELEMENTS[theirs] ?: return 0
        if (theirs in a.strong) return 1
        if (theirs in a.weak) return -1
        return 0
    }

    /* ── skills ── */

    val SKILLS: Map<String, SkillDef> = linkedMapOf(
        "Double Jump" to SkillDef("Double Jump", "⇈", "One extra hop in mid-air."),
        "Air Glide" to SkillDef("Air Glide", "☁", "Hold jump to float on fluff wings."),
        "Magnet Aura" to SkillDef("Magnet Aura", "⌾", "Collectibles lean toward you."),
        "Coin Burst" to SkillDef("Coin Burst", "✦", "Every candy star is worth extra."),
        "Speed Dash" to SkillDef("Speed Dash", "»", "Runs a little hotter than the rest."),
        "Crystal Vision" to SkillDef("Crystal Vision", "◈", "Crystals count double."),
        "Frost Shield" to SkillDef("Frost Shield", "❄", "Starts each run shielded."),
        "Toxic Nova" to SkillDef("Toxic Nova", "☢", "First hit is burned away."),
        "Star Storm" to SkillDef("Star Storm", "★", "Combo multiplier climbs faster."),
        "Celestial Flight" to SkillDef("Celestial Flight", "✧", "Glides over the first stretch."),
        "Rainbow Bounce" to SkillDef("Rainbow Bounce", "🌈", "Double tap to bounce and vacuum up nearby rewards."),
        "Sweet Attraction" to SkillDef("Sweet Attraction", "🍬", "Collectibles drift toward you all run long."),
    )

    /* ── 16 biomes ── */

    val BIOMES: List<BiomeDef> = listOf(
        BiomeDef("candy", "Candy Kingdom", "Bubble Gum Fields",
            "#7ee04e", "#6bd23f", "#c98a62", "#ff9ecf", "#e0709f", "#58d84a", "#3fbf3d", "#ff9ecf", "#ffd36e", "#ffd6ea", "#ffe0f0",
            listOf("Candy Storms", "Sparkle Rain"), "candyKing", "Bubblegum hills, chocolate rivers and more sugar than sense."),
        BiomeDef("radioactive", "Radioactive Wasteland", "Toxic Swamps",
            "#b6e84a", "#9fd83a", "#6a7a3a", "#8fae4a", "#5f7a2a", "#c6ff4a", "#8fbf2a", "#e0ff7a", "#c6ff4a", "#dfffc4", "#d2f0b0",
            listOf("Toxic Fog", "Meteor Showers"), "radioactiveTitan", "Glow-green swamps that hum at night."),
        BiomeDef("crystal", "Crystal Caverns", "Crystal Forests",
            "#7ef0d6", "#63e0c6", "#6a7ac0", "#8fa8e8", "#5f78c0", "#7ee8d8", "#5fc0b8", "#c6fff6", "#8ff0ff", "#d8f6ff", "#c6ecff",
            listOf("Crystal Blizzards", "Sparkle Rain"), "crystalDragon", "A forest that rings when the wind finds it."),
        BiomeDef("frost", "Frozen Tundra", "Frozen Lakes",
            "#dff6ff", "#c6ecff", "#9fb8d6", "#b0cbe8", "#8aa4c8", "#d8f4ff", "#a8d0e8", "#ffffff", "#a8f0ff", "#eaf8ff", "#d8eefc",
            listOf("Crystal Blizzards", "Aurora Nights"), "frostQueen", "Snow so still you can hear it settle."),
        BiomeDef("shadow", "Shadow Hollow", "Mushroom Jungles",
            "#8a6ad6", "#7458c0", "#4a3a72", "#6a55a0", "#493a72", "#9f8fe0", "#6a55a8", "#c6a8ff", "#9d7bff", "#b9a2ff", "#a48bd6",
            listOf("Celestial Storms", "Toxic Fog"), "shadowBeast", "Quiet, purple, and full of listening mushrooms."),
        BiomeDef("neon", "Neon Metropolis", "Rainbow Canyons",
            "#4ff0d0", "#3fd8c0", "#3f4a8a", "#5f6fd6", "#3f4fa0", "#5fffe0", "#2fc0b0", "#ff6fd8", "#6ff0ff", "#c6f6ff", "#a8e8ff",
            listOf("Rainbow Winds", "Sparkle Rain"), "neonPrince", "A city that never stops humming."),
        BiomeDef("dream", "Dream Meadows", "Cotton Candy Mountains",
            "#dff0ff", "#cbe4ff", "#b0a8d6", "#c6b8f0", "#9a8ac6", "#d6e8ff", "#a8c0ee", "#ffc6ea", "#e0d0ff", "#ffe0f4", "#f0e6ff",
            listOf("Aurora Nights", "Rainbow Winds"), "dreamEater", "Where naps go when they grow up."),
        BiomeDef("spirit", "Spirit Forest", "Star Gardens",
            "#b0f0c0", "#98e0ac", "#7aa88a", "#9fc6b0", "#7aa08c", "#c6ffd6", "#8fd0a0", "#e0fff0", "#c6fff6", "#e6fff4", "#d0f6e6",
            listOf("Toxic Fog", "Aurora Nights"), "spiritKeeper", "Lanterns that light themselves for visitors."),
        BiomeDef("sky", "Sky Kingdom", "Floating Islands",
            "#dff6ff", "#c6ecff", "#a8c6e8", "#c6d8f0", "#9fb2d6", "#e0f4ff", "#b0d4ea", "#ffffff", "#c6f6ff", "#eaf8ff", "#e0f2ff",
            listOf("Rainbow Rain", "Aurora Nights"), "skyWarden", "Islands stacked all the way to the clouds."),
        BiomeDef("ocean", "Ocean Depths", "Crystal Valleys",
            "#8ff0e0", "#6fd8c8", "#2f6f8a", "#3f8fa8", "#266a80", "#8ff0e0", "#4fbfb0", "#d8fffa", "#8ff0ff", "#bff0ff", "#a8e0f0",
            listOf("Sparkle Storms", "Crystal Blizzards"), "tideQueen", "Sunlight in stripes, whales in the distance."),
        BiomeDef("volcano", "Volcano Core", "Magma Fields",
            "#ffb07a", "#ff9050", "#8a3a2a", "#a84a2a", "#6f2a1a", "#ffb07a", "#d06a3a", "#ffd36e", "#ff8a4a", "#ffd0a8", "#ffb890",
            listOf("Meteor Showers", "Toxic Fog"), "coreTitan", "Even the rocks are warm to the touch."),
        BiomeDef("temple", "Celestial Temple", "Celestial Clouds",
            "#fff2c9", "#ffe6a8", "#c6a870", "#e0d0a8", "#b8a880", "#fff6d0", "#d8c690", "#fff8e0", "#fff0a8", "#fff8e6", "#fff2d8",
            listOf("Celestial Storms", "Aurora Nights"), "templeGuardian", "Bells that ring without wind."),
        BiomeDef("galaxy", "Galaxy Frontier", "Galaxy Gardens",
            "#a89aff", "#8f7ae6", "#3f3a8a", "#5f52a8", "#3a2f7a", "#c6b8ff", "#8f7ae6", "#ffd6ff", "#c6d8ff", "#b0a8ff", "#a8a0e8",
            listOf("Cosmic Eclipses", "Meteor Showers"), "galaxySerpent", "The last quiet place before the rift.", "galaxyWarden"),
        BiomeDef("rift", "Time Rift", "Rainbow Cliffs",
            "#e0d8f0", "#cfc6e6", "#7a6a9a", "#9a8ac6", "#6a5a96", "#e8e0ff", "#b8a8e0", "#ffd6ff", "#e0d6ff", "#e6e0ff", "#d8d0f0",
            listOf("Time Distortions", "Celestial Storms"), "riftKeeper", "Yesterday is just up the path."),
        BiomeDef("creator", "Creator Realm", "Cotton Candy Mountains",
            "#ffffff", "#fff2ff", "#d8c0e8", "#f0e0ff", "#c6a8d8", "#ffffff", "#e0c8f0", "#ffe0ff", "#ffffff", "#fff8ff", "#fdf0ff",
            listOf("Celestial Storms", "Rainbow Rain"), "creatorPuffle", "Where the stars are signed before they fall.", "eternalLord"),
        BiomeDef("farland", "Farland Flora", "Alien Gardens",
            "#9a6ae8", "#7a4ad0", "#3a2a6a", "#5a4aa8", "#3a2a7a", "#c68aff", "#8a5ae0", "#ffd6ff", "#8ff0ff", "#b8a0ff", "#a890e8",
            listOf("Cosmic Eclipses", "Rainbow Rain"), "farlandGuardian", "Purple grass and pink alien trees on a world that is not ours."),
    )

    val WEATHERS: Map<String, WeatherDef> = linkedMapOf(
        "Sparkle Rain" to WeatherDef("Sparkle Rain", "#fff3b0", "#ffffff", 9f, 1.0f, "✦"),
        "Candy Storms" to WeatherDef("Candy Storms", "#ff9ecf", "#fff0f8", 13f, 1.3f, "🍬"),
        "Crystal Blizzards" to WeatherDef("Crystal Blizzards", "#d8f6ff", "#ffffff", 15f, 1.5f, "❄"),
        "Toxic Fog" to WeatherDef("Toxic Fog", "#c6ff7a", "#e0ffb0", 3f, 0.7f, "☣"),
        "Meteor Showers" to WeatherDef("Meteor Showers", "#ffb36a", "#ffe0a8", 18f, 1.1f, "☄"),
        "Rainbow Winds" to WeatherDef("Rainbow Winds", "#ffd6ff", "#a8fff0", 11f, 1.0f, "🌈"),
        "Aurora Nights" to WeatherDef("Aurora Nights", "#a8fff0", "#c6b0ff", 5f, 0.9f, "✧"),
        "Celestial Storms" to WeatherDef("Celestial Storms", "#fff0a8", "#ffffff", 16f, 1.4f, "★"),
        "Rainbow Rain" to WeatherDef("Rainbow Rain", "#ff9ecf", "#8ff0ff", 10f, 1.2f, "🌈"),
        "Sparkle Storms" to WeatherDef("Sparkle Storms", "#ffffff", "#ffe27a", 14f, 1.5f, "✦"),
        "Candy Snow" to WeatherDef("Candy Snow", "#ffd6ee", "#ffffff", 6f, 1.4f, "❅"),
        "Time Distortions" to WeatherDef("Time Distortions", "#d8c8ff", "#fff0ff", 4f, 0.8f, "⧗"),
        "Cosmic Eclipses" to WeatherDef("Cosmic Eclipses", "#3a2f6a", "#ffd6ff", 7f, 1.0f, "◑"),
    )

    val POWERUPS: Map<String, PowerUpDef> = linkedMapOf(
        "magnet" to PowerUpDef("magnet", "Coin Magnet", "#ff5f9e", "∩", 11f),
        "shield" to PowerUpDef("shield", "Star Shield", "#5ee8ff", "◈", 10f),
        "boost" to PowerUpDef("boost", "Galaxy Boost", "#ffd34a", "✦", 10f),
        "glide" to PowerUpDef("glide", "Celestial Flight", "#bfa8ff", "☁", 5f),
        "spring" to PowerUpDef("spring", "Jump Plum", "#8ff0a8", "⇧", 12f),
        "berry" to PowerUpDef("berry", "Boomberry", "#ff7f8f", "✹", 0f),
        "freeze" to PowerUpDef("freeze", "Freeze Time", "#8fd8ff", "❄", 4f),
        "dash" to PowerUpDef("dash", "Magma Dash", "#ff7a4a", "»", 6f),
        "radio" to PowerUpDef("radio", "Radio Burst", "#c6ff4a", "☢", 5f),
        "collector" to PowerUpDef("collector", "Crystal Collector", "#c6a8ff", "◈", 10f),
        "rainbowDash" to PowerUpDef("rainbowDash", "Rainbow Dash", "#ff8fc2", "🌈", 7f),
        "crystalBooster" to PowerUpDef("crystalBooster", "Crystal Booster", "#8ff0ff", "◈", 9f),
        "giant" to PowerUpDef("giant", "Giant Growth", "#8ff0a8", "⬆", 8f),
        "doubleRewards" to PowerUpDef("doubleRewards", "Double Rewards", "#ffd34a", "×2", 12f),
        "tripleXp" to PowerUpDef("tripleXp", "Triple XP", "#bfa8ff", "×3", 12f),
        "rocket" to PowerUpDef("rocket", "Rocket Launch", "#ff7a4a", "➤", 6f),
        "warp" to PowerUpDef("warp", "Galaxy Warp", "#a89aff", "✧", 8f),
        "luckyStar" to PowerUpDef("luckyStar", "Lucky Star", "#fff3a8", "★", 10f),
        "infiniteJump" to PowerUpDef("infiniteJump", "Infinite Jump", "#c6ffd6", "⇈", 9f),
        "invisible" to PowerUpDef("invisible", "Ghost Bloom", "#d8c8ff", "◌", 8f),
        "megaCoin" to PowerUpDef("megaCoin", "Mega Coin", "#ffd34a", "★", 10f),
    )

    val BOSSES: Map<String, BossDef> = linkedMapOf(
        "candyKing" to BossDef("candyKing", "Candy King", "#ff6fae", 60, "Rules the gumdrop court.", "candy", 2),
        "radioactiveTitan" to BossDef("radioactiveTitan", "Radioactive Titan", "#b6f45c", 70, "Glows in three colours.", "toxic", 2),
        "crystalDragon" to BossDef("crystalDragon", "Crystal Dragon", "#8ff0ff", 80, "Scales of frozen light.", "crystal", 3),
        "frostQueen" to BossDef("frostQueen", "Frost Queen", "#cfefff", 90, "Her breath writes winter.", "frost", 3),
        "shadowBeast" to BossDef("shadowBeast", "Shadow Beast", "#9d7bff", 100, "All teeth, no shadow.", "dark", 3),
        "neonPrince" to BossDef("neonPrince", "Neon Prince", "#5fffd0", 110, "Never sleeps, never dims.", "electric", 3),
        "galaxyWarden" to BossDef("galaxyWarden", "Galaxy Warden", "#a89aff", 120, "Keeps the stars in line.", "cosmic", 3),
        "dreamEater" to BossDef("dreamEater", "Dream Eater", "#e0d0ff", 130, "Eats nightmares for breakfast.", "dream", 3),
        "spiritKeeper" to BossDef("spiritKeeper", "Spirit Guardian", "#c6ffd6", 140, "Counts every soul that passes.", "spirit", 3),
        "eternalLord" to BossDef("eternalLord", "Eternal Hollow Lord", "#ffe6a8", 250, "The hollow itself, wearing a crown.", "chaos", 4),
        "skyWarden" to BossDef("skyWarden", "Sky Warden", "#dff6ff", 150, "Keeps the islands from drifting apart.", "light", 3),
        "tideQueen" to BossDef("tideQueen", "Tide Queen", "#3fa8e0", 160, "Her crown is a reef.", "water", 3),
        "coreTitan" to BossDef("coreTitan", "Magma Titan", "#ff6a3c", 175, "A mountain that learned to walk.", "lava", 3),
        "templeGuardian" to BossDef("templeGuardian", "Celestial Guardian", "#fff0a8", 190, "Has never once blinked.", "celestial", 4),
        "galaxySerpent" to BossDef("galaxySerpent", "Galaxy Serpent", "#a89aff", 210, "Swallows comets whole.", "cosmic", 4),
        "riftKeeper" to BossDef("riftKeeper", "Rift Keeper", "#d8c8ff", 230, "Guards every wrong turn you could take.", "time", 4),
        "creatorPuffle" to BossDef("creatorPuffle", "Creator Puffle", "#ffffff", 400, "Signed the first star and every one since.", "chaos", 5),
        "farlandGuardian" to BossDef("farlandGuardian", "Farland Guardian", "#9a6ae8", 300, "Keeper of the alien flora.", "cosmic", 3),
    )

    val CURRENCIES: List<CurrencyDef> = listOf(
        CurrencyDef("coins", "Candy Stars", "★", "#ffd34a"),
        CurrencyDef("blossoms", "Gems", "◈", "#ff9ecf"),
        CurrencyDef("keys", "Spirit Tokens", "❥", "#ffe27a"),
        CurrencyDef("shards", "Hollow Shards", "⟁", "#bfa8ff"),
        CurrencyDef("dust", "Rainbow Dust", "✧", "#a8fff0"),
        CurrencyDef("crystals", "Cosmic Crystals", "❖", "#8ff0ff"),
        CurrencyDef("fragments", "Eternal Fragments", "✷", "#ffd6ff"),
    )

    private data class SpecialSeed(
        val id: String,
        val name: String,
        val typeId: String,
        val pal: PufflePalette,
        val rarity: String,
        val blurb: String,
        val price: Int = 160,
        val currency: String = "blossoms",
        val rainbow: Boolean = false,
        val magnetised: Boolean = false,
        val skillOverride: String? = null,
        val accessoryOverride: String? = null,
        val starter: Boolean = false,
    )

    private val SPECIAL_SEEDS: List<SpecialSeed> = listOf(
        SpecialSeed(
            "special.sprinklepuff", "Sprinklepuff", "candy",
            PufflePalette("#fff0fb", "#ff9ed8", "#ffc6ea", "#fffafd", "#8fd8ff", "#3f9fe0", "#fff0a8", "#ffd6f6"),
            "mythic", "The first Sprite Puffle. Cotton candy fur, a rainbow frosting tuft and sprinkle-covered cheeks.",
            price = 0, currency = "coins", rainbow = true, magnetised = true,
            skillOverride = "Rainbow Bounce", accessoryOverride = "prime", starter = true,
        ),
        SpecialSeed("special.frogadier", "Frogadier Puffle", "nature",
            PufflePalette("#dfffbf", "#3fb03a", "#8fe06a", "#f4ffe0", "#ffb03c", "#2f7a2a", "#c6ff7a", "#8fff9a"),
            "legendary", "Lily-pad landings only."),
        SpecialSeed("special.candyskull", "Candy Skull Puffle", "candy",
            PufflePalette("#fff0f8", "#ff8fc2", "#ffc3dd", "#ffffff", "#ff4f8f", "#c93f78", "#ffffff", "#ffb3d9"),
            "epic", "Sweet to the bone."),
        SpecialSeed("special.raddragon", "Radioactive Dragon Puffle", "radioactive",
            PufflePalette("#e6ffb0", "#63d21a", "#b6f45c", "#f6ffe0", "#ffb03c", "#4f8f1a", "#c6ff4a", "#b6ff6a"),
            "mythic", "Breathes neon. Judges you."),
        SpecialSeed("special.cottoncandy", "Cotton Candy Puffle", "candy",
            PufflePalette("#ffe6f8", "#8fd8ff", "#ffc6ea", "#ffffff", "#ff9fd4", "#5b9fd6", "#ffd6ff", "#c6f0ff"),
            "rare", "Sticky in the best way."),
        SpecialSeed("special.marshmallow", "Marshmallow Puffle", "candy",
            PufflePalette("#ffffff", "#ffe6d6", "#fff2e6", "#ffffff", "#ffb8c4", "#c98a6a", "#fff3e0", "#fff2e6"),
            "uncommon", "Toast the edges. Please."),
        SpecialSeed("special.ghost", "Ghost Puffle", "spirit",
            PufflePalette("#f2fff8", "#c6e8ff", "#e0f4ff", "#ffffff", "#c6d8ff", "#6a8fd6", "#d8f6ff", "#dff4ff"),
            "epic", "Boos politely."),
        SpecialSeed("special.pumpkin", "Pumpkin Puffle", "magma",
            PufflePalette("#ffd9a8", "#ff8a2a", "#ffb36a", "#fff0d6", "#ff5f3c", "#8a3a1a", "#ffd36e", "#ffa34a"),
            "rare", "Smells of cinnamon and chaos."),
        SpecialSeed("special.zombie", "Zombie Puffle", "radioactive",
            PufflePalette("#d8e8b0", "#7a9a4a", "#a8c06a", "#e8f0d0", "#c68a8a", "#4f6a2a", "#b6d85c", "#a8c06a"),
            "epic", "Wants your brains. And a hug."),
        SpecialSeed("special.galaxyfox", "Galaxy Fox Puffle", "galaxy",
            PufflePalette("#a89aff", "#2a1a5f", "#8f7ae6", "#3a2470", "#ff8fd6", "#ffd6ff", "#ffd6ff", "#a89aff"),
            "legendary", "Curls around constellations."),
        SpecialSeed("special.crystaldeer", "Crystal Deer Puffle", "crystal",
            PufflePalette("#eaf6ff", "#8fdcff", "#c6ecff", "#ffffff", "#c6b0ff", "#4f8fc4", "#c6a8ff", "#b6e8ff"),
            "epic", "Antlers of frozen starlight."),
        SpecialSeed("special.starbunny", "Star Bunny Puffle", "celestial",
            PufflePalette("#fffbe0", "#ffd15c", "#ffe9a0", "#ffffff", "#ff9fd4", "#c98a12", "#fff3a8", "#ffe066"),
            "legendary", "Hops between stars."),
        SpecialSeed("special.shadowstep", "Shadow Step Puffle", "shadow",
            PufflePalette("#4a3a7a", "#1a1030", "#5a4a8a", "#2a1a4a", "#ff7fb0", "#ffd6a8", "#9d7bff", "#6a5ad6"),
            "epic", "Steps between heartbeats."),
        SpecialSeed("special.frostbite", "Frostbite Puffle", "frost",
            PufflePalette("#c0f0ff", "#40b0e0", "#90d8f0", "#ffffff", "#ffb8e4", "#2f7fc4", "#a8f0ff", "#c0e8ff"),
            "legendary", "Leaves snowprints on warm afternoons."),
        SpecialSeed("special.magmaborn", "Magma Born Puffle", "lava",
            PufflePalette("#ffe0a0", "#ff4a1c", "#ff8040", "#ffe0c0", "#ff4f7a", "#a82410", "#ffd36e", "#ff6a2a"),
            "mythic", "Lava lamps are its lullabies."),
        SpecialSeed("special.thunderclap", "Thunderclap Puffle", "lightning",
            PufflePalette("#fff8c0", "#e0c010", "#ffe040", "#fffdf0", "#ff7fd0", "#985a08", "#fff3a8", "#ffe040"),
            "epic", "Static clings to its fluff."),
        SpecialSeed("special.tidewalker", "Tidewalker Puffle", "ocean",
            PufflePalette("#a0e8ff", "#1a80c0", "#60c0e0", "#e0f8ff", "#ffa8c4", "#105f98", "#c6f6ff", "#80d8ff"),
            "rare", "Smells of salt and naps on warm rocks."),
        SpecialSeed("special.chronos", "Chronos Puffle", "time",
            PufflePalette("#e0d8f0", "#5a4a90", "#a898d0", "#f0ecff", "#ffb3d9", "#4a3a7a", "#e0d6ff", "#b0a0d8"),
            "legendary", "Always early. Always late."),
        SpecialSeed("special.stargazer", "Stargazer Puffle", "cosmic",
            PufflePalette("#9080e0", "#1a1a50", "#7060c0", "#202050", "#ffb3f0", "#c0b0ff", "#fff0ff", "#8070d0"),
            "mythic", "Keeps a tiny galaxy in its belly fluff."),
        SpecialSeed("special.slumber", "Slumber Puffle", "dream",
            PufflePalette("#e8d8ff", "#9060d0", "#c8a8f0", "#f8f0ff", "#ffa8da", "#6a42b9", "#ffd6ff", "#d0b8ff"),
            "epic", "Half awake, half made of clouds."),
        SpecialSeed("special.neonpulse", "Neon Pulse Puffle", "neon",
            PufflePalette("#c0fff0", "#10d0a0", "#60ffe0", "#e8fffc", "#ff5fb0", "#108f7c", "#ff6fd8", "#40ffc0"),
            "rare", "Buzzes at a frequency only parties understand."),
        SpecialSeed("special.circuit", "Circuit Puffle", "cyber",
            PufflePalette("#c0e0ff", "#3060b0", "#80b0e0", "#e8f4ff", "#ff7fd0", "#204fa0", "#6ff0ff", "#70a8e0"),
            "epic", "Runs on bubblegum and bandwidth."),
        SpecialSeed("special.runekeeper", "Runekeeper Puffle", "ancient",
            PufflePalette("#ffe0b0", "#a06030", "#d09060", "#fff4e0", "#ff9a8a", "#6a3a1a", "#5fe6cf", "#e0b080"),
            "legendary", "Older than the first gate."),
        SpecialSeed("special.monarch", "Monarch Puffle", "royal",
            PufflePalette("#fff0c0", "#9040c0", "#d080e0", "#fff4ff", "#ff7fbf", "#5a2090", "#ffd36e", "#c090d8"),
            "mythic", "Expects a red carpet."),
        SpecialSeed("special.fintastic", "Fintastic Puffle", "shark",
            PufflePalette("#80c8ff", "#1a6fa8", "#50a0d0", "#d8e8ff", "#ff8fc4", "#105f98", "#8ff0ff", "#40a0d8"),
            "epic", "Small but fierce."),
        SpecialSeed("special.skydive", "Skydive Puffle", "pigeon",
            PufflePalette("#b0a8a0", "#5a5048", "#908880", "#d8d4d0", "#ff9fc4", "#3a3028", "#c8c0b8", "#a09890"),
            "rare", "Coos at the moon."),
        SpecialSeed("special.goodboy", "Good Boy Puffle", "dog",
            PufflePalette("#c09060", "#6a4020", "#a07040", "#e0d0c0", "#ff8fc4", "#4a2810", "#ffd36e", "#b08050"),
            "legendary", "Loyal to the bone."),
        SpecialSeed("special.rainbowdash", "Glitter Dreaming", "unicorn",
            PufflePalette("#ffb0d8", "#c060e0", "#e090f0", "#fff0fa", "#ff9fd4", "#7a3fc4", "#ffd6ff", "#d880e8"),
            "mythic", "Half awake, half made of rainbows."),
        SpecialSeed("special.boneday", "Bone Day Puffle", "skull",
            PufflePalette("#f0e0f0", "#d060a0", "#e090c0", "#ffffff", "#ff4f8f", "#b93f68", "#ffffff", "#e8a0c8"),
            "epic", "Sweet to the bone."),
        SpecialSeed("special.electricalpigeon", "Electrical Pigeon", "pigeon",
            PufflePalette("#fff8a8", "#e0c010", "#ffe860", "#fffdf0", "#ff7fd0", "#8a6a08", "#fff3a8", "#ffe040"),
            "epic", "Static in every feather."),
        SpecialSeed("special.plasma", "Plasma Variant", "neon",
            PufflePalette("#ff9ae8", "#a02fd0", "#e070ff", "#ffe8ff", "#5fffe0", "#7a1fa8", "#ffd6ff", "#d060ff"),
            "mythic", "Crackles with borrowed starlight."),
        SpecialSeed("special.snowglobe", "Snow Globe Melton", "frost",
            PufflePalette("#eaffff", "#8fd8f0", "#c6f0ff", "#ffffff", "#ffb3d9", "#3f8fc4", "#d8f6ff", "#b0ecff"),
            "legendary", "Shake gently for snowfall."),
        SpecialSeed("special.radioactivechicken", "Radioactive Chicken", "pigeon",
            PufflePalette("#e6ffb0", "#63d21a", "#b6f45c", "#f6ffe0", "#ffb03c", "#4f8f1a", "#c6ff4a", "#b6ff6a"),
            "mythic", "Clucks in three colours."),
        SpecialSeed("special.neonskull", "Neon Sugar Skull", "skull",
            PufflePalette("#ffe0f8", "#ff3fa0", "#ff90d0", "#ffffff", "#5fffe0", "#c01f78", "#5fffe0", "#ff70c8"),
            "legendary", "Lights up the whole ofrenda."),
    )

    private val RARITY_PREFIX = mapOf(
        "common" to "", "uncommon" to "", "rare" to "", "epic" to "",
        "legendary" to "Grand", "mythic" to "Mythic", "ancient" to "Ancient",
        "divine" to "Divine", "cosmic" to "Cosmic", "celestial" to "Celestial",
        "hollowborn" to "Hollowborn", "eternal" to "Eternal", "creator" to "Prime",
    )

    private fun hashString(str: String): Long {
        var h = 2166136261L
        for (ch in str) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }

    fun puffleId(typeId: String, rarity: String, shiny: String = ""): String =
        if (shiny.isNotEmpty()) "$typeId.$rarity.$shiny" else "$typeId.$rarity"

    private val cache = HashMap<String, PuffleSpecies>()

    private fun finish(
        pal: PufflePalette,
        id: String,
        name: String,
        rarity: String,
        type: String,
        shiny: String,
        skill: String,
        accessory: String,
        blurb: String,
        price: Int,
        currency: String,
        element: String,
        rainbow: Boolean,
        magnetised: Boolean,
        starter: Boolean,
        special: Boolean,
    ): PuffleSpecies {
        val r = RARITIES[rarity] ?: RARITIES["common"]!!
        return PuffleSpecies(
            id = id,
            name = name,
            rarity = rarity,
            type = type,
            shiny = shiny,
            skill = skill,
            accessory = accessory,
            blurb = blurb,
            price = price,
            currency = currency,
            element = element,
            rainbow = rainbow,
            magnetised = magnetised,
            starter = starter,
            special = special,
            bodyTop = vivid(pal.a),
            bodyBottom = vivid(pal.b),
            fluff = vivid(pal.fluff, sat = 0.1, dark = 0.05),
            belly = pal.belly,
            cheek = pal.cheek,
            iris = pal.iris,
            crystal = pal.crystal,
            aura = pal.aura,
            stats = PuffleStats(
                speed = 1.0 + r.mul * 0.02,
                luck = 1.0 + r.tier * 0.03,
                charm = 1.0 + r.tier * 0.05,
            ),
        )
    }

    fun getPuffle(id: String): PuffleSpecies {
        cache[id]?.let { return it }
        val sp = SPECIAL_SEEDS.firstOrNull { it.id == id }
        if (sp != null) {
            val baseType = TYPE_BY_ID[sp.typeId]
            val built = finish(
                pal = sp.pal,
                id = sp.id,
                name = sp.name,
                rarity = sp.rarity,
                type = sp.typeId,
                shiny = "",
                skill = sp.skillOverride ?: baseType?.skill ?: "Coin Burst",
                accessory = sp.accessoryOverride ?: baseType?.accessory ?: "star",
                blurb = sp.blurb,
                price = sp.price,
                currency = sp.currency,
                element = elementOfType(sp.typeId),
                rainbow = sp.rainbow,
                magnetised = sp.magnetised,
                starter = sp.starter,
                special = true,
            )
            cache[id] = built
            return built
        }

        val parts = id.split(".")
        val typeId = parts.getOrElse(0) { "candy" }
        val rarityKeyRaw = parts.getOrElse(1) { "common" }
        val shinyRaw = parts.getOrElse(2) { "" }
        val type = TYPE_BY_ID[typeId] ?: TYPES[0]
        val rarityKey = if (RARITIES.containsKey(rarityKeyRaw)) rarityKeyRaw else "common"
        val rarity = RARITIES[rarityKey]!!
        val shiny = if (shinyRaw.isNotEmpty()) SHINY_BY_ID[shinyRaw] else null
        val seed = hashString(id)

        val tierShift = rarity.tier * 0.006
        var a = hslHex(type.pal.a, 0.0, min(0.2, tierShift * 3), 0.0)
        var b = hslHex(type.pal.b, 0.0, min(0.3, tierShift * 5), -min(0.1, tierShift * 2))
        var fluff = type.pal.fluff
        if (shiny != null && shiny.hasTint) {
            a = hslHex(a, shiny.tintH, shiny.tintS * 0.6, shiny.tintL * 0.5)
            b = hslHex(b, shiny.tintH, shiny.tintS, shiny.tintL)
            fluff = hslHex(fluff, shiny.tintH, shiny.tintS, shiny.tintL * 0.7)
        }
        val pal = type.pal.copy(a = a, b = b, fluff = fluff)

        val prefix = RARITY_PREFIX[rarityKey].orEmpty()
        val shinyPrefix = if (shiny != null) "${shiny.name.replace(" Shiny", "")} " else ""
        val prefixPart = if (prefix.isNotEmpty()) "$prefix " else ""
        val name = "$shinyPrefix$prefixPart${type.name}"

        val built = finish(
            pal = pal,
            id = id,
            name = name,
            rarity = rarityKey,
            type = type.id,
            shiny = shiny?.id.orEmpty(),
            skill = type.skill,
            accessory = type.accessory,
            blurb = shiny?.blurb ?: type.blurb,
            price = ((30 + rarity.tier * 45) * rarity.mul * (shiny?.mul ?: 1.0)).roundToInt(),
            currency = if (rarity.tier >= 4) "blossoms" else "coins",
            element = elementOfType(type.id),
            rainbow = (shiny?.rainbow == true) || (seed % 977L == 0L && rarity.tier > 9),
            magnetised = false,
            starter = false,
            special = false,
        )
        cache[id] = built
        return built
    }

    val SPECIALS: List<PuffleSpecies> by lazy { SPECIAL_SEEDS.map { getPuffle(it.id) } }

    val SPRINKLEPUFF: PuffleSpecies by lazy { getPuffle("special.sprinklepuff") }

    val SPECIES: List<PuffleSpecies> by lazy {
        buildList {
            for (t in TYPES) {
                for (r in RARITY_KEYS) add(getPuffle(puffleId(t.id, r)))
            }
            for (s in SHINIES) add(getPuffle(puffleId("celestial", "creator", s.id)))
            addAll(SPECIALS)
        }
    }

    fun getSpecies(id: String?): PuffleSpecies = if (id.isNullOrBlank()) SPECIES[0] else getPuffle(id)

    fun rollWild(realmIndex: Int = 0, luck: Double = 1.0, rng: Random = Random.Default): PuffleSpecies {
        val realm = BIOMES[realmIndex % BIOMES.size]
        val native = TYPES.filter { it.id.contains(realm.id.take(3)) }
        val type = if (native.isNotEmpty() && rng.nextDouble() < 0.55) {
            native[rng.nextInt(native.size)]
        } else {
            TYPES[rng.nextInt(TYPES.size)]
        }
        val total = RARITY_KEYS.sumOf { RARITIES[it]!!.weight }
        var roll = rng.nextDouble() * total / max(0.5, luck)
        var rarity = "common"
        for (k in RARITY_KEYS) {
            val w = RARITIES[k]!!.weight
            if (roll < w) {
                rarity = k
                break
            }
            roll -= w
        }
        val shiny = if (rng.nextDouble() < 0.02 * luck) SHINIES[rng.nextInt(SHINIES.size)].id else ""
        return getPuffle(puffleId(type.id, rarity, shiny))
    }
}
