package com.rollorush.game.engine

import com.rollorush.game.data.BiomeDef
import com.rollorush.game.data.Catalog
import com.rollorush.game.data.DailyMission
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.PuffleSpecies
import com.rollorush.game.data.SaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class GamePhase { TITLE, PLAYING, PAUSED, DEAD }

data class PowerTimerUi(
    val id: String,
    val label: String,
    val icon: String,
    val colorHex: String,
    val fraction: Float,
)

data class ToastEvent(
    val seq: Long,
    val message: String,
    val tone: String, // "good", "bad", ""
)

data class RealmShiftEvent(
    val seq: Long,
    val realmNumber: Int,
    val name: String,
    val colorA: String,
    val colorB: String,
)

data class GameOverInfo(
    val distance: Int,
    val blossoms: Int,
    val coins: Int,
    val score: Int,
    val gates: Int,
    val newBest: Boolean,
    val canRevive: Boolean,
    val keys: Int,
    val deathReason: String,
)

data class HudUiState(
    val phase: GamePhase = GamePhase.TITLE,
    val hearts: Int = 3,
    val score: Int = 0,
    val mult: Int = 1,
    val dist: Int = 0,
    val runCoins: Int = 0,
    val runBlossoms: Int = 0,
    val boardStatus: String = "ready", // "ready", "active", "used"
    val powers: List<PowerTimerUi> = emptyList(),
    val turnHintDir: Int = 0, // -1 left, +1 right, 0 none
    val turnHintNear: Boolean = false,
    val turnHintArmed: Boolean = false,
    val toast: ToastEvent? = null,
    val realmShift: RealmShiftEvent? = null,
    val damageFlashSeq: Long = 0L,
    val gameOver: GameOverInfo? = null,
    val levelIndex: Int = 0,
    val levelName: String = "Candy Kingdom",
    val patternName: String = "Sky Steps",
)

class GameEngine(
    val save: SaveRepository,
    private val onPlaySound: (String, Float, Float) -> Unit,
) {
    companion object {
        const val GRAVITY = 27f
        const val BASE_SPEED = 10.4f
        const val MAX_SPEED = 22f
        const val JUMP_V = 9.3f
        const val SPRING_V = 12.8f
        const val START_HEARTS = 3
    }

    val world = WorldGenerator()
    val particles = ParticleSystem(650)

    private val _uiState = MutableStateFlow(HudUiState())
    val uiState: StateFlow<HudUiState> = _uiState.asStateFlow()

    private val pendingActions = ConcurrentLinkedQueue<() -> Unit>()

    var state = GamePhase.TITLE
        private set

    // Player physics state
    var playerS = 0f
    var playerX = 0f
    var playerY = 0f
    var playerZ = 0f
    var faceYaw = 0f
    var speed = BASE_SPEED
    var grounded = true
    var jumps = 0
    var invuln = 0f
    var slide = 0f
    var dive = 0f
    var lane = 0
    var lanePos = 0f
    var vy = 0f

    var hearts = START_HEARTS
    var coins = 0
    var blossoms = 0
    var shards = 0
    var pickupPoints = 0
    var score = 0
    var distance = 0f
    var combo = 0
    var comboT = 0f
    var mult = 1
    var gateCount = 0
    var bossCount = 0
    var wildCount = 0
    var biome = 0
    var revived = false
    var runTime = 0f
    var timeCredited = 0f
    var slowT = 0f

    private var bankedCoins = 0
    private var bankedBlossoms = 0
    private var bankedGates = 0
    private var bankedShards = 0
    private var bankedDist = 0f

    val power = HashMap<String, Float>().apply {
        for (k in HollowUniverse.POWERUPS.keys) put(k, 0f)
    }

    var boardActive = false
    var boardT = 0f
    var boardUsed = false
    var mode = "run"
    var zipOff = false
    var cartLean = 0f
    var steer = 0f
    var lean = 0f
    var squash = 1f
    var tilt = 0f
    var shake = 0f
    var time = 0f
    var yaw = 0f
    var chaseGap = 10.5f
    var deadT = 0f
    var deathReason = ""
    var overShown = false
    var newBest = false

    private var trailT = 0f
    private var petalT = 0f
    private var sparkleT = 0f
    private var rainbowT = 0f
    private var missionTick = 0f
    private var specialCd = 0f
    private var wildT = 200f
    private var weather: String? = null
    private var weatherT = 0f
    private var turnArmed = 0
    private var turnArmedT = 0f
    private var jumpQueued = false
    private var jumpHeld = false
    private var jumpHoldT = 0f
    private var jumpBufferT = 0f
    private var coyoteT = 0f
    private var slideQueued = false
    private var diveQueued = false
    private var airDiveActive = false
    var supportY = 0f
    var spinT = 0f
    var stridePhase = 0f
    var gaitBlend = 0.55f // 0 = idle, ~0.55 = walk, 1.0 = run
    private var prevStepSign = 1f
    private var magnetised = false
    private var frostShieldApplied = false
    private var skill = "Double Jump"
    private var teamed: List<String> = emptyList()

    var camPosX = 0f; var camPosY = 2.4f; var camPosZ = 5.4f
    var camLookX = 0f; var camLookY = 1.0f; var camLookZ = 0f

    private var toastSeq = 0L
    private var realmShiftSeq = 0L
    private var damageSeq = 0L
    private var levelPinnedForStart = false
    private val rng = Random.Default

    var activeSpecies: PuffleSpecies = HollowUniverse.getSpecies(save.current.selectedSpecies)
        private set
    var petSpeciesList: List<PuffleSpecies> = emptyList()
        private set

    var onSpeciesVisualChanged: ((PuffleSpecies) -> Unit)? = null
    var onPetsVisualChanged: ((List<PuffleSpecies>) -> Unit)? = null
    var onBiomeVisualChanged: ((BiomeDef) -> Unit)? = null

    init {
        refreshSpecies()
        refreshPets()
        save.setStartRealm(pickNextLevelIndex(save.current.startRealm))
        resetRun()
        snapCamera()
    }

    private fun pickNextLevelIndex(excluding: Int): Int {
        val count = HollowUniverse.BIOMES.size
        if (count <= 1) return 0
        val step = 1 + rng.nextInt(count - 1)
        return (excluding + step) % count
    }

    fun post(action: () -> Unit) {
        pendingActions.add(action)
    }

    fun refreshSpecies() {
        activeSpecies = HollowUniverse.getSpecies(save.current.selectedSpecies)
        onSpeciesVisualChanged?.invoke(activeSpecies)
    }

    fun refreshPets() {
        teamed = save.current.team.take(5)
        petSpeciesList = teamed.map { HollowUniverse.getSpecies(it) }
        onPetsVisualChanged?.invoke(petSpeciesList)
    }

    fun resetRun() {
        val startRealm = save.current.startRealm.coerceIn(0, HollowUniverse.BIOMES.lastIndex)
        world.reset(startRealm)
        playerS = 0f; playerX = 0f; playerY = 0f; playerZ = 0f; supportY = 0f
        faceYaw = 0f; speed = BASE_SPEED; grounded = true; jumps = 0
        invuln = 0f; slide = 0f; dive = 0f; lane = 0; lanePos = 0f; vy = 0f
        hearts = START_HEARTS; coins = 0; blossoms = 0; shards = 0
        bankedCoins = 0; bankedBlossoms = 0; bankedGates = 0; bankedShards = 0; bankedDist = 0f
        pickupPoints = 0; score = 0; distance = 0f; combo = 0; comboT = 0f; mult = 1
        for (k in power.keys) power[k] = 0f
        specialCd = 0f
        activeSpecies = HollowUniverse.getSpecies(save.current.selectedSpecies)
        magnetised = activeSpecies.magnetised
        frostShieldApplied = false
        skill = activeSpecies.skill
        teamed = save.current.team.take(5)
        bossCount = 0; wildCount = 0; weather = null; weatherT = 0f
        wildT = 200f
        boardActive = false; boardT = 0f; boardUsed = false
        gateCount = 0; revived = false; runTime = 0f; timeCredited = 0f
        slowT = 0f; steer = 0f; lean = 0f; squash = 1f; tilt = 0f; shake = 0f
        jumpQueued = false; jumpHeld = false; jumpHoldT = 0f; jumpBufferT = 0f
        coyoteT = 0f; slideQueued = false; diveQueued = false; airDiveActive = false; spinT = 0f
        stridePhase = 0f; gaitBlend = 0.55f; prevStepSign = 1f
        newBest = false; overShown = false; deadT = 0f; deathReason = ""
        turnArmed = 0; turnArmedT = 0f; chaseGap = 10.5f
        mode = "run"; zipOff = false; cartLean = 0f; yaw = 0f

        biome = startRealm
        save.visitRealm(startRealm)
        val b = world.setBiome(startRealm)
        onBiomeVisualChanged?.invoke(b)
        syncPlayer()
        emitHudState(gameOver = null)
    }

    fun selectLevel(index: Int, startNow: Boolean = false) {
        val clamped = index.coerceIn(0, HollowUniverse.BIOMES.lastIndex)
        save.setStartRealm(clamped)
        post {
            levelPinnedForStart = !startNow
            resetRun()
            if (startNow) {
                state = GamePhase.PLAYING
            }
            snapCamera()
            emitHudState(gameOver = null)
        }
    }

    fun start() = post {
        if (!levelPinnedForStart) {
            save.setStartRealm(pickNextLevelIndex(save.current.startRealm))
        }
        levelPinnedForStart = false
        resetRun()
        state = GamePhase.PLAYING
        snapCamera()
        val b = HollowUniverse.BIOMES[biome % HollowUniverse.BIOMES.size]
        toast("LEVEL ${biome + 1} · ${b.name.uppercase()}", "good")
        emitHudState(gameOver = null)
    }

    fun home() = post {
        bankRun()
        levelPinnedForStart = false
        save.setStartRealm(pickNextLevelIndex(save.current.startRealm))
        state = GamePhase.TITLE
        resetRun()
        snapCamera()
        emitHudState(gameOver = null)
    }

    fun quitRun() = post {
        creditPlayTime()
        bankRun()
        levelPinnedForStart = false
        save.setStartRealm(pickNextLevelIndex(save.current.startRealm))
        state = GamePhase.TITLE
        resetRun()
        snapCamera()
        emitHudState(gameOver = null)
    }

    fun pause() = post {
        if (state == GamePhase.PLAYING) {
            state = GamePhase.PAUSED
            emitHudState()
        }
    }

    fun togglePause() = post {
        if (state == GamePhase.PLAYING) {
            state = GamePhase.PAUSED
            emitHudState()
        } else if (state == GamePhase.PAUSED) {
            state = GamePhase.PLAYING
            emitHudState()
        }
    }

    fun resume() = post {
        if (state == GamePhase.PAUSED) {
            state = GamePhase.PLAYING
            emitHudState()
        }
    }

    fun requestJump() = post {
        if (state == GamePhase.PLAYING) {
            jumpQueued = true
            jumpBufferT = 0.15f
            jumpHoldT = 0.08f
            jumpHeld = false
        }
    }

    fun requestJumpPress() = post {
        if (state == GamePhase.PLAYING) {
            jumpQueued = true
            jumpBufferT = 0.15f
            jumpHeld = true
            jumpHoldT = 0f
        }
    }

    fun requestJumpRelease() = post {
        jumpHeld = false
    }

    fun requestSlide() = post {
        if (state == GamePhase.PLAYING) slideQueued = true
    }

    fun swipe(x: Int, y: Int) = post {
        if (state != GamePhase.PLAYING) return@post
        if (x != 0) changeLaneInternal(x)
        if (y < 0) {
            jumpQueued = true
            jumpBufferT = 0.15f
            jumpHoldT = 0f
        } else if (y > 0) {
            slideQueued = true
        }
    }

    fun changeLane(dir: Int) = post {
        if (state == GamePhase.PLAYING && dir != 0) changeLaneInternal(dir)
    }

    fun deployBoard() = post {
        if (state != GamePhase.PLAYING || boardActive || boardUsed) return@post
        boardActive = true
        boardT = 12f
        boardUsed = true
        toast("PETAL BOARD", "good")
        onPlaySound("jump", 0.9f, 0.8f)
        particles.burst(playerX, playerY + 0.2f, playerZ, 18, listOf(0xffb3d4, 0xffffff, 0xffd36e), 3f, 0.8f, 0.7f, -2f)
        announceMissions(save.missionProgress("board", 1))
        emitHudState()
    }

    fun useSpecial() = post {
        if (state != GamePhase.PLAYING || specialCd > 0f) return@post
        specialCd = 5f
        vy = JUMP_V * 1.15f
        grounded = false
        jumps = max(jumps, 1)
        squash = 1.22f
        var got = 0
        for (pk in world.pickups) {
            if (pk.taken || pk.kind == PickupKind.POWER) continue
            if (pk.s < playerS - 7f || pk.s > playerS + 10f) continue
            collect(pk)
            got++
        }
        toast("RAINBOW BOUNCE${if (got > 0) " · +$got" else ""}", "good")
        onPlaySound("coin", 0.72f, 1f)
        particles.burst(
            playerX, playerY + 0.5f, playerZ, 44,
            listOf(0xff8fc2, 0xffe27a, 0x8ff0ff, 0x8ff0a8, 0xc6a8ff),
            6.5f, 1.05f, 1.15f, -1.2f,
        )
    }

    fun revive() = post {
        if (state != GamePhase.DEAD || revived) return@post
        if (!save.spend(1, "keys")) return@post
        revived = true
        particles.clear()
        playerS += 4f
        lane = 0; lanePos = 0f; playerY = 0f; vy = 0f
        grounded = true; slide = 0f; dive = 0f
        world.update(playerS)
        world.clearAhead(playerS - 2f, 16f)
        syncPlayer()
        hearts = 2
        invuln = 2.6f
        chaseGap = 8f
        state = GamePhase.PLAYING
        overShown = false
        toast("SPIRIT REVIVED", "good")
        particles.burst(playerX, playerY + 0.7f, playerZ, 40, listOf(0xffffff, 0xffb3e0, 0xbfa8ff, 0x8ff0ff), 5f, 1.1f, 1.1f, -1f)
        onPlaySound("coin", 0.8f, 1f)
        emitHudState(gameOver = null)
    }

    fun showToast(message: String, tone: String = "good") = post {
        toast(message, tone)
    }

    private fun toast(message: String, tone: String = "") {
        toastSeq++
        _uiState.value = _uiState.value.copy(toast = ToastEvent(toastSeq, message, tone))
    }

    private fun changeLaneInternal(dir: Int) {
        signalTurn(dir)
        if (mode == "zip" && !zipOff) return
        if (mode == "cart") {
            cartLean = dir.toFloat()
            return
        }
        val next = (lane + dir).coerceIn(-1, 1)
        if (next == lane) return
        lane = next
        onPlaySound("lane", if (dir > 0) 1.06f else 0.94f, 0.72f)
        particles.burst(playerX, playerY + 0.2f, playerZ, 6, listOf(0xffffff, 0xffd6ee), 1.5f, 0.4f, 0.32f, -1f)
    }

    private fun signalTurn(dir: Int) {
        val up = world.upcomingTurn(playerS) ?: return
        if (up.dir != dir || up.dist < -1f || up.dist > 23f) return
        turnArmed = dir
        turnArmedT = ((up.dist + 8f) / max(4f, speed)).coerceIn(0.5f, 1.6f)
    }

    fun updateFrame(dtRaw: Float) {
        while (true) {
            val action = pendingActions.poll() ?: break
            action()
        }
        val dt = dtRaw.coerceAtMost(0.05f)
        time += dt

        when (state) {
            GamePhase.PLAYING -> step(dt)
            GamePhase.TITLE -> stepTitle(dt)
            GamePhase.DEAD -> stepDead(dt)
            GamePhase.PAUSED -> {}
        }

        world.update(playerS)
        world.animate(dt, time)
        cartLean = damp(cartLean, 0f, 9f, dt)
        val sliding = slide > 0f
        val targetLean = -steer * 0.06f + (if (sliding) 0.25f else 0f)
        lean = damp(lean, targetLean, 10f, dt)
        val targetTilt = if ((power["glide"] ?: 0f) > 0f) -0.18f else if (grounded) 0f else -0.12f
        tilt = damp(tilt, targetTilt, 8f, dt)
        val slidingSquash = if (sliding) 0.62f else if (dive > 0f) 0.72f else 1f
        squash = damp(squash, slidingSquash, 14f, dt)

        updateCamera(dt)
        particles.update(dt)
        if (shake > 0f) shake = max(0f, shake - dt * 1.8f)
    }

    private fun stepTitle(dt: Float) {
        playerS = 0f; lane = 0; lanePos = 0f; playerY = 0f; vy = 0f; grounded = true; speed = BASE_SPEED
        distance = 0f
        // Gentle idle walk showcase on Title screen
        stridePhase += dt * 6.0f
        gaitBlend = 0.52f
        syncPlayer()
        yaw = sin(time * 0.5f) * 0.14f
        lean = sin(time * 1.3f) * 0.025f
        squash = 1f + sin(time * 2.1f) * 0.015f
        sparkleT -= dt
        if (sparkleT <= 0f) {
            sparkleT = 0.18f
            val side = if (rng.nextBoolean()) -1f else 1f
            particles.spawn(
                playerX + side * (0.7f + rng.nextFloat()),
                0.2f + rng.nextFloat() * 1.4f,
                playerZ + 0.3f + rng.nextFloat() * 0.5f,
                0f, 0.3f, 0.08f,
                if (rng.nextBoolean()) 0xffd6ee else 0xfff0b8,
                0.2f + rng.nextFloat() * 0.2f,
                1.2f, 0.6f, 1f,
            )
        }
    }

    private fun step(dt: Float) {
        runTime += dt
        tickRealm(dt)

        for (k in power.keys.toList()) {
            val v = power[k] ?: 0f
            if (v > 0f) power[k] = max(0f, v - dt)
        }
        if ((power["freeze"] ?: 0f) > 0f) slowT = max(slowT, 0.05f)
        if ((power["invisible"] ?: 0f) > 0f) invuln = max(invuln, 0.15f)
        if ((power["radio"] ?: 0f) > 0f) world.clearAhead(playerS - 1f, 8f)
        if ((power["rocket"] ?: 0f) > 0f) {
            world.clearAhead(playerS - 1f, 4f)
            invuln = max(invuln, 0.1f)
        }
        if (boardActive) {
            boardT -= dt
            if (boardT <= 0f) boardActive = false
        }

        var spd = BASE_SPEED + min(MAX_SPEED - BASE_SPEED, distance / 185f)
        if (skill == "Speed Dash") spd *= 1.05f
        if ((power["boost"] ?: 0f) > 0f) spd *= 1.2f
        if ((power["rainbowDash"] ?: 0f) > 0f) spd *= 1.22f
        if ((power["dash"] ?: 0f) > 0f) spd *= 1.1f
        if ((power["rocket"] ?: 0f) > 0f) spd *= 1.5f
        if ((power["freeze"] ?: 0f) > 0f) spd *= 0.6f
        when {
            mode == "zip" && !zipOff -> spd *= 1.5f
            mode == "cart" -> spd *= 1.18f
            mode == "water" -> spd *= 1.06f
        }
        if (slowT > 0f) {
            slowT -= dt
            spd *= 0.66f
        }
        speed = spd
        val speedNorm = ((spd - BASE_SPEED * 0.65f) / (MAX_SPEED - BASE_SPEED * 0.65f)).coerceIn(0f, 1f)
        val targetGait = 0.52f + speedNorm * 0.48f
        gaitBlend = damp(gaitBlend, targetGait, 8f, dt)

        val prevS = playerS
        playerS += spd * dt
        distance = playerS

        val onFeet = grounded && slide <= 0f && mode != "cart" && mode != "water" && (mode != "zip" || zipOff) && (power["glide"] ?: 0f) <= 0f
        if (onFeet) {
            stridePhase += dt * (spd * 1.38f)
            val sSign = if (sin(stridePhase) >= 0f) 1f else -1f
            if (sSign != prevStepSign) {
                prevStepSign = sSign
                onPlaySound("step", if (sSign > 0f) 0.94f else 1.06f, 0.72f)
            }
        }

        val nextMode = world.modeAt(playerS)
        if (nextMode != mode) enterMode(nextMode)

        lanePos = damp(lanePos, lane * WorldGenerator.LANE_W, 24f, dt)
        steer = damp(steer, (lanePos - lane * WorldGenerator.LANE_W) * 2.4f, 12f, dt)

        val crossed = world.crossedCorner(prevS, playerS)
        if (crossed != null) {
            if (turnArmed == crossed.turn) {
                turnArmed = 0
                turnArmedT = 0f
            } else {
                missTurn()
            }
        }
        if (turnArmedT > 0f) {
            turnArmedT -= dt
            if (turnArmedT <= 0f) turnArmed = 0
        }

        if (spinT > 0f) spinT = max(0f, spinT - dt)
        if (jumpBufferT > 0f) jumpBufferT = max(0f, jumpBufferT - dt)
        if (coyoteT > 0f) coyoteT = max(0f, coyoteT - dt)
        chaseGap = min(10.5f, chaseGap + dt * 0.28f)

        supportY = computeSupportY()
        if (grounded && supportY > -5f) {
            coyoteT = 0.12f
            if (playerY > supportY + 0.08f) {
                grounded = false
            } else {
                playerY = supportY
            }
        } else if (grounded && supportY <= -5f) {
            // Stepped into an open chasm gap -> start falling with coyote grace
            grounded = false
            coyoteT = 0.12f
        }

        val zipRiding = mode == "zip" && !zipOff
        val gliding = (power["glide"] ?: 0f) > 0f
        if (zipRiding) {
            playerY = damp(playerY, 2.55f, 10f, dt)
            vy = 0f; grounded = false; jumps = 0; slideQueued = false; airDiveActive = false
            if (jumpQueued || jumpBufferT > 0f) {
                jumpQueued = false; jumpBufferT = 0f
                zipOff = true
                toast("DROP!", "good")
                particles.burst(playerX, playerY + 0.2f, playerZ, 14, listOf(0xffe9a8, 0xffffff, 0xffb3e0), 3f, 0.7f, 0.6f, -2f)
            }
        } else {
            if (jumpQueued || jumpBufferT > 0f) {
                jumpQueued = false
                if (gliding) {
                    vy = max(vy, 4.5f)
                    jumpBufferT = 0f
                } else if (grounded || coyoteT > 0f) {
                    vy = if ((power["spring"] ?: 0f) > 0f) SPRING_V else JUMP_V * 0.92f
                    grounded = false
                    coyoteT = 0f
                    jumps = 1
                    jumpBufferT = 0f
                    jumpHoldT = 0f
                    airDiveActive = false
                    slide = min(slide, 0.08f)
                    squash = 1.15f
                    onPlaySound("jump", 1f + rng.nextFloat() * 0.08f, 0.7f)
                    particles.burst(playerX, playerY + 0.1f, playerZ, 7, listOf(0xffffff, 0xffd6ee), 1.7f, 0.5f, 0.42f, -1f)
                } else if (jumps < maxJumps()) {
                    // Mario Run Mid-Air Spin / Double Jump
                    vy = if ((power["spring"] ?: 0f) > 0f) SPRING_V else JUMP_V * 0.90f
                    jumps++
                    spinT = 0.34f
                    jumpBufferT = 0f
                    airDiveActive = false
                    squash = 1.16f
                    onPlaySound("spin_jump", 1.02f + rng.nextFloat() * 0.06f, 0.85f)
                    particles.burst(playerX, playerY + 0.25f, playerZ, 11, listOf(0xffe9a8, 0xffffff, 0x8ff0ff), 2.6f, 0.55f, 0.45f, -0.8f)
                }
            }
            if (gliding) {
                playerY = damp(playerY, max(2.4f, supportY + 1.8f), 6f, dt)
                vy = 0f; grounded = false; jumps = 1
            } else if (!grounded) {
                val holdBoost = jumpHeld && jumpHoldT < 0.20f && vy > 0f
                if (holdBoost) jumpHoldT += dt
                val grav = if (holdBoost) GRAVITY * 0.44f else GRAVITY
                vy -= grav * dt
                playerY += vy * dt
                if (supportY > -6f && playerY <= supportY && vy <= 0f) {
                    playerY = supportY
                    grounded = true
                    jumps = 0
                    land()
                    if (airDiveActive) {
                        airDiveActive = false
                        groundPoundImpact()
                    }
                }
            } else {
                playerY = supportY
            }
        }

        if (slideQueued) {
            slideQueued = false
            if (grounded && slide <= 0f && !gliding) {
                slide = 0.55f
                squash = 0.72f
                onPlaySound("slide", 1.0f, 0.85f)
                particles.burst(playerX, playerY + 0.15f, playerZ, 8, listOf(0xffffff, 0xffd6ee), 1.8f, 0.45f, 0.4f, -1f)
            } else if (!grounded && !zipRiding && !gliding) {
                // Fast-Fall / Ground Pound Dive in mid-air
                vy = min(vy, -21f)
                dive = 0.45f
                airDiveActive = true
                jumpHeld = false
                squash = 0.78f
                onPlaySound("slide", 1.28f, 0.85f)
                particles.burst(playerX, playerY + 0.35f, playerZ, 10, listOf(0x8ff0ff, 0xffffff, 0xffb3e0), 2.8f, 0.6f, 0.5f, 2f)
            }
        }
        if (diveQueued) {
            diveQueued = false
            if (grounded && slide <= 0f) {
                slide = 0.5f; dive = 0.5f
            }
        }
        if (slide > 0f) slide = max(0f, slide - dt)
        if (dive > 0f) dive = max(0f, dive - dt)
        if (invuln > 0f) invuln = max(0f, invuln - dt)

        if (comboT > 0f) {
            comboT -= dt
            if (comboT <= 0f) {
                combo = 0
                mult = 1
            }
        }

        syncPlayer()
        checkPads()
        collide()
        collectPickups(dt)
        collectGates()
        emitTrail(dt)
        emitPetals(dt)

        if ((power["rainbowDash"] ?: 0f) > 0f) {
            rainbowT -= dt
            if (rainbowT <= 0f) {
                rainbowT = 0.09f
                particles.burst(playerX, playerY + 0.35f, playerZ + 0.45f, 3, listOf(0xff6fb0, 0xffd34a, 0x6fe0a8, 0x6fc8ff, 0xc6a8ff), 1.2f, 0.5f, 0.45f, 0.6f)
            }
        }

        if (playerY < -6f) {
            die("fall")
            return
        }

        if (specialCd > 0f) specialCd = max(0f, specialCd - dt)

        wildT -= dt
        if (wildT <= 0f) {
            wildT = 210f + rng.nextFloat() * 90f
            catchWild()
        }

        if (skill == "Frost Shield" && !frostShieldApplied) {
            frostShieldApplied = true
            if ((power["shield"] ?: 0f) < 4f) power["shield"] = 4f
        }

        score = distance.toInt() * 4 + pickupPoints + gateCount * 250 + shards * 400
        missionTick += dt
        if (missionTick > 2f) {
            missionTick = 0f
            announceMissions(save.missionProgress("distance", distance.toInt(), maxMode = true))
        }
        emitHudState()
    }

    private fun maxJumps(): Int {
        if ((power["infiniteJump"] ?: 0f) > 0f) return 999
        return if (skill == "Double Jump" || skill == "Celestial Flight") 3 else 2
    }

    private fun computeSupportY(): Float {
        var floor = 0f
        val p = world.pieceAt(playerS)
        if (p != null && p.gapS0 >= 0f && playerS >= p.gapS0 + 0.18f && playerS <= p.gapS1 - 0.18f) {
            val safe = p.gapSafeLane
            if (safe == null || abs(lanePos - safe * WorldGenerator.LANE_W) > WorldGenerator.LANE_W * 0.56f) {
                floor = -18f
            }
        }
        for (pl in world.platforms) {
            if (pl.lane != null && abs(lanePos - pl.lane * WorldGenerator.LANE_W) > pl.width * 0.58f) continue
            if (pl.hasRamp && playerS >= pl.s0 - 2.3f && playerS < pl.s0) {
                val frac = ((playerS - (pl.s0 - 2.3f)) / 2.3f).coerceIn(0f, 1f)
                val rampY = pl.y * frac
                if (playerY >= rampY - 0.45f && vy <= 2.5f) {
                    floor = max(floor, rampY)
                }
                continue
            }
            if (playerS < pl.s0 - 0.35f || playerS > pl.s1 + 0.35f) continue
            if (playerY >= pl.y - 0.42f && (vy <= 2.5f || playerY >= pl.y - 0.16f)) {
                floor = max(floor, pl.y)
            }
        }
        return floor
    }

    private fun checkPads() {
        for (pad in world.pads) {
            if (pad.cooldown > 0f) continue
            if (abs(pad.s - playerS) > 1.15f) continue
            if (abs(pad.lane * WorldGenerator.LANE_W - lanePos) > 1.18f) continue
            if (abs(playerY - pad.y) > 1.25f) continue
            pad.cooldown = 0.55f
            when (pad.kind) {
                PadKind.BOUNCE -> {
                    vy = if (airDiveActive) SPRING_V * 1.26f else SPRING_V * 1.14f
                    grounded = false
                    coyoteT = 0f
                    jumps = 1
                    spinT = 0.34f
                    airDiveActive = false
                    squash = 1.24f
                    pickupPoints += 25
                    onPlaySound("bounce", 1.04f, 0.92f)
                    particles.burst(pad.x, pad.y + 0.3f, pad.z, 18, listOf(0xffd34a, 0xffffff, 0xff9ecf), 4.2f, 0.75f, 0.65f, -2f)
                }
                PadKind.BOOST -> {
                    power["dash"] = max(power["dash"] ?: 0f, 2.2f)
                    invuln = max(invuln, 0.7f)
                    pickupPoints += 35
                    onPlaySound("boost", 1.02f, 0.9f)
                    particles.burst(pad.x, pad.y + 0.3f, pad.z, 16, listOf(0x6fe8ff, 0xffffff, 0xffd34a), 4.0f, 0.7f, 0.55f, -1.5f)
                }
            }
        }
    }

    private fun groundPoundImpact() {
        shake = max(shake, 0.3f)
        squash = 0.68f
        var smashed = 0
        for (o in world.obstacles) {
            if (o.cleared || o.kind == ObstacleKind.PIT) continue
            if (abs(o.s - playerS) > 2.3f) continue
            if (o.lane != null && abs(o.lane * WorldGenerator.LANE_W - lanePos) > WorldGenerator.LANE_W * 0.75f) continue
            smash(o)
            smashed++
        }
        onPlaySound("smash", 0.85f, 0.95f)
        particles.burst(playerX, playerY + 0.15f, playerZ, 20, listOf(0x8ff0ff, 0xffffff, 0xffd36e), 4.8f, 0.75f, 0.65f, -1.5f)
        if (smashed > 0) toast("STOMP · +${smashed * 25}", "good")
    }

    private fun enterMode(next: String) {
        val prev = mode
        mode = next
        when (next) {
            "zip" -> {
                zipOff = false; lane = 0; lanePos = 0f; grounded = false; vy = 0f
                toast("ZIP LINE · SWIPE UP TO DROP", "good")
                onPlaySound("coin", 1.4f, 0.6f)
            }
            "cart" -> {
                lane = 0; lanePos = 0f
                toast("MINE CART · HOLD ON", "good")
                shake = max(shake, 0.35f)
                onPlaySound("jump", 0.8f, 0.7f)
            }
            "water" -> {
                toast("RAPIDS · STEER!", "good")
                onPlaySound("jump", 1.2f, 0.5f)
                particles.burst(playerX, 0.2f, playerZ, 18, listOf(0x8ff0ff, 0xffffff, 0x5fd8e8), 3.4f, 0.7f, 0.7f, -3f)
            }
            else -> if (prev == "zip") {
                zipOff = false; grounded = false; vy = 0f
            }
        }
    }

    private fun land() {
        val impact = min(1f, abs(vy) / 14f)
        vy = 0f
        squash = 1f - impact * 0.24f
        if (impact > 0.18f) {
            onPlaySound("land", 0.94f + impact * 0.16f, (0.45f + impact * 0.45f).coerceAtMost(0.9f))
        }
        if (impact > 0.35f) {
            particles.burst(playerX, 0.08f, playerZ, 8, listOf(0xffffff, 0xd9f7e4), 1.8f, 0.55f, 0.45f, -1.5f)
        }
    }

    private fun missTurn() {
        hearts = max(0, hearts - 1)
        invuln = max(invuln, 1.6f)
        slowT = max(slowT, 0.65f)
        shake = 0.9f
        squash = 0.8f
        combo = 0; comboT = 0f; mult = 1
        chaseGap = max(2.6f, chaseGap - 2.4f)
        damageSeq++
        toast(if (hearts > 0) "MISSED THE TURN · -1 ♥" else "MISSED THE TURN", "bad")
        onPlaySound("hit", 0.95f, 0.95f)
        particles.burst(playerX, playerY + 0.7f, playerZ, 26, listOf(0xff5f8f, 0xffffff, 0xffb0c4), 4.4f, 0.8f, 0.8f, -4f)
        if (hearts <= 0) die("hit")
    }

    private fun collide() {
        if (mode == "zip" && !zipOff) return
        if (invuln > 0f) return
        for (o in world.obstacles) {
            if (o.cleared) continue
            val ds = o.s - playerS
            if (ds > 0.85f || ds < -1.3f) continue
            if (o.lane != null && abs(o.lane * WorldGenerator.LANE_W - lanePos) > WorldGenerator.LANE_W * 0.52f) continue

            val shieldActive = (power["shield"] ?: 0f) > 0f
            if (o.kind != ObstacleKind.PIT && (boardActive || (power["rocket"] ?: 0f) > 0f || shieldActive)) {
                smash(o, shieldSmash = shieldActive && !boardActive && (power["rocket"] ?: 0f) <= 0f)
                continue
            }
            if (o.kind == ObstacleKind.PIT) {
                if (playerY < 0.6f) {
                    particles.burst(playerX, playerY + 0.3f, playerZ, 34, listOf(0x8ff0ff, 0xffffff, 0x8f7ad6), 5.5f, 1.0f, 0.9f, -3f)
                    die("fall")
                    return
                }
                continue
            }
            val bodyTop = playerY + (if (slide > 0f) 0.6f else 1.1f)
            if (o.kind == ObstacleKind.HURDLE && (playerY in 0.42f..0.94f || jumpBufferT > 0f)) {
                // Mario Run stylish auto-vault over hurdle edge
                o.cleared = true
                vy = max(vy, JUMP_V * 0.72f)
                grounded = false
                jumps = 1
                spinT = 0.30f
                jumpBufferT = 0f
                pickupPoints += 30
                particles.burst(o.x, 0.85f, o.z, 12, listOf(0xffe9a8, 0xffffff, 0xff9ecf), 3.4f, 0.7f, 0.55f, -2f)
                onPlaySound("vault", 1.05f, 0.85f)
                toast("VAULT! +30", "good")
                continue
            }
            if (o.kind == ObstacleKind.BRANCH) {
                if (bodyTop > 1.05f && playerY < 2.4f) {
                    damage(o); return
                }
                continue
            }
            if (o.kind == ObstacleKind.BLOCK || o.kind == ObstacleKind.BOULDER) {
                if (playerY < 1.75f) {
                    damage(o); return
                }
                continue
            }
            if (playerY < o.height + 0.12f) {
                damage(o); return
            }
        }
    }

    private fun smash(o: WorldObstacle, shieldSmash: Boolean = false) {
        o.cleared = true
        val colors = if (shieldSmash) {
            listOf(0x5ee8ff, 0xffffff, 0xa8f4ff)
        } else {
            listOf(0xffd34a, 0xffffff, 0xff9ecf)
        }
        particles.burst(o.x, 0.8f, o.z, 18, colors, 4.6f, 0.85f, 0.65f, -3f)
        onPlaySound("smash", 0.98f + rng.nextFloat() * 0.12f, 0.85f)
        pickupPoints += 25
        shake = max(shake, 0.25f)
        if (shieldSmash) {
            toast("SHIELD SMASH · +25", "good")
        }
    }

    private fun damage(o: WorldObstacle) {
        if (invuln > 0f) return
        if ((power["shield"] ?: 0f) > 0f) {
            smash(o, shieldSmash = true)
            return
        }
        if (boardActive) {
            boardActive = false; boardT = 0f; boardUsed = true
            invuln = 1.6f; shake = 0.8f
            toast("BOARD CRACKED", "bad")
            particles.burst(o.x, 0.7f, o.z, 26, listOf(0xffb3d4, 0xffffff, 0xff6fa8), 4.6f, 0.9f, 0.8f, -3f)
            onPlaySound("smash", 1.15f, 0.9f)
            return
        }
        invuln = 1.6f
        slowT = max(slowT, 0.55f)
        shake = 0.95f; squash = 0.84f
        combo = 0; comboT = 0f; mult = 1
        chaseGap = max(2.4f, chaseGap - 2.1f)
        hearts = max(0, hearts - 1)
        damageSeq++
        toast("-1 ♥", "bad")
        onPlaySound("hit", 1.0f, 0.92f)
        particles.burst(o.x, 0.7f, o.z, 20, listOf(0xff5f8f, 0xffffff, 0xffb0c4), 4f, 0.7f, 0.7f, -5f)
        if (hearts <= 0) die("hit")
    }

    private fun collectPickups(dt: Float) {
        val magnetActive = (power["magnet"] ?: 0f) > 0f
        val passiveMagnet = magnetised || skill == "Sweet Attraction"
        val pullRange = when {
            magnetActive -> 14.5f
            passiveMagnet -> 4.6f
            else -> 0f
        }
        val targetY = playerY + 0.65f
        for (pk in world.pickups) {
            if (pk.taken) continue
            if (pullRange > 0f && (pk.kind == PickupKind.COIN || pk.kind == PickupKind.GEM)) {
                if (pk.s >= playerS - 6.0f && pk.s <= playerS + pullRange) {
                    val dx = playerX - pk.x
                    val dy = targetY - pk.y
                    val dz = playerZ - pk.z
                    val distSq = dx * dx + dy * dy + dz * dz
                    if (distSq < 1.45f * 1.45f) {
                        collect(pk)
                        continue
                    }
                    val dist = sqrt(distSq).coerceAtLeast(0.001f)
                    val pullSpeed = (if (magnetActive) 28f else 15f) + (if (dist < 4f) 10f else 0f)
                    val step = min(1f, (pullSpeed * dt) / dist)
                    pk.x += dx * step
                    pk.y += dy * step
                    pk.z += dz * step
                    if (magnetActive && rng.nextFloat() < 0.14f) {
                        particles.spawn(pk.x, pk.y, pk.z, 0f, 0.4f, 0f, 0xffd84a, 0.22f, 0.65f, 0.6f, 0f)
                    }
                    continue
                }
            }
            if (abs(pk.s - playerS) > 1.05f) continue
            if (abs(pk.lane * WorldGenerator.LANE_W - lanePos) > 1.0f) continue
            if (abs(pk.y - targetY) > 1.3f) continue
            collect(pk)
        }
    }

    private fun collect(pk: WorldPickup) {
        pk.taken = true
        when (pk.kind) {
            PickupKind.GEM -> {
                blossoms += if ((power["crystalBooster"] ?: 0f) > 0f) 2 else 1
                if ((power["collector"] ?: 0f) > 0f) {
                    save.update { it.copy(crystals = it.crystals + 1) }
                }
                addCombo()
                pickupPoints += 20 * mult
                onPlaySound("gem", 0.96f + min(combo, 10) * 0.024f, 0.82f)
                particles.burst(pk.x, pk.y, pk.z, 12, listOf(0xffb3d4, 0xffe0ef, 0xffd36e), 2.6f, 0.65f, 0.6f, -2f)
                announceMissions(save.missionProgress("blossoms", 1))
                save.missionProgress("pickups", 1)
            }
            PickupKind.COIN -> {
                val bonus = 1.0 + teamed.size * 0.06
                val wide = (if ((power["doubleRewards"] ?: 0f) > 0f) 2.0 else 1.0) *
                    (if ((power["luckyStar"] ?: 0f) > 0f) 1.5 else 1.0)
                val mega = if ((power["megaCoin"] ?: 0f) > 0f) 5.0 else 1.0
                val burst = if (skill == "Coin Burst") 1.15 else 1.0
                coins += max(1, (bonus * wide * mega * burst).roundToInt())
                if (mega > 1.0) {
                    particles.burst(pk.x, pk.y, pk.z, 14, listOf(0xffd34a, 0xfff3b0, 0xffffff), 3.4f, 0.9f, 0.6f, -2f)
                }
                if ((power["tripleXp"] ?: 0f) > 0f) {
                    save.addPetXp(save.current.selectedSpecies, 3)
                }
                addCombo()
                pickupPoints += 10 * mult
                onPlaySound("coin", 0.98f + min(combo, 12) * 0.022f, 0.75f)
                particles.burst(pk.x, pk.y, pk.z, 8, listOf(0xffd84a, 0xffffff, 0xfff3b0), 2.4f, 0.6f, 0.5f, -2f)
                announceMissions(save.missionProgress("coins", 1))
                save.missionProgress("pickups", 1)
            }
            PickupKind.POWER -> applyPower(pk.powerKind, pk)
        }
    }

    private fun addCombo() {
        combo++
        comboT = 3.2f
        mult = min(8, 1 + combo / 10)
    }

    private fun applyPower(kind: String, pk: WorldPickup) {
        val def = HollowUniverse.POWERUPS[kind] ?: return
        val colorInt = def.color.removePrefix("#").toInt(16)
        particles.burst(pk.x, pk.y, pk.z, 22, listOf(colorInt, 0xffffff), 3.6f, 0.9f, 0.8f, -1f)
        onPlaySound("powerup", 1.0f, 0.92f)
        when (kind) {
            "warp" -> {
                power["warp"] = def.duration
                playerS += 55f
                distance = playerS
                invuln = max(invuln, 1.2f)
                world.update(playerS)
                world.clearAhead(playerS - 4f, 10f)
                syncPlayer()
                toast("GALAXY WARP · +55m", "good")
                particles.burst(playerX, playerY + 0.7f, playerZ, 34, listOf(0xa89aff, 0xffffff, 0xffd6ff), 6f, 1f, 1f, -1f)
            }
            "rocket" -> {
                power["rocket"] = def.duration
                invuln = max(invuln, def.duration)
                vy = JUMP_V * 1.15f
                grounded = false
                toast(def.name.uppercase(), "good")
            }
            "berry" -> {
                var cleared = 0
                for (o in world.obstacles) {
                    if (o.cleared || o.s < playerS - 2f || o.s > playerS + 26f) continue
                    smash(o)
                    cleared++
                }
                shake = max(shake, 0.5f)
                toast(if (cleared > 0) "BOOMBERRY · $cleared CLEARED" else "BOOMBERRY · BOOM!", "good")
            }
            "freeze" -> {
                power["freeze"] = def.duration
                slowT = max(slowT, def.duration)
                toast(def.name.uppercase(), "good")
            }
            "dash" -> {
                power["dash"] = def.duration
                power["boost"] = max(power["boost"] ?: 0f, def.duration)
                invuln = max(invuln, 1.2f)
                toast(def.name.uppercase(), "good")
            }
            "magnet" -> {
                power["magnet"] = def.duration
                toast("COIN MAGNET · PULLING COINS!", "good")
                particles.burst(playerX, playerY + 0.7f, playerZ, 26, listOf(0xff5f9e, 0xffd84a, 0xffffff), 4.6f, 0.9f, 0.8f, -1f)
            }
            "shield" -> {
                power["shield"] = def.duration
                toast("STAR SHIELD · INVINCIBLE!", "good")
                particles.burst(playerX, playerY + 0.7f, playerZ, 28, listOf(0x5ee8ff, 0xffffff, 0xa8f4ff), 4.8f, 0.95f, 0.85f, -1f)
            }
            else -> {
                power[kind] = def.duration
                toast(def.name.uppercase(), "good")
            }
        }
    }

    private fun collectGates() {
        for (g in world.gates) {
            if (g.passed || playerS < g.s) continue
            g.passed = true
            gateCount++
            hearts = min(START_HEARTS, hearts + 1)
            blossoms += 3
            biome = (biome + 1) % HollowUniverse.BIOMES.size
            save.visitRealm(biome)
            val b = world.setBiome(biome)
            onBiomeVisualChanged?.invoke(b)
            realmShiftSeq++

            val cleared = save.current.mastery[b.id] ?: 0
            val bossId = if (cleared > 0 && b.bossAlt != null) b.bossAlt else b.boss
            val boss = HollowUniverse.BOSSES[bossId]
            if (boss != null) {
                val mine = activeSpecies.element
                val edge = HollowUniverse.elementEdge(mine, boss.element)
                val gain = if (edge > 0) 2 else 1
                shards += gain
                bossCount++
                save.update { d ->
                    val nextMastery = d.mastery.toMutableMap().apply { put(b.id, cleared + 1) }
                    d.copy(
                        mastery = nextMastery,
                        bosses = d.bosses + 1,
                        crystals = d.crystals + gain,
                        realm = max(d.realm, biome),
                    )
                }
                val tag = when {
                    edge > 0 -> "WEAK POINT · +2 SHARDS"
                    edge < 0 -> "RESISTED · +1 SHARD"
                    else -> "+1 SHARD"
                }
                toast("${boss.name.uppercase()} · PHASE ${boss.phases} · $tag", "good")
                announceMissions(save.missionProgress("boss", 1))
            } else {
                save.update { d -> d.copy(realm = max(d.realm, biome)) }
                toast("${b.name.uppercase()} · +3", "good")
            }
            weather = null; weatherT = 0f
            onPlaySound("portal", 1.0f, 0.95f)
            shake = 0.4f
            particles.burst(playerX, playerY + 1.2f, playerZ - 1f, 46, listOf(0xffb3e0, 0xffffff, 0xffd36e, 0xbfa8ff), 6f, 1.1f, 1.2f, -1.5f)
            announceMissions(save.missionProgress("gates", 1))
            _uiState.value = _uiState.value.copy(
                realmShift = RealmShiftEvent(realmShiftSeq, biome + 1, b.name, b.grass, b.crystal)
            )
        }
    }

    private fun tickRealm(dt: Float) {
        val realm = HollowUniverse.BIOMES[biome % HollowUniverse.BIOMES.size]
        if (weather == null) {
            weather = realm.weather.firstOrNull()
            weatherT = 0f
        }
        weatherT += dt
        if (weatherT > 28f) {
            weatherT = 0f
            val list = realm.weather
            if (list.isNotEmpty()) {
                val idx = list.indexOf(weather)
                weather = list[(idx + 1) % list.size]
                toast("WEATHER · ${weather!!.uppercase()}", "good")
            }
        }
    }

    private fun catchWild() {
        val luck = 1.0 + biome * 0.18 + (if ((power["luckyStar"] ?: 0f) > 0f) 1.8 else 0.0)
        val wild = HollowUniverse.rollWild(biome, luck, rng)
        val fresh = save.catchPuffle(wild.id)
        wildCount++
        pickupPoints += 150
        toast(if (fresh) "WILD ${wild.name.uppercase()} EGG FOUND!" else "${wild.name.uppercase()} SPOTTED", "good")
        onPlaySound("coin", 1.32f, 1f)
        particles.burst(playerX, playerY + 1.2f, playerZ - 2f, 32, listOf(0xffffff, 0xffd6ee, 0xbfa8ff, 0x8ff0ff), 4.6f, 1.05f, 1.15f, -1f)
        announceMissions(save.missionProgress("wild", 1))
    }

    private fun emitTrail(dt: Float) {
        trailT -= dt
        if (trailT > 0f) return
        trailT = 0.03f
        val trail = Catalog.getTrail(save.current.selectedTrail)
        val color = trail.colors[rng.nextInt(trail.colors.size)]
        particles.spawn(
            playerX + (rng.nextFloat() - 0.5f) * 0.5f,
            playerY + 0.1f + rng.nextFloat() * 0.22f,
            playerZ + 0.4f + rng.nextFloat() * 0.4f,
            (rng.nextFloat() - 0.5f) * 0.5f,
            0.25f + rng.nextFloat() * 0.45f,
            0.6f + rng.nextFloat() * 0.6f,
            color, 0.14f + rng.nextFloat() * 0.12f, 0.62f, -0.4f, 2.2f,
        )
    }

    private fun emitPetals(dt: Float) {
        petalT -= dt
        if (petalT > 0f) return
        val w = HollowUniverse.WEATHERS[weather]
        val density = w?.density ?: 1f
        petalT = 0.11f / max(0.4f, density)
        val c1 = (w?.color ?: "#ffd6ee").removePrefix("#").toInt(16)
        val c2 = (w?.accent ?: "#ffffff").removePrefix("#").toInt(16)
        particles.spawn(
            playerX + (rng.nextFloat() - 0.5f) * 16f,
            playerY + rng.nextFloat() * 5f - 0.5f,
            playerZ - 4f - rng.nextFloat() * 22f,
            (rng.nextFloat() - 0.5f) * 0.8f,
            -0.35f - rng.nextFloat() * 0.5f,
            0.4f,
            if (rng.nextFloat() < 0.6f) c1 else c2,
            0.15f + rng.nextFloat() * 0.12f, 3.2f, 0f, 0.2f,
        )
    }

    private fun die(reason: String) {
        if (state != GamePhase.PLAYING) return
        state = GamePhase.DEAD
        deathReason = reason
        deadT = 0f
        overShown = false
        onPlaySound("gameover", 1.0f, 0.9f)
        val dist = floor(distance).toInt()
        newBest = dist > save.current.best
        save.update { d ->
            d.copy(
                best = max(d.best, dist),
                bestScore = max(d.bestScore, score),
                runs = d.runs + 1,
                totalDistance = d.totalDistance + dist,
            )
        }
        creditPlayTime()
        save.visitRealm(biome)
        bankRun()
        save.recordRun(save.current.selectedSpecies, dist, score, coins, gateCount)
        val newAch = save.checkAchievements()
        for ((_, label) in newAch) toast("ACHIEVEMENT · ${label.uppercase()}", "good")
        for (m in save.checkMilestones()) toast("COLLECTION MILESTONE · ${m.label.uppercase()} · +${m.reward.coins} STARS", "good")
        emitHudState()
    }

    private fun stepDead(dt: Float) {
        deadT += dt
        if (deathReason == "fall") {
            vy -= GRAVITY * 0.7f * dt
            playerY = max(-40f, playerY + vy * dt)
        } else {
            speed = max(0f, speed - dt * 10f)
            playerS += speed * dt * 0.35f
        }
        syncPlayer()
        if (!overShown && deadT > 0.9f) {
            overShown = true
            emitHudState(
                gameOver = GameOverInfo(
                    distance = floor(distance).toInt(),
                    blossoms = blossoms,
                    coins = coins,
                    score = score,
                    gates = gateCount,
                    newBest = newBest,
                    canRevive = deathReason != "fall" && !revived && save.current.keys > 0,
                    keys = save.current.keys,
                    deathReason = deathReason,
                )
            )
        }
        if (deathReason == "fall" && deadT >= 5.1f) {
            bankRun()
            levelPinnedForStart = false
            save.setStartRealm(pickNextLevelIndex(save.current.startRealm))
            state = GamePhase.TITLE
            resetRun()
            snapCamera()
        }
    }

    private fun bankRun() {
        val addCoins = coins - bankedCoins
        val addBlossoms = blossoms - bankedBlossoms
        val addGates = gateCount - bankedGates
        val addShards = shards - bankedShards
        if (addCoins != 0 || addBlossoms != 0 || addGates != 0 || addShards != 0) {
            save.update { d ->
                d.copy(
                    coins = d.coins + addCoins,
                    blossoms = d.blossoms + addBlossoms,
                    gates = d.gates + addGates,
                    shards = d.shards + addShards,
                    totalCoins = d.totalCoins + addCoins,
                )
            }
        }
        if (distance > 20f) {
            val xp = floor((distance - bankedDist) / 5f).toInt()
            if (xp > 0) {
                for (id in teamed) save.addPetXp(id, xp)
            }
            bankedDist = distance
        }
        bankedCoins = coins
        bankedBlossoms = blossoms
        bankedGates = gateCount
        bankedShards = shards
    }

    private fun creditPlayTime() {
        val elapsed = floor(runTime - timeCredited).toInt()
        if (elapsed >= 1) {
            timeCredited = runTime
            save.addPlayTime(elapsed)
        }
    }

    private fun announceMissions(list: List<DailyMission>) {
        for (m in list) {
            val parts = buildList {
                if (m.rewardCoins > 0) add("${m.rewardCoins} stars")
                if (m.rewardBlossoms > 0) add("${m.rewardBlossoms} gems")
                if (m.rewardKeys > 0) add("${m.rewardKeys} token")
                if (m.rewardShards > 0) add("${m.rewardShards} shards")
                if (m.rewardDust > 0) add("${m.rewardDust} dust")
            }
            toast("MISSION · ${parts.joinToString(" + ")}", "good")
        }
    }

    private fun syncPlayer() {
        val f = world.frameAt(playerS)
        faceYaw = f.yaw
        playerX = f.x + f.rx * lanePos
        playerZ = f.z + f.rz * lanePos
    }

    fun snapCamera() {
        val t = cameraTargets()
        camPosX = t[0]; camPosY = t[1]; camPosZ = t[2]
        camLookX = t[3]; camLookY = t[4]; camLookZ = t[5]
    }

    private fun cameraTargets(): FloatArray {
        val f = world.frameAt(playerS)
        if (state == GamePhase.TITLE) {
            val swing = sin(time * 0.26f) * 0.8f
            return floatArrayOf(
                playerX - f.fx * 4.6f + f.rx * (2.1f + swing),
                2.4f,
                playerZ - f.fz * 4.6f + f.rz * (2.1f + swing),
                playerX, 0.85f, playerZ,
            )
        }
        val zip = mode == "zip" && !zipOff
        val back = if (zip) 8.8f else 7.4f
        val up = if (zip) 3.1f else 3.5f
        val ahead = 11f
        return floatArrayOf(
            playerX - f.fx * back + f.rx * 0.35f,
            up + playerY * (if (zip) 0.8f else 0.22f),
            playerZ - f.fz * back + f.rz * 0.35f,
            playerX + f.fx * ahead,
            1.15f + playerY * (if (zip) 0.45f else 0.3f),
            playerZ + f.fz * ahead,
        )
    }

    private fun updateCamera(dt: Float) {
        val t = cameraTargets()
        val s1 = 1f - exp(-dt * 7f)
        val s2 = 1f - exp(-dt * 9f)
        camPosX += (t[0] - camPosX) * s1
        camPosY += (t[1] - camPosY) * s1
        camPosZ += (t[2] - camPosZ) * s1
        camLookX += (t[3] - camLookX) * s2
        camLookY += (t[4] - camLookY) * s2
        camLookZ += (t[5] - camLookZ) * s2
        if (shake > 0.001f) {
            val s = shake * shake * 0.55f
            camPosX += (rng.nextFloat() - 0.5f) * s
            camPosY += (rng.nextFloat() - 0.5f) * s
        }
    }

    private fun emitHudState(gameOver: GameOverInfo? = _uiState.value.gameOver) {
        val activePowers = HollowUniverse.POWERUPS.entries.mapNotNull { (k, def) ->
            if (k == "berry") return@mapNotNull null
            val rem = power[k] ?: 0f
            if (rem <= 0f || def.duration <= 0f) return@mapNotNull null
            PowerTimerUi(
                id = k,
                label = def.name.split(' ').getOrElse(1) { def.name },
                icon = def.icon,
                colorHex = def.color,
                fraction = (rem / def.duration).coerceIn(0f, 1f),
            )
        }
        val up = if (state == GamePhase.PLAYING) world.upcomingTurn(playerS) else null
        _uiState.value = _uiState.value.copy(
            phase = state,
            hearts = hearts,
            score = score,
            mult = mult,
            dist = floor(distance).toInt(),
            runCoins = coins,
            runBlossoms = blossoms,
            boardStatus = if (boardActive) "active" else if (boardUsed) "used" else "ready",
            powers = activePowers,
            turnHintDir = up?.dir ?: 0,
            turnHintNear = (up?.dist ?: 99f) < 9f,
            turnHintArmed = up != null && turnArmed == up.dir,
            damageFlashSeq = damageSeq,
            gameOver = gameOver,
            levelIndex = biome,
            levelName = HollowUniverse.BIOMES[biome % HollowUniverse.BIOMES.size].name,
            patternName = world.activePatternName,
        )
    }

    private fun damp(current: Float, target: Float, lambda: Float, dt: Float): Float {
        return current + (target - current) * (1f - exp(-lambda * dt))
    }
}
