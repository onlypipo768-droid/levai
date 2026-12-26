package com.example.fps3d

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGold

/**
 * Full modern 3D FPS Lobby layered transparently over the live rotating 3D M4A1 weapon showcase:
 * - PLAY tab: Mode selector (Survival / Training Range) + giant Play CTA
 * - SKINS tab: Live-preview Weapon Skins right on the 3D gun behind the panel!
 * - GRAPHICS tab: Low / Medium / High presets, 30/60 FPS limiter, FPS Counter toggle, Sensitivity & Button Size!
 */
@Composable
fun FrostLobbyOverlay(
    hud: FpsHudSnapshot,
    onPlay: () -> Unit,
    onSelectWeapon: (MythicWeapon) -> Unit,
    onSetTrainingCount: (Int) -> Unit,
    onUpdateSettings: ((ControlSettings) -> ControlSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(LobbyTab.PLAY) }
    val s = hud.settings

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x6608121E), Color.Transparent, Color(0xBB070E18)),
                ),
            ),
    ) {
        // Top Header: Best Score, Live FPS badge & Audio/Haptics quick toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xC00A1422))
                        .border(1.dp, TacticalCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TacticalGold, modifier = Modifier.size(16.dp))
                    Text("${hud.bestScore}", fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold, color = TacticalGold, fontSize = 14.sp)
                }
                if (s.showFpsCounter) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xB8091422))
                            .border(1.dp, if (hud.liveFps >= 45) Color(0xFF22C55E) else TacticalGold, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${hud.liveFps} FPS",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (hud.liveFps >= 45) Color(0xFF4ADE80) else TacticalGold,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xB8091422))
                        .border(1.dp, TacticalCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "v5.0",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TacticalCyan,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LobbyIconButton(
                    active = s.soundEnabled,
                    icon = if (s.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    tag = "lobby_sound_toggle",
                    contentDesc = stringResource(R.string.cd_settings_sound),
                    onClick = { onUpdateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
                )
                LobbyIconButton(
                    active = s.hapticsEnabled,
                    icon = Icons.Filled.Vibration,
                    tag = "lobby_haptics_toggle",
                    contentDesc = stringResource(R.string.cd_settings_haptics),
                    onClick = { onUpdateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) } },
                )
            }
        }

        // Bottom Tactical Lobby Console (leaves live 3D weapon unobstructed in the middle!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Dynamic Tab Body Card
            when (activeTab) {
                LobbyTab.PLAY -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "نار الظل 3D",
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                        )
                        // Mode Selector Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GameMode.entries.forEach { mode ->
                                val selected = s.gameMode == mode
                                LobbyChoiceChip(
                                    label = mode.labelAr,
                                    selected = selected,
                                    tag = "mode_${mode.name.lowercase()}",
                                    onClick = { onUpdateSettings { it.copy(gameMode = mode) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        // Training mode enemy count control (0 to 10!)
                        if (s.gameMode == GameMode.TRAINING) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xD00B1422))
                                    .border(1.dp, TacticalCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "عدد الأعداء في التدريب",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xCC111C2D))
                                                .border(1.dp, TacticalCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                                .clickable { onSetTrainingCount((s.trainingEnemyCount - 1).coerceIn(0, 10)) }
                                                .testTag("dummy_dec"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                        Text(
                                            text = "${s.trainingEnemyCount}",
                                            fontFamily = ChakraPetchFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TacticalGold,
                                            modifier = Modifier.padding(horizontal = 6.dp).testTag("dummy_count_text"),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xCC111C2D))
                                                .border(1.dp, TacticalCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                                .clickable { onSetTrainingCount((s.trainingEnemyCount + 1).coerceIn(0, 10)) }
                                                .testTag("dummy_inc"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(0, 3, 5, 10).forEach { preset ->
                                        LobbyChoiceChip(
                                            label = "$preset",
                                            selected = s.trainingEnemyCount == preset,
                                            tag = "dummy_preset_$preset",
                                            onClick = { onSetTrainingCount(preset) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onPlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("play_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.btn_play),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                LobbyTab.SKINS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xD80C1524))
                            .border(1.dp, TacticalCyan.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "الأسلحة الأسطورية (8) — معاينة 3D فورية",
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalGold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MythicWeapon.entries.forEach { w ->
                                val selected = s.activeWeapon == w
                                val glow = Color(w.glowR, w.glowG, w.glowB)
                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 112.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) glow.copy(alpha = 0.24f) else Color(0x99111A2B))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) glow else Color(0x4494A3B8),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onSelectWeapon(w) }
                                        .padding(vertical = 10.dp, horizontal = 10.dp)
                                        .testTag("weapon_${w.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(glow),
                                    )
                                    Text(
                                        text = w.nameAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else InkMuted,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = w.categoryAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glow.copy(alpha = 0.9f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                LobbyTab.GRAPHICS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xE00B1422))
                            .border(1.dp, TacticalCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Speed, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                                Text("إعدادات الجرافيكس والإطارات", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                            Text(
                                text = "${s.graphicsQuality.labelAr} • ${s.targetFps.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalGold,
                            )
                        }

                        // Quality Preset: LOW / MEDIUM / HIGH
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GraphicsQuality.entries.forEach { q ->
                                LobbyChoiceChip(
                                    label = q.labelAr,
                                    selected = s.graphicsQuality == q,
                                    tag = "gfx_${q.name.lowercase()}",
                                    onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // FPS Target + FPS Counter Toggle
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TargetFps.entries.forEach { fps ->
                                LobbyChoiceChip(
                                    label = fps.label,
                                    selected = s.targetFps == fps,
                                    tag = "fps_${fps.fps}",
                                    onClick = { onUpdateSettings { it.copy(targetFps = fps) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            LobbyChoiceChip(
                                label = "عداد FPS",
                                selected = s.showFpsCounter,
                                tag = "toggle_fps_counter",
                                onClick = { onUpdateSettings { it.copy(showFpsCounter = !it.showFpsCounter) } },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Look Sensitivity Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("الحساسية", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                            Slider(
                                value = s.lookSensitivity,
                                onValueChange = { v -> onUpdateSettings { it.copy(lookSensitivity = v) } },
                                valueRange = 0.5f..1.8f,
                                modifier = Modifier.weight(1f).testTag("sensitivity_slider"),
                                colors = SliderDefaults.colors(thumbColor = TacticalCyan, activeTrackColor = TacticalCyan),
                            )
                            Text(
                                text = "${(s.lookSensitivity * 100).toInt()}%",
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = 12.sp,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Bottom Navigation Tab Strip (Play / Skins / Graphics)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xDC0B1320))
                    .border(1.dp, Color(0x4494A3B8), RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LobbyNavTab(
                    label = "اللعب",
                    icon = Icons.Filled.SportsEsports,
                    selected = activeTab == LobbyTab.PLAY,
                    tag = "tab_play",
                    onClick = { activeTab = LobbyTab.PLAY },
                    modifier = Modifier.weight(1f),
                )
                LobbyNavTab(
                    label = "السكنات",
                    icon = Icons.Filled.Palette,
                    selected = activeTab == LobbyTab.SKINS,
                    tag = "tab_skins",
                    onClick = { activeTab = LobbyTab.SKINS },
                    modifier = Modifier.weight(1f),
                )
                LobbyNavTab(
                    label = "الجرافيكس",
                    icon = Icons.Filled.Tune,
                    selected = activeTab == LobbyTab.GRAPHICS,
                    tag = "tab_graphics",
                    onClick = { activeTab = LobbyTab.GRAPHICS },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LobbyNavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) TacticalCyan.copy(alpha = 0.24f) else Color.Transparent)
            .border(1.dp, if (selected) TacticalCyan else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) TacticalCyan else InkMuted, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.size(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else InkMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun LobbyChoiceChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) TacticalCyan.copy(alpha = 0.26f) else Color(0xAA0E1624))
            .border(1.2.dp, if (selected) TacticalCyan else Color(0x4494A3B8), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else InkMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun LobbyIconButton(
    active: Boolean,
    icon: ImageVector,
    tag: String,
    contentDesc: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xC00A1422))
            .border(1.dp, if (active) TacticalCyan else Color(0x4494A3B8), CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDesc, tint = if (active) TacticalCyan else InkMuted, modifier = Modifier.size(22.dp))
    }
}
