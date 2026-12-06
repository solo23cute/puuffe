package com.rollorush.game.engine

import com.rollorush.game.data.BiomeDef
import com.rollorush.game.data.HollowUniverse
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class PathFrame(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val rx: Float,
    val rz: Float,
    val fx: Float,
    val fz: Float,
)

data class PropDecor(
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val hasTree: Boolean,
    val treeY: Float,
    val treeScale: Float,
    val leafAlt: Boolean,
)

enum class RunnerMixStyle(val label: String) {
    SUBWAY("Subway Rails"),
    MARIO("Mario Run"),
    TEMPLE("Temple Ruins"),
    SPACE_RUN("Space Run"),
    ROLLO("Rollo Rush"),
}

data class TrackPiece(
    val id: Int,
    val isCorner: Boolean,
    val s0: Float,
    val s1: Float,
    val len: Float,
    val mode: String, // "run", "zip", "cart", "water"
    val startX: Float,
    val startZ: Float,
    val yaw0: Float,
    val turn: Int, // -1 left, +1 right, 0 straight
    val centerX: Float = 0f,
    val centerZ: Float = 0f,
    val radius: Float = 5.4f,
    val altFloor: Boolean = false,
    val props: List<PropDecor> = emptyList(),
    val gapS0: Float = -1f,
    val gapS1: Float = -1f,
    val gapSafeLane: Int? = null, // null = full chasm gap, -1/0/1 = narrow single-lane bridge plank
    val style: RunnerMixStyle = RunnerMixStyle.ROLLO,
)

enum class PlatformKind { ELEVATED, STEP, MOVING, BRIDGE }

data class WorldPlatform(
    val kind: PlatformKind,
    val s0: Float,
    val s1: Float,
    val lane: Int?, // null = spans wide track, else -1, 0, 1
    val width: Float,
    val baseY: Float,
    var y: Float,
    val amp: Float = 0f,
    val phase: Float = 0f,
    val x0: Float,
    val z0: Float,
    val x1: Float,
    val z1: Float,
    val yaw: Float,
    val biomeIdx: Int,
    val style: RunnerMixStyle = RunnerMixStyle.ROLLO,
    val hasRamp: Boolean = false,
)

enum class PadKind { BOUNCE, BOOST }

data class WorldPad(
    val kind: PadKind,
    val s: Float,
    val lane: Int,
    val y: Float,
    val x: Float,
    val z: Float,
    val yaw: Float,
    var cooldown: Float = 0f,
    val style: RunnerMixStyle = RunnerMixStyle.ROLLO,
)

enum class ObstacleKind { HURDLE, BRANCH, BLOCK, PIT, FIRE, SPIKES, BOULDER }

data class WorldObstacle(
    val kind: ObstacleKind,
    val s: Float,
    val lane: Int?, // null = full width
    val width: Float,
    val height: Float,
    val x: Float,
    val z: Float,
    val yaw: Float,
    var cleared: Boolean = false,
    var spin: Float = 0f,
    val style: RunnerMixStyle = RunnerMixStyle.ROLLO,
)

enum class PickupKind { COIN, GEM, POWER }

data class WorldPickup(
    val kind: PickupKind,
    val powerKind: String,
    val s: Float,
    val lane: Int,
    val baseY: Float,
    var y: Float,
    var x: Float,
    var z: Float,
    val phase: Float,
    var taken: Boolean = false,
)

data class WorldGate(
    val s: Float,
    val x: Float,
    val z: Float,
    val yaw: Float,
    var passed: Boolean = false,
)

data class UpcomingTurn(
    val dir: Int,
    val dist: Float,
    val s: Float,
)

class WorldGenerator {

    companion object {
        const val LANE_W = 2.35f
        const val TRACK_HALF = 3.6f
        const val CORNER_R = 5.4f
        const val QUARTER = (PI / 2.0).toFloat()
        const val GEN_AHEAD = 220f
        const val KEEP_BEHIND = 34f

        private val POWER_KINDS = listOf(
            "magnet", "magnet", "magnet", "magnet",
            "shield", "shield", "shield", "shield",
            "boost", "boost", "doubleRewards", "doubleRewards",
            "rocket", "megaCoin", "spring", "rainbowDash",
            "glide", "freeze", "dash", "collector",
            "crystalBooster", "luckyStar", "tripleXp",
            "warp", "infiniteJump", "invisible",
        )
    }

    val pieces = mutableListOf<TrackPiece>()
    val platforms = mutableListOf<WorldPlatform>()
    val pads = mutableListOf<WorldPad>()
    val obstacles = mutableListOf<WorldObstacle>()
    val pickups = mutableListOf<WorldPickup>()
    val gates = mutableListOf<WorldGate>()

    var biomeIndex = 0
        private set
    var biome: BiomeDef = HollowUniverse.BIOMES[0]
        private set
    var activePatternName = "Subway Rails"
        private set

    private var total = 0f
    private var cursorX = 0f
    private var cursorZ = 0f
    private var yaw = 0f
    private var serial = 1
    private var nextPower = 180f
    private var nextGate = 340f
    private var nextSpecial = 290f
    private var specialIdx = 0
    private val specialCycle = listOf("zip", "cart", "water")
    private var straightsUntilCorner = 2
    private var nextTurnDir = 1
    private var styleCycle = RunnerMixStyle.entries.toList()
    private var styleCycleIdx = 0
    private var currentStyle = RunnerMixStyle.SUBWAY
    private var nextPatternSwitch = 65f
    private var rng = Random(System.nanoTime())

    init {
        setBiome(0)
        reset(0)
    }

    private fun fwdX(y: Float) = sin(y)
    private fun fwdZ(y: Float) = -cos(y)
    private fun rightX(y: Float) = cos(y)
    private fun rightZ(y: Float) = sin(y)
    private fun rand(a: Float, b: Float) = a + rng.nextFloat() * (b - a)

    fun setBiome(index: Int): BiomeDef {
        biomeIndex = ((index % HollowUniverse.BIOMES.size) + HollowUniverse.BIOMES.size) % HollowUniverse.BIOMES.size
        biome = HollowUniverse.BIOMES[biomeIndex]
        return biome
    }

    fun reset(startBiome: Int = biomeIndex) {
        // Fresh seed and shuffled runner mix order on every entry / level switch
        rng = Random(System.nanoTime() xor (startBiome.toLong() * 0x517CC1B727220A95L))
        setBiome(startBiome)

        pieces.clear()
        platforms.clear()
        pads.clear()
        obstacles.clear()
        pickups.clear()
        gates.clear()

        total = 0f
        cursorX = 0f
        cursorZ = 0f
        yaw = 0f
        serial = 1
        nextPower = rand(82f, 118f)
        nextGate = rand(320f, 380f)
        nextSpecial = rand(240f, 330f)
        specialIdx = rng.nextInt(specialCycle.size)
        straightsUntilCorner = 1 + rng.nextInt(2)
        nextTurnDir = if (rng.nextBoolean()) -1 else 1

        styleCycle = RunnerMixStyle.entries.shuffled(rng)
        styleCycleIdx = 0
        currentStyle = styleCycle[0]
        activePatternName = currentStyle.label
        nextPatternSwitch = rand(52f, 76f)

        // Opening stretch: clean landing zone + signature multi-runner showcase visible on Title & start
        addStraight(56f, safe = true, style = currentStyle)
        addOpeningShowcase(currentStyle)
        while (total < GEN_AHEAD) grow()
    }

    private fun addOpeningShowcase(style: RunnerMixStyle) {
        val lane = listOf(-1, 0, 1).random(rng)
        addPad(PadKind.BOOST, 18f, lane, 0.04f, style)
        for (i in 0 until 4) {
            addPickup(PickupKind.COIN, 21f + i * 2.1f, lane, 0.85f)
        }
        val platLane = listOf(-1, 0, 1).random(rng)
        val platKind = when (style) {
            RunnerMixStyle.SUBWAY -> PlatformKind.BRIDGE
            RunnerMixStyle.MARIO -> PlatformKind.STEP
            RunnerMixStyle.SPACE_RUN -> PlatformKind.MOVING
            else -> PlatformKind.ELEVATED
        }
        addPlatform(
            kind = platKind,
            s0 = 32f,
            s1 = 45.5f,
            lane = platLane,
            y = if (style == RunnerMixStyle.SUBWAY) 1.45f else 1.4f,
            amp = if (platKind == PlatformKind.MOVING) 0.35f else 0f,
            style = style,
            hasRamp = style == RunnerMixStyle.SUBWAY,
        )
        addPad(PadKind.BOUNCE, 29.5f, platLane, 0.04f, style)
        for (i in 0 until 4) {
            addPickup(PickupKind.COIN, 34.2f + i * 2.4f, platLane, 2.25f)
        }
        addPickup(PickupKind.GEM, 44.8f, platLane, 2.45f)

        // Early collectible power-up (Magnet or Shield) right after opening showcase
        val earlyPower = if (rng.nextBoolean()) "magnet" else "shield"
        val powerLane = listOf(-1, 0, 1).random(rng)
        addPickup(PickupKind.POWER, 50.5f, powerLane, 1.25f, earlyPower)
    }

    fun pieceAt(s: Float): TrackPiece? {
        for (i in pieces.indices.reversed()) {
            val p = pieces[i]
            if (s >= p.s0 && s <= p.s1) return p
        }
        if (pieces.isEmpty()) return null
        return if (s < pieces[0].s0) pieces[0] else pieces.last()
    }

    fun modeAt(s: Float): String = pieceAt(s)?.mode ?: "run"

    fun frameAt(s: Float): PathFrame {
        val p = pieceAt(s)
        var x = 0f
        var z = 0f
        var y = 0f
        if (p != null) {
            if (!p.isCorner) {
                val t = (s - p.s0).coerceIn(0f, p.len)
                x = p.startX + fwdX(p.yaw0) * t
                z = p.startZ + fwdZ(p.yaw0) * t
                y = p.yaw0
            } else {
                val phi = ((s - p.s0) / p.radius).coerceIn(0f, QUARTER)
                y = p.yaw0 + p.turn * phi
                x = p.centerX - rightX(y) * p.radius * p.turn
                z = p.centerZ - rightZ(y) * p.radius * p.turn
            }
        }
        return PathFrame(x, z, y, rightX(y), rightZ(y), fwdX(y), fwdZ(y))
    }

    fun pointAt(s: Float, lane: Int = 0): FloatArray {
        val f = frameAt(s)
        return floatArrayOf(f.x + f.rx * lane * LANE_W, f.z + f.rz * lane * LANE_W, f.yaw)
    }

    fun upcomingTurn(s: Float): UpcomingTurn? {
        for (p in pieces) {
            if (!p.isCorner) continue
            val dist = p.s0 - s
            if (dist >= -0.8f && dist < 24f) return UpcomingTurn(p.turn, dist, p.s0)
            if (dist >= 24f) break
        }
        return null
    }

    fun crossedCorner(prevS: Float, s: Float): TrackPiece? {
        for (p in pieces) {
            if (!p.isCorner) continue
            if (prevS < p.s0 && s >= p.s0) return p
            if (p.s0 > s) break
        }
        return null
    }

    fun update(s: Float) {
        var guard = 0
        while (total < s + GEN_AHEAD && guard++ < 12) grow()
        while (pieces.size > 3 && pieces[0].s1 < s - KEEP_BEHIND) {
            pieces.removeAt(0)
        }
        platforms.removeAll { it.s1 < s - KEEP_BEHIND }
        pads.removeAll { it.s < s - KEEP_BEHIND }
        obstacles.removeAll { it.s < s - KEEP_BEHIND }
        pickups.removeAll { it.s < s - KEEP_BEHIND || (it.taken && it.s < s - 8f) }
        gates.removeAll { it.s < s - 60f }
    }

    fun clearAhead(s: Float, dist: Float) {
        for (o in obstacles) {
            if (o.s > s && o.s < s + dist) o.cleared = true
        }
    }

    private fun grow() {
        if (total >= nextPatternSwitch) {
            styleCycleIdx = (styleCycleIdx + 1) % styleCycle.size
            if (styleCycleIdx == 0) {
                val prev = currentStyle
                styleCycle = RunnerMixStyle.entries.shuffled(rng)
                if (styleCycle[0] == prev && styleCycle.size > 1) {
                    styleCycleIdx = 1
                }
            }
            currentStyle = styleCycle[styleCycleIdx]
            activePatternName = currentStyle.label
            nextPatternSwitch = total + rand(54f, 82f)
        }
        if (total >= nextSpecial) {
            val mode = specialCycle[specialIdx++ % specialCycle.size]
            addStraight(rand(44f, 56f), safe = false, mode = mode, style = currentStyle)
            nextSpecial = total + rand(340f, 480f)
            straightsUntilCorner = 1 + rng.nextInt(2)
            return
        }
        if (straightsUntilCorner <= 0) {
            addCorner(nextTurnDir, currentStyle)
            nextTurnDir = if (rng.nextBoolean()) -1 else 1
            straightsUntilCorner = if (rng.nextFloat() < 0.55f) 2 else 1
        } else {
            addStraight(rand(32f, 46f), style = currentStyle)
            straightsUntilCorner -= 1
        }
    }

    private fun addStraight(
        len: Float,
        safe: Boolean = false,
        mode: String = "run",
        style: RunnerMixStyle = currentStyle,
    ) {
        val sx = cursorX
        val sz = cursorZ
        val y = yaw
        val s0 = total
        val s1 = s0 + len

        // Decide if this straight includes a chasm gap or narrow bridge plank tailored to the runner style
        var gapS0 = -1f
        var gapS1 = -1f
        var gapSafeLane: Int? = null
        if (!safe && mode == "run" && len >= 32f) {
            val gapChance = when (style) {
                RunnerMixStyle.SPACE_RUN -> 0.72f
                RunnerMixStyle.TEMPLE -> 0.65f
                RunnerMixStyle.MARIO -> 0.38f
                RunnerMixStyle.SUBWAY -> 0.14f
                RunnerMixStyle.ROLLO -> 0.32f
            }
            if (rng.nextFloat() < gapChance) {
                val useNarrowBridge = when (style) {
                    RunnerMixStyle.TEMPLE -> rng.nextFloat() < 0.75f
                    RunnerMixStyle.SPACE_RUN -> rng.nextFloat() < 0.45f
                    else -> rng.nextFloat() < 0.48f
                }
                if (useNarrowBridge) {
                    val gapLen = rand(7.5f, 11.5f)
                    gapS0 = rand(s0 + 10f, s1 - 10f - gapLen)
                    gapS1 = gapS0 + gapLen
                    gapSafeLane = listOf(-1, 0, 1).random(rng)
                } else {
                    val gapLen = rand(3.2f, 4.3f)
                    gapS0 = rand(s0 + 11f, s1 - 10f - gapLen)
                    gapS1 = gapS0 + gapLen
                    gapSafeLane = null
                }
            }
        }

        val props = buildList {
            var zOff = -len / 2f + 4f
            while (zOff < len / 2f - 2f) {
                val side = if (rng.nextBoolean()) -1f else 1f
                val px = side * (TRACK_HALF + rand(1.8f, 4.8f))
                val py = rand(-2.4f, -1.3f)
                add(
                    PropDecor(
                        x = px, y = py, z = zOff,
                        sx = rand(1.2f, 2.2f), sy = rand(0.8f, 1.5f), sz = rand(1.2f, 2.2f),
                        hasTree = rng.nextFloat() < 0.72f,
                        treeY = py + 1.1f,
                        treeScale = rand(1.2f, 1.9f),
                        leafAlt = rng.nextBoolean(),
                    )
                )
                zOff += rand(10f, 15f)
            }
        }

        val piece = TrackPiece(
            id = serial++,
            isCorner = false,
            s0 = s0,
            s1 = s1,
            len = len,
            mode = mode,
            startX = sx,
            startZ = sz,
            yaw0 = y,
            turn = 0,
            altFloor = rng.nextBoolean(),
            props = props,
            gapS0 = gapS0,
            gapS1 = gapS1,
            gapSafeLane = gapSafeLane,
            style = style,
        )
        pieces.add(piece)
        total = s1
        cursorX = sx + fwdX(y) * len
        cursorZ = sz + fwdZ(y) * len
        if (!safe) populateStraight(piece)
    }

    private fun addCorner(dir: Int, style: RunnerMixStyle) {
        val r = CORNER_R
        val s0 = total
        val len = r * QUARTER
        val cx = cursorX + rightX(yaw) * r * dir
        val cz = cursorZ + rightZ(yaw) * r * dir
        val yaw1 = yaw + dir * QUARTER

        val piece = TrackPiece(
            id = serial++,
            isCorner = true,
            s0 = s0,
            s1 = s0 + len,
            len = len,
            mode = "run",
            startX = cursorX,
            startZ = cursorZ,
            yaw0 = yaw,
            turn = dir,
            centerX = cx,
            centerZ = cz,
            radius = r,
            style = style,
        )
        pieces.add(piece)

        total = s0 + len
        yaw = yaw1
        cursorX = cx - rightX(yaw1) * r * dir
        cursorZ = cz - rightZ(yaw1) * r * dir

        if (rng.nextFloat() < 0.7f) {
            for (i in 0 until 5) {
                val at = s0 + (len * (i + 0.5f)) / 5f
                addPickup(PickupKind.COIN, at, 0, 0.85f)
            }
        }
    }

    private fun insideGap(p: TrackPiece, s: Float, margin: Float = 2.0f): Boolean {
        return p.gapS0 >= 0f && s >= p.gapS0 - margin && s <= p.gapS1 + margin
    }

    private fun populateStraight(p: TrackPiece) {
        val style = p.style
        val difficulty = min(1f, p.s0 / 1500f)
        val usableStart = p.s0 + 7.5f
        val usableEnd = p.s1 - 7.5f
        if (usableEnd - usableStart < 6f) return

        when (p.mode) {
            "zip" -> {
                val count = ((p.len - 9f) / 2.2f).toInt()
                for (i in 0 until count) addPickup(PickupKind.COIN, p.s0 + 5f + i * 2.2f, 0, 2.6f)
                return
            }
            "cart" -> {
                addObstacle(ObstacleKind.PIT, p.s0 + p.len * 0.42f, null, style)
                if (rng.nextFloat() < 0.6f) addObstacle(ObstacleKind.BRANCH, p.s0 + p.len * 0.72f, null, style)
                for (i in 0 until 5) addPickup(PickupKind.COIN, p.s0 + 9f + i * 2f, 0, 0.8f)
                return
            }
            "water" -> {
                val lanes = listOf(-1, 0, 1).shuffled(rng).take(2)
                for (lane in lanes) addObstacle(ObstacleKind.BOULDER, p.s0 + p.len * 0.55f, lane, style)
                val lane = listOf(-1, 0, 1).random(rng)
                for (i in 0 until 7) addPickup(PickupKind.COIN, p.s0 + 8f + i * 2.2f, lane, 0.8f)
                return
            }
        }

        // 1. Gap support & guidance (narrow plank coins or jump-gap bounce pad + coin arc)
        if (p.gapS0 >= 0f) {
            val safeLane = p.gapSafeLane
            if (safeLane != null) {
                val steps = ((p.gapS1 - p.gapS0) / 2.1f).toInt().coerceIn(3, 6)
                for (i in 0 until steps) {
                    val at = p.gapS0 + 1.0f + i * 1.95f
                    if (at < p.gapS1 - 0.5f) {
                        addPickup(if (i == steps / 2) PickupKind.GEM else PickupKind.COIN, at, safeLane, 0.9f)
                    }
                }
            } else {
                // Full jump gap: place bounce pad or floating RUN hover tile + coin parabola across gap
                val lane = listOf(-1, 0, 1).random(rng)
                if (style == RunnerMixStyle.SPACE_RUN) {
                    val tileLane = listOf(-1, 0, 1).random(rng)
                    addPlatform(PlatformKind.ELEVATED, p.gapS0 - 0.6f, p.gapS1 + 0.6f, tileLane, 0.75f, style = style)
                    addPickup(PickupKind.GEM, (p.gapS0 + p.gapS1) * 0.5f, tileLane, 1.75f)
                } else if (rng.nextFloat() < 0.65f) {
                    addPad(PadKind.BOUNCE, p.gapS0 - 1.5f, lane, 0.04f, style)
                }
                val arcCount = 5
                for (i in 0 until arcCount) {
                    val frac = i.toFloat() / (arcCount - 1)
                    val at = (p.gapS0 - 0.6f) + frac * ((p.gapS1 - p.gapS0) + 1.2f)
                    val arcY = 1.0f + sin(frac * PI.toFloat()) * 2.1f
                    addPickup(PickupKind.COIN, at, lane, arcY)
                }
            }
        }

        // 2. Style-Driven Runner Architecture (Subway Boxcars, Mario Steps, Temple Bridges, RUN Tiles, Rollo Decks)
        val hasGap = p.gapS0 >= 0f
        if (!hasGap || p.gapS0 - usableStart > 12f || usableEnd - p.gapS1 > 12f) {
            val platLane = listOf(-1, 0, 1).random(rng)
            when (style) {
                RunnerMixStyle.SUBWAY -> {
                    // Subway Surfers: long climbable subway boxcar with sloped boarding ramp + rooftop coins
                    val carStart = if (hasGap && p.gapS0 - usableStart < 15f) p.gapS1 + 2.5f else usableStart + 1f
                    val carEnd = min(usableEnd, carStart + rand(11f, 15f))
                    if (carEnd - carStart >= 8f && !insideGap(p, (carStart + carEnd) * 0.5f, 2f)) {
                        addPlatform(PlatformKind.BRIDGE, carStart, carEnd, platLane, 1.55f, style = style, hasRamp = true)
                        if (rng.nextFloat() < 0.45f) {
                            val altLane = listOf(-1, 0, 1).firstOrNull { it != platLane } ?: 0
                            addPlatform(PlatformKind.BRIDGE, carStart + 2f, carEnd - 1f, altLane, 1.55f, style = style, hasRamp = false)
                        }
                        for (i in 0 until 4) {
                            val at = carStart + 1.8f + i * 2.2f
                            if (at < carEnd - 0.8f) addPickup(PickupKind.COIN, at, platLane, 2.35f)
                        }
                    }
                }
                RunnerMixStyle.MARIO -> {
                    // Mario Run: Warp-pipe bounce + floating brick steps + sky coin block bridge
                    val seg0Start = if (hasGap && p.gapS0 - usableStart < 14f) p.gapS1 + 2.5f else usableStart + 1f
                    val seg1Start = seg0Start + 8.5f
                    if (seg1Start + 8f < usableEnd) {
                        addPad(PadKind.BOUNCE, seg0Start - 2.0f, platLane, 0.04f, style)
                        addPlatform(PlatformKind.STEP, seg0Start, seg0Start + 7.2f, platLane, 1.45f, style = style)
                        addPlatform(PlatformKind.ELEVATED, seg1Start, seg1Start + 8.5f, null, 2.55f, style = style)
                        for (i in 0 until 3) addPickup(PickupKind.COIN, seg0Start + 1.4f + i * 2.1f, platLane, 2.25f)
                        for (i in 0 until 4) addPickup(PickupKind.COIN, seg1Start + 1.2f + i * 2.0f, 0, 3.35f)
                        addPickup(PickupKind.GEM, seg1Start + 4.2f, listOf(-1, 1).random(rng), 3.45f)
                    }
                }
                RunnerMixStyle.SPACE_RUN -> {
                    // RUN: Staggered neon hover-tiles + moving space pads
                    val mvS0 = if (hasGap) p.gapS1 + 2.0f else usableStart + 2.5f
                    if (mvS0 + 11f < usableEnd) {
                        val laneB = listOf(-1, 0, 1).firstOrNull { it != platLane } ?: 0
                        addPad(PadKind.BOUNCE, mvS0 - 2.0f, platLane, 0.04f, style)
                        addPlatform(PlatformKind.MOVING, mvS0, mvS0 + 5.8f, platLane, 1.45f, amp = 0.45f, style = style)
                        addPlatform(PlatformKind.ELEVATED, mvS0 + 6.4f, min(usableEnd, mvS0 + 12.2f), laneB, 1.95f, style = style)
                        for (i in 0 until 2) addPickup(PickupKind.COIN, mvS0 + 1.5f + i * 2.2f, platLane, 2.35f)
                        addPickup(PickupKind.GEM, mvS0 + 9.0f, laneB, 2.85f)
                    }
                }
                RunnerMixStyle.TEMPLE -> {
                    // Temple Run: carved stone ruin perch + coin line
                    val sideStart = if (hasGap && p.gapS0 - usableStart < 11f) p.gapS1 + 2f else usableStart + 1f
                    if (sideStart + 8.5f < usableEnd && !insideGap(p, sideStart + 4f, 1.5f)) {
                        addPlatform(PlatformKind.ELEVATED, sideStart, sideStart + 8f, platLane, 1.35f, style = style)
                        for (i in 0 until 3) addPickup(PickupKind.COIN, sideStart + 1.4f + i * 2.1f, platLane, 2.15f)
                    }
                }
                RunnerMixStyle.ROLLO -> {
                    // Rollo Rush: speed boost pad onto sky crystal deck
                    val boostS = if (hasGap) usableStart + 0.5f else usableStart + 2f
                    if (boostS + 14f < usableEnd && !insideGap(p, boostS + 7f, 2f)) {
                        addPad(PadKind.BOOST, boostS, platLane, 0.04f, style)
                        val deckS0 = boostS + 3.8f
                        val deckS1 = min(usableEnd, deckS0 + 11.5f)
                        if (p.gapS0 < 0f || deckS1 < p.gapS0 - 1.5f || deckS0 > p.gapS1 + 1.5f) {
                            addPlatform(PlatformKind.BRIDGE, deckS0, deckS1, platLane, 1.25f, style = style)
                            for (i in 0 until 4) {
                                val at = deckS0 + 1.4f + i * 2.2f
                                if (at < deckS1 - 0.6f) addPickup(PickupKind.COIN, at, platLane, 2.05f)
                            }
                        }
                    }
                }
            }
        }

        // 3. Speed boost pads on flat sections
        if (rng.nextFloat() < 0.38f) {
            val boostS = rand(usableStart + 1f, usableEnd - 3f)
            if (!insideGap(p, boostS, 2.4f)) {
                addPad(PadKind.BOOST, boostS, listOf(-1, 0, 1).random(rng), 0.04f, style)
            }
        }

        // 4. Obstacles tailored to the active RunnerMixStyle
        if (p.s0 > 35f && rng.nextFloat() < 0.70f + difficulty * 0.26f) {
            val kinds = when (style) {
                RunnerMixStyle.SUBWAY -> listOf(
                    ObstacleKind.HURDLE, ObstacleKind.HURDLE,
                    ObstacleKind.BLOCK, ObstacleKind.BLOCK,
                    ObstacleKind.BRANCH,
                )
                RunnerMixStyle.MARIO -> listOf(
                    ObstacleKind.HURDLE, ObstacleKind.HURDLE,
                    ObstacleKind.FIRE, ObstacleKind.BLOCK,
                    ObstacleKind.SPIKES,
                )
                RunnerMixStyle.TEMPLE -> listOf(
                    ObstacleKind.BOULDER, ObstacleKind.BRANCH,
                    ObstacleKind.FIRE, ObstacleKind.SPIKES,
                    ObstacleKind.BLOCK,
                )
                RunnerMixStyle.SPACE_RUN -> listOf(
                    ObstacleKind.BLOCK, ObstacleKind.SPIKES,
                    ObstacleKind.HURDLE, ObstacleKind.BRANCH,
                )
                RunnerMixStyle.ROLLO -> listOf(
                    ObstacleKind.HURDLE, ObstacleKind.BRANCH,
                    ObstacleKind.BLOCK, ObstacleKind.FIRE,
                    ObstacleKind.BOULDER,
                )
            }
            val obsS = rand(usableStart + 2f, usableEnd - 2f)
            if (!insideGap(p, obsS, 3.8f)) {
                addObstacleGroup(kinds.random(rng), obsS, style)
            }
        }

        if (p.s0 > 260f && rng.nextFloat() < 0.45f) {
            val kinds = listOf(ObstacleKind.HURDLE, ObstacleKind.BRANCH, ObstacleKind.BLOCK, ObstacleKind.FIRE)
            val obsS = rand(usableStart + 1f, usableEnd - 1f)
            if (!insideGap(p, obsS, 3.8f)) {
                addObstacleGroup(kinds.random(rng), obsS, style)
            }
        }

        // 5. Ground/Air coin lines
        if (rng.nextFloat() < 0.78f) {
            val lane = listOf(-1, 0, 1).random(rng)
            val count = 4 + rng.nextInt(4)
            val gap = 1.9f
            val maxStart = maxOf(usableStart, usableEnd - count * gap)
            val startS = rand(usableStart, maxStart)
            if (!insideGap(p, startS + count * gap * 0.5f, 3.5f)) {
                val arc = rng.nextFloat() < 0.38f
                for (i in 0 until count) {
                    val y = if (arc) 0.85f + sin((i.toFloat() / max(1, count - 1)) * PI.toFloat()) * 1.55f else 0.85f
                    addPickup(PickupKind.COIN, startS + i * gap, lane, y)
                }
            }
        }

        if (rng.nextFloat() < 0.34f) {
            val lane = listOf(-1, 0, 1).random(rng)
            val startS = rand(usableStart, maxOf(usableStart, usableEnd - 6f))
            if (!insideGap(p, startS + 2f, 3.5f)) {
                for (i in 0 until 3) addPickup(PickupKind.GEM, startS + i * 2.1f, lane, 1.0f)
            }
        }

        if (nextPower < p.s1) {
            val at = maxOf(nextPower, p.s0 + 8f)
            if (at < p.s1 - 5f && !insideGap(p, at, 2f)) {
                addPickup(PickupKind.POWER, at, listOf(-1, 0, 1).random(rng), 1.25f, POWER_KINDS.random(rng))
                nextPower = at + rand(78f, 118f)
            }
        }

        if (nextGate < p.s1) {
            val at = maxOf(nextGate, p.s0 + 8f)
            if (at < p.s1 - 6f && !insideGap(p, at, 4f)) {
                val pt = pointAt(at, 0)
                gates.add(WorldGate(at, pt[0], pt[1], pt[2]))
                nextGate = at + rand(320f, 400f)
            }
        }
    }

    private fun addPlatform(
        kind: PlatformKind,
        s0: Float,
        s1: Float,
        lane: Int?,
        y: Float,
        amp: Float = 0f,
        style: RunnerMixStyle = currentStyle,
        hasRamp: Boolean = false,
    ) {
        val p0 = pointAt(s0, lane ?: 0)
        val p1 = pointAt(s1, lane ?: 0)
        val width = if (lane == null) TRACK_HALF * 2f - 0.5f else LANE_W - 0.1f
        platforms.add(
            WorldPlatform(
                kind = kind,
                s0 = s0,
                s1 = s1,
                lane = lane,
                width = width,
                baseY = y,
                y = y,
                amp = amp,
                phase = rng.nextFloat() * 6.28f,
                x0 = p0[0],
                z0 = p0[1],
                x1 = p1[0],
                z1 = p1[1],
                yaw = p0[2],
                biomeIdx = biomeIndex,
                style = style,
                hasRamp = hasRamp,
            )
        )
    }

    private fun addPad(kind: PadKind, s: Float, lane: Int, y: Float, style: RunnerMixStyle = currentStyle) {
        val pt = pointAt(s, lane)
        pads.add(WorldPad(kind = kind, s = s, lane = lane, y = y, x = pt[0], z = pt[1], yaw = pt[2], style = style))
    }

    private fun addObstacleGroup(kind: ObstacleKind, at: Float, style: RunnerMixStyle = currentStyle) {
        if (kind == ObstacleKind.BRANCH || kind == ObstacleKind.PIT) {
            addObstacle(kind, at, null, style)
            return
        }
        if (kind == ObstacleKind.HURDLE || kind == ObstacleKind.FIRE || kind == ObstacleKind.SPIKES) {
            if (rng.nextFloat() < 0.58f) {
                addObstacle(kind, at, listOf(-1, 0, 1).random(rng), style)
            } else if (kind == ObstacleKind.HURDLE) {
                addObstacle(ObstacleKind.HURDLE, at, null, style)
            } else {
                for (lane in -1..1) addObstacle(kind, at, lane, style)
            }
            return
        }
        val lanes = listOf(-1, 0, 1).shuffled(rng)
        val count = if (rng.nextFloat() < 0.35f + min(0.25f, at / 3000f)) 2 else 1
        for (i in 0 until count) addObstacle(kind, at, lanes[i], style)
    }

    private fun addObstacle(kind: ObstacleKind, s: Float, lane: Int?, style: RunnerMixStyle = currentStyle) {
        val full = lane == null
        val width = if (full) TRACK_HALF * 2f - 0.3f else LANE_W - 0.15f
        val height = when (kind) {
            ObstacleKind.HURDLE -> 0.82f
            ObstacleKind.BRANCH -> 0.4f
            ObstacleKind.BLOCK -> 2.05f
            ObstacleKind.PIT -> 0f
            ObstacleKind.FIRE -> 1.05f
            ObstacleKind.SPIKES -> 1.0f
            ObstacleKind.BOULDER -> 2.0f
        }
        val pt = pointAt(s, lane ?: 0)
        obstacles.add(WorldObstacle(kind, s, lane, width, height, pt[0], pt[1], pt[2], style = style))
    }

    private fun addPickup(kind: PickupKind, s: Float, lane: Int, y: Float, powerKind: String = "magnet") {
        val pt = pointAt(s, lane)
        pickups.add(
            WorldPickup(
                kind = kind,
                powerKind = powerKind,
                s = s,
                lane = lane,
                baseY = y,
                y = y,
                x = pt[0],
                z = pt[1],
                phase = rng.nextFloat() * (2f * PI.toFloat()),
            )
        )
    }

    fun animate(dt: Float, t: Float) {
        for (pl in platforms) {
            if (pl.kind == PlatformKind.MOVING) {
                pl.y = pl.baseY + sin(t * 2.1f + pl.phase) * pl.amp
            }
        }
        for (pad in pads) {
            if (pad.cooldown > 0f) pad.cooldown = max(0f, pad.cooldown - dt)
        }
        for (pk in pickups) {
            if (pk.taken) continue
            pk.y = when (pk.kind) {
                PickupKind.COIN -> pk.baseY + sin(t * 2.4f + pk.phase) * 0.1f
                PickupKind.GEM -> pk.baseY + sin(t * 2.2f + pk.phase) * 0.12f
                PickupKind.POWER -> pk.baseY + sin(t * 2.6f + pk.phase) * 0.14f
            }
        }
        for (o in obstacles) {
            if (!o.cleared && o.kind == ObstacleKind.BOULDER) {
                o.spin += dt * 3.4f
            }
        }
    }
}
