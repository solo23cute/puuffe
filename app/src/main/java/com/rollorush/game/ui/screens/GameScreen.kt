package com.rollorush.game.ui.screens

import android.opengl.GLSurfaceView
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rollorush.game.engine.GamePhase
import com.rollorush.game.ui.GameViewModel
import kotlin.math.abs

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val save by viewModel.saveState.collectAsStateWithLifecycle()
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val sheetOpen by viewModel.sheetOpen.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val detailSpeciesId by viewModel.detailSpeciesId.collectAsStateWithLifecycle()
    val plinkoPopup by viewModel.plinkoPopup.collectAsStateWithLifecycle()
    val plinkoOpen by viewModel.plinkoOpen.collectAsStateWithLifecycle()
    val hatchTarget by viewModel.hatchTarget.collectAsStateWithLifecycle()

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            preserveEGLContextOnPause = true
            setRenderer(viewModel.renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    if (viewModel.engine.state == GamePhase.PLAYING) {
                        viewModel.pause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = !sheetOpen && !plinkoOpen && hatchTarget == null && plinkoPopup == null && (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED)) {
        when (hud.phase) {
            GamePhase.PLAYING -> viewModel.pause()
            GamePhase.PAUSED -> viewModel.resume()
            else -> Unit
        }
    }

    val swipeXThresholdPx = with(density) { 24.dp.toPx() }
    val swipeYThresholdPx = with(density) { 28.dp.toPx() }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 3D OpenGL ES 2.0 Scene
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize(),
        )

        // Playfield Touch Gestures (Active during PLAYING beneath HUD buttons)
        if (hud.phase == GamePhase.PLAYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(save.controlMode) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startPos = down.position
                            val startMs = SystemClock.uptimeMillis()
                            var swiped = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    if (!swiped && (SystemClock.uptimeMillis() - startMs) < 280L) {
                                        val now = SystemClock.uptimeMillis()
                                        if (now - lastTapMs < 270L) {
                                            viewModel.useSpecial()
                                        } else {
                                            viewModel.jump()
                                        }
                                        lastTapMs = now
                                    }
                                    break
                                }
                                if (!swiped) {
                                    val dx = change.position.x - startPos.x
                                    val dy = change.position.y - startPos.y
                                    if (abs(dx) > swipeXThresholdPx && abs(dx) >= abs(dy)) {
                                        viewModel.swipe(if (dx > 0f) 1 else -1, 0)
                                        swiped = true
                                    } else if (abs(dy) > swipeYThresholdPx && abs(dy) > abs(dx)) {
                                        viewModel.swipe(0, if (dy > 0f) 1 else -1)
                                        swiped = true
                                    }
                                }
                            }
                        }
                    }
            )
        }

        // Damage flash vignette
        DamageFlashOverlay(flashSeq = hud.damageFlashSeq)

        // Realm transition full-screen banner
        RealmShiftBanner(event = hud.realmShift)

        // Title Screen Overlay
        if (hud.phase == GamePhase.TITLE && !sheetOpen) {
            TitleOverlay(
                save = save,
                saveRepo = viewModel.save,
                currentLevelIndex = hud.levelIndex,
                onPlay = { viewModel.play() },
                onFeaturedTap = { viewModel.onFeaturedTap() },
                onOpenPanel = { tab -> viewModel.openPanel(tab) },
                onSelectLevel = { idx -> viewModel.selectLevel(idx, startNow = false) },
                onHatchery = {
                    val firstEgg = save.pendingEggs.firstOrNull()
                    if (firstEgg != null) {
                        viewModel.startHatch(firstEgg, "EGG READY")
                    } else {
                        viewModel.openPanel("hatchery")
                    }
                },
                onClaimGift = { viewModel.claimGift() },
                onClaimSeason = { viewModel.claimSeason() },
                onCycleTod = { viewModel.cycleTimeOfDay() },
                onPlinko = { viewModel.openPlinko() },
            )
        }

        // Gameplay HUD
        if (hud.phase == GamePhase.PLAYING) {
            HudOverlay(
                hud = hud,
                controlMode = save.controlMode,
                onPause = { viewModel.pause() },
                onLeft = { viewModel.changeLane(-1) },
                onRight = { viewModel.changeLane(1) },
                onBoard = { viewModel.deployBoard() },
                onSlide = { viewModel.slide() },
                onJump = { viewModel.jump() },
                onJumpPress = { viewModel.jumpPress() },
                onJumpRelease = { viewModel.jumpRelease() },
            )
        }

        // Pause Modal
        if (hud.phase == GamePhase.PAUSED) {
            PauseDialog(
                missions = save.missions,
                onResume = { viewModel.resume() },
                onQuit = { viewModel.quitRun() },
            )
        }

        // Game Over Modal
        if (hud.phase == GamePhase.DEAD && hud.gameOver != null) {
            GameOverDialog(
                info = hud.gameOver!!,
                onRevive = { viewModel.revive() },
                onAgain = { viewModel.again() },
                onHome = { viewModel.home() },
            )
        }

        // Collection / Shop / Hatchery / Levels / Profile Sheet
        if (sheetOpen) {
            CollectionSheet(
                save = save,
                saveRepo = viewModel.save,
                activeTab = activeTab,
                detailSpeciesId = detailSpeciesId,
                onSelectTab = { viewModel.selectTab(it) },
                onClose = { viewModel.closePanel() },
                onOpenDetail = { viewModel.openDetail(it) },
                onCloseDetail = { viewModel.closeDetail() },
                onBuyOrSelect = { kind, id -> viewModel.buyOrSelect(kind, id) },
                onToggleTeam = { viewModel.toggleTeam(it) },
                onEnterLevel = { idx -> viewModel.selectLevel(idx, startNow = true) },
                onOpenHatchery = { id -> viewModel.startHatch(id, "HATCHERY") },
                onIncubateEgg = { rare -> viewModel.incubateEgg(rare) },
                onOpenPlinko = {
                    viewModel.closePanel()
                    viewModel.openPlinko()
                },
                onSetControlMode = { viewModel.setControlMode(it) },
            )
        }

        // Interactive Plinko Peg Board Modal
        if (plinkoOpen) {
            PlinkoGameDialog(
                save = save,
                saveRepo = viewModel.save,
                onPlayPegSound = { rate -> viewModel.playPegChime(rate) },
                onBucketLanded = { bucket, specialBoost ->
                    viewModel.resolvePlinkoBucket(bucket, specialBoost)
                },
                onDismiss = { viewModel.closePlinko() },
            )
        }

        // Interactive Character Hatchery Modal
        if (hatchTarget != null) {
            HatcheryDialog(
                target = hatchTarget!!,
                onPlayChime = { rate -> viewModel.playPegChime(rate) },
                onHatchComplete = { id, equip -> viewModel.completeHatch(id, equip) },
            )
        }

        // Plinko Duplicate / Bonus Result Modal
        if (plinkoPopup != null) {
            BackHandler { viewModel.dismissPlinkoPopup() }
            PlinkoResultDialog(
                result = plinkoPopup!!,
                onDismiss = { viewModel.dismissPlinkoPopup() },
            )
        }

        // Floating Toast Banner near upper-center
        ToastBanner(
            toast = hud.toast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 140.dp),
        )
    }
}
