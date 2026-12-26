package com.example

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.audio.HapticEngine
import com.example.audio.SoundEngine
import com.example.fps3d.ButtonSizeScale
import com.example.fps3d.ControlSettings
import com.example.fps3d.FpsActionCluster
import com.example.fps3d.FpsHudOverlay
import com.example.fps3d.FpsHudSnapshot
import com.example.fps3d.FpsLookPad
import com.example.fps3d.FpsMoveJoystick
import com.example.fps3d.FpsRenderer
import com.example.fps3d.FpsTouchInput
import com.example.fps3d.FrostLobbyOverlay
import com.example.fps3d.GameMode
import com.example.fps3d.GamePhase
import com.example.fps3d.GraphicsQuality
import com.example.fps3d.MythicInspectOverlay
import com.example.fps3d.TargetFps
import com.example.fps3d.WeaponBagOverlay
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ShadowFireTheme
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGold

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
        setContent {
            ShadowFireTheme {
                FrostFpsApp()
            }
        }
    }
}

@Composable
fun FrostFpsApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val soundEngine = remember { SoundEngine() }
    val hapticEngine = remember { HapticEngine(context) }
    val input = remember { FpsTouchInput() }
    val prefs = remember { context.getSharedPreferences("shadow_fire_3d_prefs", Context.MODE_PRIVATE) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var hud by remember { mutableStateOf(FpsHudSnapshot()) }
    var showBag by remember { mutableStateOf(false) }

    val rendererHolder = remember { arrayOfNulls<FpsRenderer>(1) }
    val renderer = remember {
        FpsRenderer(
            input = input,
            soundEngine = soundEngine,
            hapticEngine = hapticEngine,
            prefs = prefs,
            onHudUpdate = { snapshot ->
                mainHandler.post {
                    val activePhase = rendererHolder[0]?.phase
                    if (activePhase == null || snapshot.phase == activePhase) {
                        hud = snapshot
                    }
                }
            },
        ).also { rendererHolder[0] = it }
    }

    LaunchedEffect(Unit) {
        hud = renderer.initialSnapshot()
    }

    val updateSettings: ((ControlSettings) -> ControlSettings) -> Unit = { transform ->
        val next = transform(renderer.settings)
        renderer.persistSettings(next)
        hud = hud.copy(settings = next)
    }

    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    renderer.pauseGame()
                    glViewRef?.onPause()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundEngine.release()
        }
    }

    BackHandler(enabled = showBag) {
        showBag = false
        renderer.resumeGame()
        hud = hud.copy(phase = GamePhase.PLAYING, showBag = false)
    }
    BackHandler(enabled = hud.phase == GamePhase.PLAYING && !showBag) {
        renderer.pauseGame()
        hud = hud.copy(phase = GamePhase.PAUSED)
    }
    BackHandler(enabled = hud.phase == GamePhase.PAUSED && !showBag) {
        renderer.resumeGame()
        hud = hud.copy(phase = GamePhase.PLAYING)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real Hardware-Accelerated OpenGL ES 2.0 3D First-Person Shooter Engine!
        // Opaque RGB + 16-bit depth avoids black/alpha surface bugs on cloud streaming emulators.
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    holder.setFormat(PixelFormat.OPAQUE)
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 0, 16, 0)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    preserveEGLContextOnPause = false
                    glViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Full-screen per-weapon Mythic Inspect Cinematic (waves, dragon fire-breath, 20s cosmic supernova!)
        if (hud.phase == GamePhase.PLAYING &&
            (hud.mythicDarkness > 0.01f ||
                hud.monsterAlpha > 0.01f ||
                hud.inspectWaveLevel > 0.01f ||
                hud.inspectBurnAlpha > 0.01f ||
                hud.inspectFlashAlpha > 0.01f)
        ) {
            MythicInspectOverlay(hud = hud)
        }

        when (hud.phase) {
            GamePhase.MENU -> {
                FrostLobbyOverlay(
                    hud = hud,
                    onPlay = {
                        hapticEngine.buttonTap()
                        showBag = false
                        renderer.requestStartGame()
                        hud = hud.copy(
                            phase = GamePhase.PLAYING,
                            ammo = renderer.settings.activeWeapon.magSize,
                            maxAmmo = renderer.settings.activeWeapon.magSize,
                            reserveAmmo = renderer.settings.activeWeapon.reserveMax,
                            showBag = false,
                        )
                    },
                    onSelectWeapon = { weapon ->
                        renderer.swapWeapon(weapon)
                        hud = hud.copy(
                            settings = renderer.settings,
                            ammo = weapon.magSize,
                            maxAmmo = weapon.magSize,
                            reserveAmmo = weapon.reserveMax,
                        )
                    },
                    onSetTrainingCount = { count ->
                        renderer.setTrainingEnemyCount(count)
                        hud = hud.copy(settings = renderer.settings)
                        hapticEngine.buttonTap()
                    },
                    onUpdateSettings = { transform ->
                        updateSettings(transform)
                        hapticEngine.buttonTap()
                    },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                )
            }

            GamePhase.PLAYING -> {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Full-screen smooth multi-touch FPS Look/Aim drag area underneath buttons
                        FpsLookPad(input = input)

                        // Lightweight FPS HUD with Backpack weapon switcher
                        FpsHudOverlay(
                            hud = hud,
                            colliders = renderer.world.colliders,
                            onPause = {
                                showBag = false
                                renderer.pauseGame()
                                hud = hud.copy(phase = GamePhase.PAUSED, showBag = false)
                            },
                            onOpenBag = {
                                showBag = true
                                renderer.pauseGame()
                                hud = hud.copy(showBag = true)
                            },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                        )

                        // Left Floating 3D Movement Thumbstick (physical left!)
                        FpsMoveJoystick(
                            input = input,
                            scaleFactor = hud.settings.buttonSize.factor,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp, bottom = 18.dp),
                        )

                        // Right Ergonomic Fire / ADS / Inspect / Reload / Jump / Crouch Cluster
                        FpsActionCluster(
                            hud = hud,
                            input = input,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 16.dp),
                        )

                        if (showBag) {
                            WeaponBagOverlay(
                                activeWeapon = hud.settings.activeWeapon,
                                onSelectWeapon = { weapon ->
                                    renderer.swapWeapon(weapon)
                                    showBag = false
                                    renderer.resumeGame()
                                    hud = hud.copy(
                                        phase = GamePhase.PLAYING,
                                        settings = renderer.settings,
                                        ammo = weapon.magSize,
                                        maxAmmo = weapon.magSize,
                                        reserveAmmo = weapon.reserveMax,
                                        showBag = false,
                                    )
                                },
                                onDismiss = {
                                    showBag = false
                                    renderer.resumeGame()
                                    hud = hud.copy(phase = GamePhase.PLAYING, showBag = false)
                                },
                            )
                        }
                    }
                }
            }

            GamePhase.PAUSED -> {
                if (showBag) {
                    WeaponBagOverlay(
                        activeWeapon = hud.settings.activeWeapon,
                        onSelectWeapon = { weapon ->
                            renderer.swapWeapon(weapon)
                            showBag = false
                            renderer.resumeGame()
                            hud = hud.copy(
                                phase = GamePhase.PLAYING,
                                settings = renderer.settings,
                                ammo = weapon.magSize,
                                maxAmmo = weapon.magSize,
                                reserveAmmo = weapon.reserveMax,
                                showBag = false,
                            )
                        },
                        onDismiss = {
                            showBag = false
                            renderer.resumeGame()
                            hud = hud.copy(phase = GamePhase.PLAYING, showBag = false)
                        },
                    )
                } else {
                    FrostPauseOverlay(
                        settings = hud.settings,
                        liveFps = hud.liveFps,
                        onResume = {
                            renderer.resumeGame()
                            hud = hud.copy(phase = GamePhase.PLAYING)
                        },
                        onRestart = {
                            renderer.requestStartGame()
                            hud = hud.copy(phase = GamePhase.PLAYING)
                        },
                        onHome = {
                            renderer.requestReturnMenu()
                            hud = hud.copy(phase = GamePhase.MENU)
                        },
                        onSetTrainingCount = { count ->
                            renderer.setTrainingEnemyCount(count)
                            hud = hud.copy(settings = renderer.settings)
                            hapticEngine.buttonTap()
                        },
                        onUpdateSettings = { transform ->
                            updateSettings(transform)
                            hapticEngine.buttonTap()
                        },
                    )
                }
            }

            GamePhase.GAME_OVER -> {
                FrostGameOverOverlay(
                    hud = hud,
                    onRestart = {
                        renderer.requestStartGame()
                        hud = hud.copy(phase = GamePhase.PLAYING)
                    },
                    onHome = {
                        renderer.requestReturnMenu()
                        hud = hud.copy(phase = GamePhase.MENU)
                    },
                )
            }
        }
    }
}

@Composable
private fun FrostPauseOverlay(
    settings: ControlSettings,
    liveFps: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
    onSetTrainingCount: (Int) -> Unit,
    onUpdateSettings: ((ControlSettings) -> ControlSettings) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB08101C)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.90f)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(24.dp))
                .background(SlateSurface)
                .border(1.5.dp, TacticalCyan.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianBg.copy(alpha = 0.8f))
                        .border(1.dp, if (liveFps >= 45) Color(0xFF22C55E) else TacticalGold, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "$liveFps FPS",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (liveFps >= 45) Color(0xFF4ADE80) else TacticalGold,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingPill(
                    label = stringResource(R.string.label_sound),
                    active = settings.soundEnabled,
                    tag = "pause_sound_toggle",
                    onClick = { onUpdateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
                    modifier = Modifier.weight(1f),
                )
                SettingPill(
                    label = stringResource(R.string.label_haptics),
                    active = settings.hapticsEnabled,
                    tag = "pause_haptics_toggle",
                    onClick = { onUpdateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) } },
                    modifier = Modifier.weight(1f),
                )
            }

            if (settings.gameMode == GameMode.TRAINING) {
                Text("عدد الأعداء في التدريب (0 – 10)", style = MaterialTheme.typography.labelLarge, color = InkMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingPill(
                        label = "−",
                        active = false,
                        tag = "pause_dummy_dec",
                        onClick = { onSetTrainingCount((settings.trainingEnemyCount - 1).coerceIn(0, 10)) },
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${settings.trainingEnemyCount}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = TacticalGold,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    SettingPill(
                        label = "+",
                        active = false,
                        tag = "pause_dummy_inc",
                        onClick = { onSetTrainingCount((settings.trainingEnemyCount + 1).coerceIn(0, 10)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Mid-match Graphics Quality & FPS limiter quick row
            Text("الجرافيكس والإطارات", style = MaterialTheme.typography.labelLarge, color = InkMuted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    SettingPill(
                        label = q.labelAr,
                        active = settings.graphicsQuality == q,
                        tag = "pause_gfx_${q.name.lowercase()}",
                        onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TargetFps.entries.forEach { fps ->
                    SettingPill(
                        label = fps.label,
                        active = settings.targetFps == fps,
                        tag = "pause_fps_${fps.fps}",
                        onClick = { onUpdateSettings { it.copy(targetFps = fps) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                SettingPill(
                    label = "عداد FPS",
                    active = settings.showFpsCounter,
                    tag = "pause_fps_counter",
                    onClick = { onUpdateSettings { it.copy(showFpsCounter = !it.showFpsCounter) } },
                    modifier = Modifier.weight(1f),
                )
            }

            Text(stringResource(R.string.label_btn_size), style = MaterialTheme.typography.labelLarge, color = InkMuted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButtonSizeScale.entries.forEach { sizeOption ->
                    val label = when (sizeOption) {
                        ButtonSizeScale.COMPACT -> stringResource(R.string.label_size_compact)
                        ButtonSizeScale.NORMAL -> stringResource(R.string.label_size_normal)
                        ButtonSizeScale.LARGE -> stringResource(R.string.label_size_large)
                    }
                    SettingPill(
                        label = label,
                        active = settings.buttonSize == sizeOption,
                        tag = "btn_size_${sizeOption.labelResId}",
                        onClick = { onUpdateSettings { it.copy(buttonSize = sizeOption) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("resume_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("pause_restart_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, tint = TacticalGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(R.string.btn_restart), color = TacticalGold, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onHome,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("pause_home_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(R.string.btn_home), color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun FrostGameOverOverlay(
    hud: FpsHudSnapshot,
    onRestart: () -> Unit,
    onHome: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC08101C)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.88f)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(24.dp))
                .background(SlateSurface)
                .border(1.5.dp, TacticalCrimson.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.label_game_over), style = MaterialTheme.typography.displayMedium, color = TacticalCrimson)
            if (hud.isNewRecord) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TacticalGold)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_new_record),
                        color = ObsidianBg,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox(stringResource(R.string.label_score), "${hud.score}", TacticalGold, Modifier.weight(1f))
                StatBox(stringResource(R.string.label_best), "${hud.bestScore}", TacticalCyan, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox(stringResource(R.string.label_wave), "${hud.wave}", TacticalAmber, Modifier.weight(1f))
                StatBox(stringResource(R.string.label_kills), "${hud.kills}", Color.White, Modifier.weight(1f))
            }
            Button(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("restart_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("home_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Home, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.btn_home), color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SettingPill(
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) TacticalCyan.copy(alpha = 0.22f) else ObsidianBg.copy(alpha = 0.72f))
            .border(1.5.dp, if (active) TacticalCyan else Color(0x4494A3B8), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else InkMuted)
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg.copy(alpha = 0.72f))
            .border(1.dp, Color(0x3394A3B8), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkMuted)
        Text(value, fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = color)
    }
}
