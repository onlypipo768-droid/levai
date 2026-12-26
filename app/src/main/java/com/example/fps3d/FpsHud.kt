package com.example.fps3d

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGold
import kotlin.math.PI

/**
 * Authentic modern realistic FPS HUD directly inspired by the user's attached screenshot:
 * - Rotating tactical minimap (top-left) showing ruined walls, cover & red enemy blips
 * - Compass tick strip + Wave/Score badge (top-center)
 * - Dynamic frost crosshair + hit-marker X (center)
 * - 100 HP / 50 AP armor & health bars (bottom-left)
 * - 30 / 120 FROST / AUTO ammo readout (bottom-right)
 */
@Composable
fun FpsHudOverlay(
    hud: FpsHudSnapshot,
    colliders: List<BoxCollider>,
    onPause: () -> Unit,
    onOpenBag: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Subtle crimson damage flash along edges
        if (hud.damageFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TacticalCrimson.copy(alpha = hud.damageFlashAlpha * 0.55f)),
            )
        }

        // Dynamic Frost Crosshair & Hit-Marker X (hidden when ADS uses real 3D Holo Sight!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f

            if (!hud.adsActive && !hud.inspecting) {
                val gap = when {
                    hud.sprinting -> 22f
                    hud.crouching -> 9f
                    else -> 13f
                }
                val len = 10f
                val col = if (hud.lockedTarget) TacticalCyan else Color.White.copy(alpha = 0.88f)
                drawLine(col, Offset(cx - gap - len, cy), Offset(cx - gap, cy), 2.5f, StrokeCap.Round)
                drawLine(col, Offset(cx + gap, cy), Offset(cx + gap + len, cy), 2.5f, StrokeCap.Round)
                drawLine(col, Offset(cx, cy - gap - len), Offset(cx, cy - gap), 2.5f, StrokeCap.Round)
                drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + gap + len), 2.5f, StrokeCap.Round)
                drawCircle(TacticalCyan, radius = 2.6f, center = Offset(cx, cy))
            }

            if (hud.hitMarkerAlpha > 0.01f) {
                val hc = if (hud.hitMarkerCritical) TacticalGold else TacticalCyan
                val i = 8f
                val o = if (hud.hitMarkerCritical) 22f else 17f
                val w = if (hud.hitMarkerCritical) 3.8f else 2.8f
                drawLine(hc.copy(hud.hitMarkerAlpha), Offset(cx - o, cy - o), Offset(cx - i, cy - i), w, StrokeCap.Round)
                drawLine(hc.copy(hud.hitMarkerAlpha), Offset(cx + o, cy - o), Offset(cx + i, cy - i), w, StrokeCap.Round)
                drawLine(hc.copy(hud.hitMarkerAlpha), Offset(cx - o, cy + o), Offset(cx - i, cy + i), w, StrokeCap.Round)
                drawLine(hc.copy(hud.hitMarkerAlpha), Offset(cx + o, cy + o), Offset(cx + i, cy + i), w, StrokeCap.Round)
            }
        }

        // Top Bar: Rotating Minimap (Left), Compass + Wave/Score (Center), Pause (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Top-Left Rotating Tactical Minimap
            TacticalMinimap(
                playerX = hud.playerX,
                playerZ = hud.playerZ,
                playerYaw = hud.playerYaw,
                colliders = colliders,
                blips = hud.enemyBlips,
            )

            // Top-Center Compass Ticks + Compact Match Stats
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                CompassStrip(yawRad = hud.playerYaw)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xA60E1522))
                        .border(1.dp, TacticalCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${stringResource(R.string.label_wave)} ${hud.wave}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalCyan,
                    )
                    Text(text = "•", color = Color(0x8894A3B8))
                    Text(
                        text = "${hud.enemiesRemaining}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TacticalCrimson,
                    )
                    Text(text = "•", color = Color(0x8894A3B8))
                    Text(
                        text = "${hud.score}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TacticalGold,
                    )
                    if (hud.settings.showFpsCounter) {
                        Text(text = "•", color = Color(0x8894A3B8))
                        Text(
                            text = "${hud.liveFps}F",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (hud.liveFps >= 45) Color(0xFF4ADE80) else TacticalGold,
                        )
                    }
                }
            }

            // Pause Button
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xB80E1522))
                    .border(1.dp, Color(0x5594A3B8), CircleShape)
                    .testTag("pause_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_pause_button),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Wave banner & Headshot Frost callouts
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 86.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = hud.waveBannerText != null,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 1.08f),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xCC0D1624))
                        .border(1.5.dp, TacticalCyan, RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = hud.waveBannerText.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            }
            AnimatedVisibility(
                visible = hud.calloutText != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
            ) {
                Text(
                    text = hud.calloutText.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = TacticalGold,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        // Top-Left below Minimap: Crisp frosted "100 HP / 50 AP" badge (never overlaps joystick or sleeves!)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 104.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xB80B1320))
                .border(1.dp, TacticalCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${hud.hp.toInt()}",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = if (hud.hp < 35f) TacticalCrimson else Color.White,
                )
                Text(
                    text = "HP • ${hud.ap.toInt()} AP",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = TacticalCyan,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x660F172A)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((hud.hp / hud.maxHp).coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(if (hud.hp < 35f) TacticalCrimson else Color.White),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x660F172A)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((hud.ap / hud.maxAp).coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(TacticalCyan),
                    )
                }
            }
        }

        // Top-Right below Pause: Ammo badge + Backpack weapon switcher button (>=48.dp)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 12.dp, top = 66.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val activeW = hud.settings.activeWeapon
            val wGlow = Color(activeW.glowR, activeW.glowG, activeW.glowB)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xB80B1320))
                    .border(1.dp, wGlow.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${hud.ammo}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = if (hud.ammo <= 4) TacticalCrimson else Color.White,
                    )
                    Text(
                        text = "/ ${hud.reserveAmmo}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xCCCBD5E1),
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
                Text(
                    text = if (hud.reloading) "تلقيم..." else activeW.nameAr,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = wGlow,
                )
            }

            // Backpack Button to swap between all 7 Mythic Weapons anytime!
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0D1728))
                    .border(1.5.dp, wGlow.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenBag)
                    .padding(horizontal = 12.dp)
                    .testTag("bag_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = "الحقيبة",
                    tint = wGlow,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "الحقيبة",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

/**
 * In-match scrollable Backpack overlay letting the player swap instantaneously between all
 * 7 Mythic Legendary Weapons without returning to the lobby.
 */
@Composable
fun WeaponBagOverlay(
    activeWeapon: MythicWeapon,
    onSelectWeapon: (MythicWeapon) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xBA060C16))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.86f)
                .heightIn(max = 360.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xF00B1422))
                .border(1.5.dp, TacticalCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = TacticalGold, modifier = Modifier.size(22.dp))
                    Text("حقيبة الأسلحة الأسطورية (8)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("bag_close_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق الحقيبة", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MythicWeapon.entries.forEach { w ->
                    val selected = w == activeWeapon
                    val glow = Color(w.glowR, w.glowG, w.glowB)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) glow.copy(alpha = 0.22f) else Color(0xAA101B2E))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) glow else Color(0x4494A3B8),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelectWeapon(w) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("bag_weapon_${w.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(glow)
                                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = w.nameAr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "${w.categoryAr} • ${w.mythicTitleAr} • مخزن ${w.magSize}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glow.copy(alpha = 0.95f),
                            )
                        }
                        if (selected) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "مجهّز", tint = glow, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalMinimap(
    playerX: Float,
    playerZ: Float,
    playerYaw: Float,
    colliders: List<BoxCollider>,
    blips: List<MinimapEnemyBlip>,
) {
    Box(
        modifier = Modifier
            .size(86.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xB80E1624))
            .border(1.2.dp, Color(0x6688A6C2), RoundedCornerShape(10.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val scale = 2.65f // pixels per world meter

            withTransform({
                translate(cx, cy)
                rotate(playerYaw * (180f / PI.toFloat()), Offset.Zero)
            }) {
                // Draw ruined walls & sandbags relative to player
                for (c in colliders) {
                    val rx = (c.minX - playerX) * scale
                    val rz = (c.minZ - playerZ) * scale
                    val rw = (c.maxX - c.minX) * scale
                    val rh = (c.maxZ - c.minZ) * scale
                    drawRect(
                        color = if (c.isSandbag) Color(0x998B8575) else Color(0xBB566A7F),
                        topLeft = Offset(rx, rz),
                        size = Size(rw.coerceAtLeast(2f), rh.coerceAtLeast(2f)),
                    )
                }
                // Enemy red blips
                for (b in blips) {
                    drawCircle(
                        color = TacticalCrimson,
                        radius = 3.8f,
                        center = Offset((b.x - playerX) * scale, (b.z - playerZ) * scale),
                    )
                }
            }

            // Player directional FOV cone pointing UP (straight ahead!)
            val cone = Path().apply {
                moveTo(cx, cy)
                lineTo(cx - 18f, cy - 28f)
                lineTo(cx + 18f, cy - 28f)
                close()
            }
            drawPath(cone, color = TacticalCyan.copy(alpha = 0.24f))
            // Player arrow
            val arrow = Path().apply {
                moveTo(cx, cy - 6f)
                lineTo(cx + 4.5f, cy + 5f)
                lineTo(cx - 4.5f, cy + 5f)
                close()
            }
            drawPath(arrow, color = TacticalCyan)
        }
    }
}

@Composable
private fun CompassStrip(yawRad: Float) {
    Canvas(
        modifier = Modifier
            .width(156.dp)
            .height(14.dp),
    ) {
        val deg = ((-yawRad * (180f / PI.toFloat())) % 360f + 360f) % 360f
        val cx = size.width * 0.5f
        for (tick in -6..6) {
            val worldDeg = (deg + tick * 15f)
            val x = cx + tick * 12f
            val major = (Math.round(worldDeg / 45f) * 45f - worldDeg).let { kotlin.math.abs(it) < 7.5f }
            drawLine(
                color = Color.White.copy(alpha = if (major) 0.85f else 0.4f),
                start = Offset(x, if (major) 2f else 5f),
                end = Offset(x, size.height - 2f),
                strokeWidth = if (major) 2f else 1.2f,
            )
        }
        drawCircle(TacticalCyan, radius = 2.4f, center = Offset(cx, size.height - 1f))
    }
}
