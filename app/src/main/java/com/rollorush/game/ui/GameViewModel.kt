package com.rollorush.game.ui

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import com.rollorush.game.audio.SoundEngine
import com.rollorush.game.data.Catalog
import com.rollorush.game.data.HollowUniverse
import com.rollorush.game.data.PlinkoResult
import com.rollorush.game.data.RewardBundle
import com.rollorush.game.data.SaveData
import com.rollorush.game.data.SaveRepository
import com.rollorush.game.engine.GameEngine
import com.rollorush.game.engine.GamePhase
import com.rollorush.game.engine.HudUiState
import com.rollorush.game.engine.RunnerRenderer
import com.rollorush.game.ui.screens.HatchTarget
import com.rollorush.game.ui.screens.PlinkoBucketKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.asin
import kotlin.random.Random

class GameViewModel(app: Application) : AndroidViewModel(app), SensorEventListener {

    val save = SaveRepository(app)
    val sound = SoundEngine(app)
    val engine = GameEngine(save) { name, rate, gain ->
        sound.play(name, rate, gain)
    }
    val renderer = RunnerRenderer(app, engine)

    val saveState: StateFlow<SaveData> = save.state
    val hudState: StateFlow<HudUiState> = engine.uiState

    private val _sheetOpen = MutableStateFlow(false)
    val sheetOpen: StateFlow<Boolean> = _sheetOpen.asStateFlow()

    private val _activeTab = MutableStateFlow("characters")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    private val _detailSpeciesId = MutableStateFlow<String?>(null)
    val detailSpeciesId: StateFlow<String?> = _detailSpeciesId.asStateFlow()

    private val _plinkoPopup = MutableStateFlow<PlinkoResult?>(null)
    val plinkoPopup: StateFlow<PlinkoResult?> = _plinkoPopup.asStateFlow()

    private val _plinkoOpen = MutableStateFlow(false)
    val plinkoOpen: StateFlow<Boolean> = _plinkoOpen.asStateFlow()

    private val _hatchTarget = MutableStateFlow<HatchTarget?>(null)
    val hatchTarget: StateFlow<HatchTarget?> = _hatchTarget.asStateFlow()

    private val sensorManager = app.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var tiltSign = 0
    private var tiltRegistered = false

    init {
        save.recordDayPlayed()
        syncTiltListener(save.current.controlMode)
    }

    fun play() = engine.start()
    fun again() = engine.start()
    fun home() = engine.home()
    fun revive() = engine.revive()
    fun pause() = engine.pause()
    fun resume() = engine.resume()
    fun quitRun() = engine.quitRun()
    fun jump() = engine.requestJump()
    fun jumpPress() = engine.requestJumpPress()
    fun jumpRelease() = engine.requestJumpRelease()
    fun slide() = engine.requestSlide()
    fun swipe(x: Int, y: Int) = engine.swipe(x, y)
    fun changeLane(dir: Int) = engine.changeLane(dir)
    fun deployBoard() = engine.deployBoard()
    fun useSpecial() = engine.useSpecial()
    fun playPegChime(rate: Float) = sound.play("coin", rate, 0.72f)

    fun selectLevel(index: Int, startNow: Boolean = false) {
        val clamped = index.coerceIn(0, HollowUniverse.BIOMES.lastIndex)
        if (startNow) {
            _detailSpeciesId.value = null
            _sheetOpen.value = false
        }
        engine.selectLevel(clamped, startNow)
        renderer.markThemeDirty()
        val biomeName = HollowUniverse.BIOMES[clamped].name
        engine.showToast("LEVEL ${clamped + 1} · ${biomeName.uppercase()}", "good")
    }

    fun openPanel(tab: String = "characters") {
        _detailSpeciesId.value = null
        _activeTab.value = tab
        _sheetOpen.value = true
    }

    fun closePanel() {
        _detailSpeciesId.value = null
        _sheetOpen.value = false
    }

    fun selectTab(tab: String) {
        _detailSpeciesId.value = null
        _activeTab.value = tab
    }

    fun openDetail(speciesId: String) {
        _detailSpeciesId.value = speciesId
    }

    fun closeDetail() {
        _detailSpeciesId.value = null
    }

    fun openPlinko() {
        _plinkoOpen.value = true
    }

    fun closePlinko() {
        _plinkoOpen.value = false
    }

    fun startHatch(speciesId: String, source: String = "HATCHERY") {
        _hatchTarget.value = HatchTarget(speciesId, source)
    }

    fun completeHatch(speciesId: String, equip: Boolean) {
        save.hatchSpecies(speciesId, equip)
        val sp = HollowUniverse.getSpecies(speciesId)
        _hatchTarget.value = null
        sound.play("coin", 1.35f, 1f)
        engine.post {
            engine.refreshSpecies()
            engine.refreshPets()
        }
        engine.showToast(
            if (equip) "${sp.name.uppercase()} HATCHED & EQUIPPED!" else "${sp.name.uppercase()} HATCHED!",
            "good",
        )
    }

    fun incubateEgg(rareOnly: Boolean) {
        val id = save.incubateEgg(rareOnly)
        if (id == null) {
            engine.showToast(if (rareOnly) "NEED 8 CRYSTALS" else "NEED 120 STARS", "bad")
            return
        }
        sound.play("coin", 1.2f, 1f)
        _hatchTarget.value = HatchTarget(id, if (rareOnly) "RARE INCUBATOR" else "MYSTERY EGG")
    }

    fun onFeaturedTap() {
        val sp = HollowUniverse.getSpecies(save.current.selectedSpecies)
        when {
            sp.id in save.current.pendingEggs -> startHatch(sp.id, "EGG READY")
            save.owns("species", sp.id) -> {
                save.select("species", sp.id)
                engine.post {
                    engine.refreshSpecies()
                    engine.refreshPets()
                }
            }
            save.buy("species", sp.id, sp.price, sp.currency) -> {
                sound.play("coin", 1.15f, 1f)
                startHatch(sp.id, "NEW CHARACTER")
            }
            else -> {
                openPanel("characters")
                _detailSpeciesId.value = sp.id
            }
        }
    }

    fun buyOrSelect(kind: String, id: String) {
        if (kind == "species" && id in save.current.pendingEggs) {
            startHatch(id, "EGG READY")
            return
        }
        val (name, price, currency) = when (kind) {
            "species" -> HollowUniverse.getSpecies(id).let { Triple(it.name, it.price, it.currency) }
            "trail" -> Catalog.getTrail(id).let { Triple(it.name, it.price, it.currency) }
            else -> Catalog.getBoard(id).let { Triple(it.name, it.price, it.currency) }
        }
        val owned = save.owns(kind, id)
        if (!owned) {
            if (!save.buy(kind, id, price, currency)) {
                engine.showToast("NOT ENOUGH ${currency.uppercase()}", "bad")
                return
            }
            sound.play("coin", 1.25f, 1f)
            if (kind == "species") {
                startHatch(id, "NEW CHARACTER")
                return
            }
            engine.showToast("${name.uppercase()} UNLOCKED", "good")
        } else {
            save.select(kind, id)
        }
        if (kind == "species") {
            engine.post {
                engine.refreshSpecies()
                engine.refreshPets()
            }
        }
    }

    fun toggleTeam(id: String): Boolean {
        val ok = save.toggleTeam(id)
        if (ok) {
            engine.post { engine.refreshPets() }
        } else {
            engine.showToast("TEAM IS FULL (5)", "bad")
        }
        return ok
    }

    fun setStartRealm(index: Int) {
        selectLevel(index, startNow = false)
    }

    fun claimGift() {
        val reward = save.claimGift() ?: return
        sound.play("coin", 1.15f, 1f)
        engine.showToast("DAILY GIFT · ${reward.coins} STARS + ${reward.blossoms} CRYSTALS + ${reward.keys} TOKEN", "good")
    }

    fun claimSeason() {
        val season = save.claimSeason() ?: return
        sound.play("coin", 1.15f, 1f)
        engine.showToast("${season.emoji} ${season.name.uppercase()} · ${season.reward.coins} STARS + ${season.reward.blossoms} CRYSTALS", "good")
    }

    fun cycleTimeOfDay() {
        val tod = save.cycleTimeOfDay()
        renderer.markThemeDirty()
        engine.showToast("TIME OF DAY · ${tod.uppercase()}", "good")
    }

    fun resolvePlinkoBucket(bucket: PlinkoBucketKind, specialBoost: Boolean) {
        val d = save.current
        val isSpecialBucket = bucket == PlinkoBucketKind.SPECIAL || bucket == PlinkoBucketKind.JACKPOT || specialBoost
        val pool = when {
            isSpecialBucket -> {
                HollowUniverse.SPECIALS.filter { it.id !in d.species && it.id !in d.pendingEggs }
                    .ifEmpty {
                        HollowUniverse.SPECIES.filter { it.id !in d.species && it.id !in d.pendingEggs && it.rarity != "common" }
                    }
                    .ifEmpty { HollowUniverse.SPECIALS }
            }
            bucket == PlinkoBucketKind.RARE -> {
                HollowUniverse.SPECIES.filter { it.id !in d.species && it.id !in d.pendingEggs && it.rarity != "common" }
                    .ifEmpty { HollowUniverse.SPECIES.filter { it.id !in d.species && it.id !in d.pendingEggs } }
                    .ifEmpty { HollowUniverse.SPECIALS }
            }
            else -> {
                HollowUniverse.SPECIES.filter { it.id !in d.species && it.id !in d.pendingEggs }
                    .ifEmpty { HollowUniverse.SPECIES }
            }
        }
        val pick = pool[Random.nextInt(pool.size)]
        val isNew = pick.id !in d.species && pick.id !in d.pendingEggs
        _plinkoOpen.value = false
        if (isNew) {
            save.update { cur ->
                if (pick.id !in cur.species && pick.id !in cur.pendingEggs) {
                    cur.copy(pendingEggs = cur.pendingEggs + pick.id)
                } else {
                    cur
                }
            }
            val src = if (pick.special) "★ SPECIAL PLINKO" else "PLINKO PRIZE"
            sound.play("coin", 1.3f, 1f)
            _hatchTarget.value = HatchTarget(pick.id, src)
            engine.showToast("WON $src EGG!", "good")
        } else {
            val bonus = RewardBundle(
                coins = if (pick.special) 90 else 45,
                blossoms = if (pick.special) 4 else 1,
            )
            save.grant(bonus)
            sound.play("coin", 1.15f, 1f)
            _plinkoPopup.value = PlinkoResult(id = pick.id, name = pick.name, isNew = false)
            engine.showToast("PLINKO · ${pick.name.uppercase()} (+${bonus.coins}★)", "good")
        }
    }

    fun dismissPlinkoPopup() {
        _plinkoPopup.value = null
    }

    fun setControlMode(mode: String) {
        if (mode == "tilt" && accelSensor == null) {
            engine.showToast("TILT NOT SUPPORTED HERE — USE DRAG", "bad")
            return
        }
        val applied = save.setControl(mode)
        syncTiltListener(applied)
        engine.showToast("CONTROLS · ${applied.uppercase()}", "good")
    }

    private fun syncTiltListener(mode: String) {
        if (mode == "tilt" && accelSensor != null) {
            if (!tiltRegistered) {
                sensorManager?.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME)
                tiltRegistered = true
            }
        } else {
            if (tiltRegistered) {
                sensorManager?.unregisterListener(this)
                tiltRegistered = false
            }
            tiltSign = 0
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || save.current.controlMode != "tilt") return
        if (engine.state != GamePhase.PLAYING) {
            tiltSign = 0
            return
        }
        val ax = event.values[0]
        val g = SensorManager.GRAVITY_EARTH
        val sinTheta = (-ax / g).coerceIn(-1f, 1f)
        val deg = Math.toDegrees(asin(sinTheta.toDouble())).toFloat()
        val sign = when {
            abs(deg) < 11f -> 0
            deg < 0f -> -1
            else -> 1
        }
        if (sign == tiltSign) return
        tiltSign = sign
        if (sign != 0) engine.changeLane(sign)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onCleared() {
        super.onCleared()
        if (tiltRegistered) {
            sensorManager?.unregisterListener(this)
            tiltRegistered = false
        }
        sound.release()
    }
}
