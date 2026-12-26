package com.example.fps3d

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChakraPetchFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-impact lightweight Canvas cinematic overlay for ALL 8 Mythic Weapons.
 * Built for silky-smooth 60 FPS on Realme C55:
 * - DEMON_AK (6.2s): Crimson Dragon transforming & breathing fiery flames + fiery hand-burn vignette
 * - SHARK_MP5 (5.8s): 3 layered rolling ocean waves with foaming crests, bubbles & lunging Shark bite
 * - COSMIC_NOVA (20.0s): Accelerating starfield/warp streaks, rotating galaxy, orbiting planets that
 *   EXPLODE into fireballs & shockwaves, blazing meteors, and a colossal Supernova Entity climax!
 * - FROST_M4 & other weapons: Classic darkness bloom, shockwave rays & screaming beast apparition
 */
@Composable
fun MythicInspectOverlay(
    hud: FpsHudSnapshot,
    modifier: Modifier = Modifier,
) {
    val active = hud.mythicDarkness > 0.01f ||
        hud.monsterAlpha > 0.01f ||
        hud.inspectWaveLevel > 0.01f ||
        hud.inspectBurnAlpha > 0.01f ||
        hud.inspectFlashAlpha > 0.01f
    if (!active) return

    val w = hud.mythicInspectWeapon
    val glowColor = Color(w.glowR, w.glowG, w.glowB)
    val accentColor = Color(w.accentR, w.accentG, w.accentB)
    val t = hud.mythicInspectProgress
    val shake = hud.mythicShake
    val scale = hud.monsterScale.coerceAtLeast(0.1f)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cw = size.width
            val ch = size.height
            val cx = cw * 0.5f
            val cy = ch * 0.44f
            val minDim = minOf(cw, ch)

            when (w) {
                MythicWeapon.SHARK_MP5 -> {
                    // 1. Deep ocean underwater darkness
                    drawRect(color = Color(0xFF021629).copy(alpha = (hud.mythicDarkness * 0.86f).coerceIn(0f, 0.86f)))
                    // 2. Giant lunging Predator Shark behind wave foreground
                    if (hud.monsterAlpha > 0.02f) {
                        val jx = sin(t * 170f) * shake * minDim * 0.025f
                        val jy = cos(t * 200f) * shake * minDim * 0.020f
                        withTransform({
                            translate(cx + jx, cy + jy)
                            scale(scale, scale, Offset.Zero)
                        }) {
                            drawMythicBeast(w.beast, minDim * 0.34f, hud.monsterAlpha, glowColor, accentColor, t)
                        }
                    }
                    // 3. Rolling 3-layer foaming ocean waves + bubbles flooding across screen!
                    if (hud.inspectWaveLevel > 0.01f) {
                        drawOceanWaves(cw, ch, hud.inspectWaveLevel, t)
                    }
                }

                MythicWeapon.COSMIC_NOVA -> {
                    // 20-SECOND ESCALATING COSMIC SPACE EXTRAVAGANZA!
                    drawCosmicNovaScene(
                        cw = cw,
                        ch = ch,
                        cx = cx,
                        cy = cy,
                        minDim = minDim,
                        t = t,
                        darkness = hud.mythicDarkness,
                        shake = shake,
                        monsterAlpha = hud.monsterAlpha,
                        monsterScale = scale,
                        glow = glowColor,
                        accent = accentColor,
                    )
                }

                MythicWeapon.DEMON_AK -> {
                    // 1. Fiery crimson-black inferno darkness
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF3A0708).copy(alpha = (hud.mythicDarkness * 0.88f).coerceIn(0f, 0.88f)),
                                Color(0xFF090204).copy(alpha = (hud.mythicDarkness * 0.94f).coerceIn(0f, 0.94f)),
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(cw, ch) * 0.65f,
                        ),
                    )
                    // 2. Roaring Crimson Demon Dragon breathing roaring streams of fire!
                    if (hud.monsterAlpha > 0.02f) {
                        val jx = sin(t * 165f) * shake * minDim * 0.022f
                        val jy = cos(t * 195f) * shake * minDim * 0.018f
                        withTransform({
                            translate(cx + jx, cy + jy)
                            scale(scale, scale, Offset.Zero)
                        }) {
                            drawMythicBeast(MythicBeast.INFERNO_DRAGON, minDim * 0.34f, hud.monsterAlpha, glowColor, accentColor, t)
                        }
                        drawDragonFireBreath(cx, cy + minDim * 0.08f, cw, ch, t, hud.monsterAlpha)
                    }
                    // 3. Fiery hand-burn red/orange pulsing edge vignette when catching the hot AK!
                    if (hud.inspectBurnAlpha > 0.02f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF6D00).copy(alpha = hud.inspectBurnAlpha * 0.25f),
                                    Color(0xFFFF1744).copy(alpha = hud.inspectBurnAlpha * 0.65f),
                                ),
                                center = Offset(cx, ch * 0.85f),
                                radius = maxOf(cw, ch) * 0.7f,
                            ),
                        )
                    }
                }

                else -> {
                    // Classic Frost M4A1 & other mythic weapons
                    drawRect(color = Color.Black.copy(alpha = (hud.mythicDarkness * 0.90f).coerceIn(0f, 0.90f)))
                    val pulse = 0.85f + 0.15f * sin(t * 48f)
                    val auraRadius = minDim * (0.50f + 0.16f * pulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = (hud.mythicDarkness * 0.58f).coerceIn(0f, 0.65f)),
                                accentColor.copy(alpha = (hud.mythicDarkness * 0.24f).coerceIn(0f, 0.30f)),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = auraRadius,
                        ),
                        radius = auraRadius,
                        center = Offset(cx, cy),
                    )
                    if (hud.monsterAlpha > 0.02f) {
                        val ringPhase = ((t - 0.30f) * 3.2f).coerceIn(0f, 1.5f)
                        drawCircle(
                            color = glowColor.copy(alpha = (hud.monsterAlpha * 0.65f).coerceIn(0f, 0.7f)),
                            radius = minDim * (0.16f + ringPhase * 0.48f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 6f * hud.monsterAlpha),
                        )
                        for (i in 0 until 12) {
                            val ang = i * (2f * PI.toFloat() / 12f) + t * 2.4f
                            val rIn = minDim * 0.12f
                            val rOut = minDim * (0.38f + (i % 3) * 0.12f + 0.08f * sin(t * 36f + i))
                            drawLine(
                                color = if (i % 2 == 0) glowColor.copy(alpha = hud.monsterAlpha * 0.6f)
                                else Color.White.copy(alpha = hud.monsterAlpha * 0.45f),
                                start = Offset(cx + cos(ang) * rIn, cy + sin(ang) * rIn),
                                end = Offset(cx + cos(ang) * rOut, cy + sin(ang) * rOut),
                                strokeWidth = if (i % 2 == 0) 4.5f else 2.5f,
                                cap = StrokeCap.Round,
                            )
                        }
                        val jx = sin(t * 175f) * shake * minDim * 0.024f
                        val jy = cos(t * 210f) * shake * minDim * 0.020f
                        withTransform({
                            translate(cx + jx, cy + jy)
                            scale(scale, scale, Offset.Zero)
                        }) {
                            drawMythicBeast(w.beast, minDim * 0.33f, hud.monsterAlpha, glowColor, accentColor, t)
                        }
                    }
                }
            }

            // Impact / Explosion / Shark-bite flash
            if (hud.inspectFlashAlpha > 0.02f) {
                val fc = if (w == MythicWeapon.SHARK_MP5) Color(0xFFB3E5FC)
                else if (w == MythicWeapon.DEMON_AK) Color(0xFFFFB74D)
                else Color.White
                drawRect(color = fc.copy(alpha = (hud.inspectFlashAlpha * 0.55f).coerceIn(0f, 0.6f)))
            }
        }

        // Bold Arabic Stage Prompt / Mythic Beast Title banner (compact for landscape!)
        val promptText = hud.inspectPromptAr
        if (promptText != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xC2050912))
                    .border(1.5.dp, glowColor.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = promptText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = glowColor,
                )
                Text(
                    text = w.nameAr,
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        // Escalating 20-second progress pill for COSMIC_NOVA!
        if (w == MythicWeapon.COSMIC_NOVA && hud.inspecting) {
            val sec = (t * w.inspectDuration).toInt().coerceIn(0, 20)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.55f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xC0080D1A))
                    .border(1.dp, glowColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الأنميشن الأسطوري", fontSize = 10.sp, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
                    Text("$sec / 20 ث", fontFamily = ChakraPetchFontFamily, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x55334155)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(t.coerceIn(0f, 1f))
                            .height(5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFFACC15), Color(0xFFFF5722)),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDragonFireBreath(cx: Float, cy: Float, cw: Float, ch: Float, t: Float, alpha: Float) {
    val breathLen = maxOf(cw, ch) * 0.58f
    val flicker = 0.85f + 0.15f * sin(t * 58f)
    for (i in -2..2) {
        val spreadX = i * breathLen * 0.16f + sin(t * 34f + i) * 18f
        val endY = cy + breathLen * 0.72f
        val flame = Path().apply {
            moveTo(cx, cy)
            quadraticTo(cx + spreadX * 0.55f, cy + breathLen * 0.28f, cx + spreadX, endY)
            quadraticTo(cx + spreadX * 0.25f, cy + breathLen * 0.48f, cx, cy + 20f)
            close()
        }
        val col = when {
            i == 0 -> Color(0xFFFFF59D).copy(alpha = alpha * 0.82f * flicker)
            i == -1 || i == 1 -> Color(0xFFFF9100).copy(alpha = alpha * 0.72f * flicker)
            else -> Color(0xFFFF1744).copy(alpha = alpha * 0.60f * flicker)
        }
        drawPath(flame, color = col)
    }
    // Flying fiery embers
    for (i in 0 until 18) {
        val p = ((t * 3.5f + i * 0.17f) % 1f)
        val ex = cx + sin(i * 7.3f + t * 8f) * cw * 0.42f * p
        val ey = cy + p * ch * 0.55f - (i % 3) * 35f * (1f - p)
        drawCircle(
            color = if (i % 2 == 0) Color(0xFFFFEA00).copy(alpha = (1f - p) * alpha)
            else Color(0xFFFF5722).copy(alpha = (1f - p) * alpha),
            radius = 4f + (1f - p) * 6f,
            center = Offset(ex, ey),
        )
    }
}

private fun DrawScope.drawOceanWaves(cw: Float, ch: Float, level: Float, t: Float) {
    val layers = arrayOf(
        Triple(0.02f, Color(0xFF01579B).copy(alpha = 0.58f), 1.0f),
        Triple(0.10f, Color(0xFF0288D1).copy(alpha = 0.52f), -1.35f),
        Triple(0.20f, Color(0xFF00ACC1).copy(alpha = 0.46f), 1.7f),
    )
    for ((offset, col, speed) in layers) {
        val baseY = ch * (1.05f - (level * 0.62f).coerceIn(0f, 0.72f) + offset)
        val path = Path().apply {
            moveTo(0f, ch)
            val steps = 14
            for (s in 0..steps) {
                val x = (s.toFloat() / steps) * cw
                val y = baseY + sin(s * 0.85f + t * 18f * speed) * 26f
                lineTo(x, y)
            }
            lineTo(cw, ch)
            close()
        }
        drawPath(path, color = col)
        // Bright foaming wave crest line
        val foam = Path().apply {
            val steps = 14
            for (s in 0..steps) {
                val x = (s.toFloat() / steps) * cw
                val y = baseY + sin(s * 0.85f + t * 18f * speed) * 26f
                if (s == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(foam, color = Color.White.copy(alpha = 0.68f), style = Stroke(width = 7f, cap = StrokeCap.Round))
    }
    // Underwater rising bubbles
    for (i in 0 until 16) {
        val p = ((t * 2.2f + i * 0.13f) % 1f)
        val bx = cw * ((i * 0.068f + sin(t * 6f + i) * 0.02f).coerceIn(0.02f, 0.98f))
        val by = ch * (1f - p * 0.92f)
        drawCircle(
            color = Color(0xFFE0F7FA).copy(alpha = (1f - p) * 0.65f * level.coerceAtMost(1f)),
            radius = 4f + (i % 4) * 3f,
            center = Offset(bx, by),
            style = Stroke(width = 2f),
        )
    }
}

private fun DrawScope.drawCosmicNovaScene(
    cw: Float,
    ch: Float,
    cx: Float,
    cy: Float,
    minDim: Float,
    t: Float,
    darkness: Float,
    shake: Float,
    monsterAlpha: Float,
    monsterScale: Float,
    glow: Color,
    accent: Color,
) {
    val sec = t * 20f
    // 1. Deep space indigo-black backdrop
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF1A1044).copy(alpha = darkness),
                Color(0xFF04030E).copy(alpha = (darkness * 1.04f).coerceAtMost(0.97f)),
            ),
            center = Offset(cx, cy),
            radius = maxOf(cw, ch) * 0.72f,
        ),
    )

    val jx = sin(sec * 24f) * shake * minDim * 0.018f
    val jy = cos(sec * 29f) * shake * minDim * 0.016f

    // 2. Twinkling multi-color starfield -> turns into warp speed streaks after 7s!
    val warpFactor = ((sec - 6f) / 10f).coerceIn(0f, 1f)
    for (i in 0 until 42) {
        val ang = i * 2.39996f + sec * (0.04f + warpFactor * 0.14f)
        val distBase = ((i * 37f + sec * (18f + warpFactor * 140f)) % (maxOf(cw, ch) * 0.58f))
        val sx = cx + cos(ang) * distBase + jx * 0.3f
        val sy = cy + sin(ang) * distBase + jy * 0.3f
        val starCol = when (i % 4) {
            0 -> Color.White
            1 -> Color(0xFF7DD3FC)
            2 -> Color(0xFFFDE047)
            else -> Color(0xFFD8B4FE)
        }.copy(alpha = (darkness * (0.55f + 0.45f * sin(sec * 6f + i))).coerceIn(0f, 1f))
        if (warpFactor > 0.15f) {
            val tail = distBase * (0.12f + warpFactor * 0.25f)
            drawLine(
                color = starCol,
                start = Offset(sx, sy),
                end = Offset(sx - cos(ang) * tail, sy - sin(ang) * tail),
                strokeWidth = 2f + warpFactor * 2.5f,
                cap = StrokeCap.Round,
            )
        } else {
            drawCircle(starCol, radius = 2f + (i % 3) * 1.4f, center = Offset(sx, sy))
        }
    }

    // 3. Swirling galaxy nebula aura
    if (sec >= 2.0f) {
        val nebAlpha = ((sec - 2f) / 4f).coerceIn(0f, 0.85f)
        val nebR = minDim * (0.36f + ((sec - 2f) / 16f).coerceIn(0f, 0.42f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (sec >= 14.5f) Color(0xFFFFD54F).copy(alpha = nebAlpha * 0.65f) else glow.copy(alpha = nebAlpha * 0.45f),
                    Color(0xFF7E22CE).copy(alpha = nebAlpha * 0.34f),
                    Color.Transparent,
                ),
                center = Offset(cx + jx, cy + jy),
                radius = nebR,
            ),
            radius = nebR,
            center = Offset(cx + jx, cy + jy),
        )
        // Rotating orbital rings
        for (rIdx in 0..1) {
            val rx = minDim * (0.32f + rIdx * 0.18f)
            drawCircle(
                color = if (rIdx == 0) glow.copy(alpha = nebAlpha * 0.55f) else accent.copy(alpha = nebAlpha * 0.45f),
                radius = rx,
                center = Offset(cx + jx, cy + jy),
                style = Stroke(width = if (rIdx == 0) 3.5f else 2.2f),
            )
        }
    }

    // 4. Orbiting Planets that LITERALLY EXPLODE at 7s, 11s, and 14.5s!
    drawExplodingPlanet(
        cx + jx, cy + jy,
        orbitR = minDim * 0.32f,
        angle = sec * 0.85f,
        planetR = minDim * 0.088f,
        baseColor = Color(0xFF38BDF8),
        ringColor = Color(0xFFFDE047),
        explodeAtSec = 7.0f,
        sec = sec,
        hasRing = true,
    )
    drawExplodingPlanet(
        cx + jx, cy + jy,
        orbitR = minDim * 0.50f,
        angle = -sec * 0.68f + 2.1f,
        planetR = minDim * 0.098f,
        baseColor = Color(0xFFEF4444),
        ringColor = Color(0xFFFF9800),
        explodeAtSec = 11.0f,
        sec = sec,
        hasRing = false,
    )
    drawExplodingPlanet(
        cx + jx, cy + jy,
        orbitR = minDim * 0.44f,
        angle = sec * 1.15f + 4.3f,
        planetR = minDim * 0.082f,
        baseColor = Color(0xFFA855F7),
        ringColor = Color(0xFF7DD3FC),
        explodeAtSec = 14.5f,
        sec = sec,
        hasRing = true,
    )

    // 5. Blazing Meteors & Fire Comets streaking across space (10s..18.5s)
    if (sec in 9.0f..18.6f) {
        val mCount = if (sec >= 14.5f) 8 else 4
        for (i in 0 until mCount) {
            val mp = ((sec * 0.9f + i * 0.29f) % 1f)
            val mx = cw * (1.1f - mp * 1.35f)
            val my = ch * (0.08f + (i % 4) * 0.18f + mp * 0.38f)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFF59D), Color(0xFFFF5722), Color.Transparent),
                    start = Offset(mx, my),
                    end = Offset(mx + 120f, my - 46f),
                ),
                start = Offset(mx, my),
                end = Offset(mx + 120f, my - 46f),
                strokeWidth = 7f,
                cap = StrokeCap.Round,
            )
            drawCircle(Color.White, radius = 6f, center = Offset(mx, my))
        }
    }

    // 6. Ultimate Climax (12.2s - 18.8s): Colossal Supernova Cosmic Entity Roaring!
    if (monsterAlpha > 0.02f) {
        withTransform({
            translate(cx + jx, cy + jy)
            scale(monsterScale, monsterScale, Offset.Zero)
        }) {
            drawMythicBeast(MythicBeast.COSMIC_NOVA, minDim * 0.36f, monsterAlpha, glow, accent, t)
        }
    }
}

private fun DrawScope.drawExplodingPlanet(
    cx: Float,
    cy: Float,
    orbitR: Float,
    angle: Float,
    planetR: Float,
    baseColor: Color,
    ringColor: Color,
    explodeAtSec: Float,
    sec: Float,
    hasRing: Boolean,
) {
    val px = cx + cos(angle) * orbitR
    val py = cy + sin(angle) * orbitR * 0.62f
    if (sec < explodeAtSec) {
        if (sec < 2.2f) return
        val fadeIn = ((sec - 2.2f) / 1.4f).coerceIn(0f, 1f)
        if (hasRing) {
            drawOval(
                color = ringColor.copy(alpha = fadeIn * 0.78f),
                topLeft = Offset(px - planetR * 1.65f, py - planetR * 0.42f),
                size = Size(planetR * 3.3f, planetR * 0.84f),
                style = Stroke(width = 5f),
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = fadeIn * 0.85f), baseColor.copy(alpha = fadeIn), Color(0xFF0A081E).copy(alpha = fadeIn)),
                center = Offset(px - planetR * 0.3f, py - planetR * 0.3f),
                radius = planetR * 1.25f,
            ),
            radius = planetR,
            center = Offset(px, py),
        )
    } else {
        val dt = sec - explodeAtSec
        if (dt > 3.2f) return
        val p = (dt / 3.2f).coerceIn(0f, 1f)
        val blastR = planetR * (1.2f + p * 5.2f)
        val alpha = (1f - p)
        // Expanding fiery explosion shockwave ring
        drawCircle(
            color = ringColor.copy(alpha = alpha * 0.85f),
            radius = blastR,
            center = Offset(px, py),
            style = Stroke(width = 12f * alpha),
        )
        // Blazing core fireball
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = alpha), Color(0xFFFF9100).copy(alpha = alpha * 0.9f), Color(0xFFFF1744).copy(alpha = 0f)),
                center = Offset(px, py),
                radius = blastR * 0.85f,
            ),
            radius = blastR * 0.85f,
            center = Offset(px, py),
        )
        // Flying blazing planetary fragments!
        for (i in 0 until 10) {
            val fa = i * (2f * PI.toFloat() / 10f) + dt * 0.8f
            val fd = blastR * (0.45f + (i % 3) * 0.32f)
            drawCircle(
                color = if (i % 2 == 0) Color(0xFFFFEA00).copy(alpha = alpha) else baseColor.copy(alpha = alpha),
                radius = 5f + (1f - p) * 9f,
                center = Offset(px + cos(fa) * fd, py + sin(fa) * fd),
            )
        }
    }
}

private fun DrawScope.drawMythicBeast(
    beast: MythicBeast,
    u: Float,
    alpha: Float,
    glow: Color,
    accent: Color,
    t: Float,
) {
    val openJaw = (0.72f + 0.28f * sin(t * 42f)).coerceIn(0.6f, 1.0f)
    val darkCore = Color(0xFF060A14).copy(alpha = alpha * 0.92f)
    val glowFill = glow.copy(alpha = alpha * 0.92f)
    val accentFill = accent.copy(alpha = alpha * 0.88f)
    val whiteBright = Color.White.copy(alpha = alpha * 0.96f)

    when (beast) {
        MythicBeast.FROST_MONSTER -> {
            val horns = Path().apply {
                moveTo(-0.35f * u, -0.35f * u)
                lineTo(-0.88f * u, -1.02f * u)
                lineTo(-0.55f * u, -0.35f * u)
                lineTo(-1.05f * u, -0.48f * u)
                lineTo(-0.62f * u, 0.05f * u)
                lineTo(0.62f * u, 0.05f * u)
                lineTo(1.05f * u, -0.48f * u)
                lineTo(0.55f * u, -0.35f * u)
                lineTo(0.88f * u, -1.02f * u)
                lineTo(0.35f * u, -0.35f * u)
                close()
            }
            drawPath(horns, color = glowFill)
            drawPath(horns, color = whiteBright, style = Stroke(width = 4f))
            val skull = Path().apply {
                moveTo(0f, -0.68f * u)
                lineTo(0.56f * u, -0.26f * u)
                lineTo(0.48f * u, 0.36f * u)
                lineTo(0f, 0.52f * u * openJaw)
                lineTo(-0.48f * u, 0.36f * u)
                lineTo(-0.56f * u, -0.26f * u)
                close()
            }
            drawPath(skull, color = darkCore)
            drawPath(skull, color = glowFill, style = Stroke(width = 8f))
            drawBeastEyes(u, -0.18f * u, whiteBright, glowFill)
            drawRoundRect(
                color = glow.copy(alpha = alpha * 0.45f),
                topLeft = Offset(-0.32f * u, 0.08f * u),
                size = Size(0.64f * u, 0.44f * u * openJaw),
                cornerRadius = CornerRadius(14f, 14f),
            )
            drawFangs(u, 0.08f * u, 0.08f * u + 0.42f * u * openJaw, 5, whiteBright)
        }

        MythicBeast.CRIMSON_DEMON -> {
            drawWings(u, 1.35f, accentFill, glowFill, sharp = true)
            val lHorn = Path().apply {
                moveTo(-0.28f * u, -0.38f * u)
                quadraticTo(-0.92f * u, -0.78f * u, -0.72f * u, -1.18f * u)
                quadraticTo(-0.56f * u, -0.72f * u, -0.12f * u, -0.50f * u)
                close()
            }
            val rHorn = Path().apply {
                moveTo(0.28f * u, -0.38f * u)
                quadraticTo(0.92f * u, -0.78f * u, 0.72f * u, -1.18f * u)
                quadraticTo(0.56f * u, -0.72f * u, 0.12f * u, -0.50f * u)
                close()
            }
            drawPath(lHorn, color = glowFill)
            drawPath(rHorn, color = glowFill)
            val face = Path().apply {
                moveTo(0f, -0.60f * u)
                lineTo(0.52f * u, -0.12f * u)
                lineTo(0.36f * u, 0.62f * u * openJaw)
                lineTo(0f, 0.78f * u * openJaw)
                lineTo(-0.36f * u, 0.62f * u * openJaw)
                lineTo(-0.52f * u, -0.12f * u)
                close()
            }
            drawPath(face, color = darkCore)
            drawPath(face, color = glowFill, style = Stroke(width = 8f))
            drawBeastEyes(u, -0.16f * u, Color(0xFFFFF176).copy(alpha = alpha), glowFill)
            drawFangs(u, 0.10f * u, 0.10f * u + 0.48f * u * openJaw, 4, whiteBright)
        }

        MythicBeast.ABYSS_SHARK -> {
            val fin = Path().apply {
                moveTo(-0.32f * u, -0.25f * u)
                quadraticTo(-0.08f * u, -1.20f * u, 0.45f * u, -1.05f * u)
                quadraticTo(0.18f * u, -0.68f * u, 0.34f * u, -0.25f * u)
                close()
            }
            drawPath(fin, color = accentFill)
            drawPath(fin, color = glowFill, style = Stroke(width = 6f))
            val upper = Path().apply {
                moveTo(-0.82f * u, 0.04f * u)
                quadraticTo(0f, -0.78f * u, 0.82f * u, 0.04f * u)
                lineTo(0.62f * u, -0.02f * u)
                quadraticTo(0f, -0.45f * u, -0.62f * u, -0.02f * u)
                close()
            }
            val lower = Path().apply {
                moveTo(-0.78f * u, 0.12f * u)
                quadraticTo(0f, 0.92f * u * openJaw, 0.78f * u, 0.12f * u)
                lineTo(0.58f * u, 0.14f * u)
                quadraticTo(0f, 0.62f * u * openJaw, -0.58f * u, 0.14f * u)
                close()
            }
            drawCircle(color = darkCore, radius = 0.62f * u, center = Offset(0f, 0.05f * u))
            drawPath(upper, color = glowFill)
            drawPath(lower, color = glowFill)
            drawBeastEyes(u, -0.28f * u, whiteBright, glowFill)
            drawFangs(u, -0.06f * u, 0.24f * u * openJaw + 0.12f * u, 7, whiteBright)
        }

        MythicBeast.INFERNO_DRAGON -> {
            drawWings(u, 1.48f, glowFill, accentFill, sharp = true)
            val crest = Path().apply {
                moveTo(-0.35f * u, -0.35f * u)
                lineTo(-0.22f * u, -1.06f * u)
                lineTo(0f, -0.74f * u)
                lineTo(0.22f * u, -1.06f * u)
                lineTo(0.35f * u, -0.35f * u)
                close()
            }
            drawPath(crest, color = Color(0xFFFFD54F).copy(alpha = alpha * 0.92f))
            val snout = Path().apply {
                moveTo(0f, -0.62f * u)
                lineTo(0.58f * u, -0.18f * u)
                lineTo(0.46f * u, 0.42f * u)
                lineTo(0f, 0.68f * u * openJaw)
                lineTo(-0.46f * u, 0.42f * u)
                lineTo(-0.58f * u, -0.18f * u)
                close()
            }
            drawPath(snout, color = darkCore)
            drawPath(snout, color = glowFill, style = Stroke(width = 8f))
            drawBeastEyes(u, -0.18f * u, Color(0xFFFFF59D).copy(alpha = alpha), glowFill)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(whiteBright, Color(0xFFFFB74D).copy(alpha = alpha * 0.9f), glow.copy(alpha = 0f)),
                    center = Offset(0f, 0.30f * u),
                    radius = 0.44f * u * openJaw,
                ),
                radius = 0.44f * u * openJaw,
                center = Offset(0f, 0.30f * u),
            )
            drawFangs(u, 0.08f * u, 0.12f * u + 0.44f * u * openJaw, 5, whiteBright)
        }

        MythicBeast.SERAPH_ANGEL -> {
            drawWings(u, 1.50f, glowFill, whiteBright, sharp = false)
            drawCircle(Color(0xFFFFF59D).copy(alpha = alpha), 0.42f * u, Offset(0f, -0.68f * u), style = Stroke(width = 11f))
            val mask = Path().apply {
                moveTo(0f, -0.52f * u)
                lineTo(0.44f * u, -0.10f * u)
                lineTo(0.28f * u, 0.56f * u)
                lineTo(0f, 0.72f * u)
                lineTo(-0.28f * u, 0.56f * u)
                lineTo(-0.44f * u, -0.10f * u)
                close()
            }
            drawPath(mask, color = Color(0xFFFFFDE7).copy(alpha = alpha * 0.94f))
            drawPath(mask, color = glowFill, style = Stroke(width = 7f))
            drawBeastEyes(u, -0.12f * u, glowFill, whiteBright)
        }

        MythicBeast.STORM_TITAN -> {
            val crown = Path().apply {
                moveTo(-0.62f * u, -0.22f * u)
                lineTo(-0.78f * u, -0.82f * u)
                lineTo(-0.36f * u, -0.46f * u)
                lineTo(0f, -1.16f * u)
                lineTo(0.36f * u, -0.46f * u)
                lineTo(0.78f * u, -0.82f * u)
                lineTo(0.62f * u, -0.22f * u)
                close()
            }
            drawPath(crown, color = glowFill)
            drawPath(crown, color = whiteBright, style = Stroke(width = 4f))
            val head = Path().apply {
                moveTo(0f, -0.58f * u)
                lineTo(0.54f * u, -0.12f * u)
                lineTo(0.44f * u, 0.44f * u)
                lineTo(0f, 0.62f * u * openJaw)
                lineTo(-0.44f * u, 0.44f * u)
                lineTo(-0.54f * u, -0.12f * u)
                close()
            }
            drawPath(head, color = darkCore)
            drawPath(head, color = glowFill, style = Stroke(width = 8f))
            drawBeastEyes(u, -0.14f * u, whiteBright, glowFill)
            drawLine(whiteBright, Offset(-0.98f * u, -0.45f * u), Offset(-0.64f * u, -0.05f * u), 6f)
            drawLine(whiteBright, Offset(-0.64f * u, -0.05f * u), Offset(-0.90f * u, 0.35f * u), 5f)
            drawLine(whiteBright, Offset(0.98f * u, -0.45f * u), Offset(0.64f * u, -0.05f * u), 6f)
            drawLine(whiteBright, Offset(0.64f * u, -0.05f * u), Offset(0.90f * u, 0.35f * u), 5f)
            drawFangs(u, 0.12f * u, 0.12f * u + 0.38f * u * openJaw, 5, whiteBright)
        }

        MythicBeast.SOLAR_PHOENIX -> {
            drawWings(u, 1.56f, glowFill, Color(0xFFFFEE58).copy(alpha = alpha * 0.9f), sharp = false)
            val crest = Path().apply {
                moveTo(-0.18f * u, -0.42f * u)
                lineTo(0f, -1.12f * u)
                lineTo(0.18f * u, -0.42f * u)
                close()
            }
            drawPath(crest, color = Color(0xFFFFF176).copy(alpha = alpha))
            val body = Path().apply {
                moveTo(0f, -0.56f * u)
                lineTo(0.46f * u, -0.06f * u)
                lineTo(0.32f * u, 0.48f * u)
                lineTo(0f, 0.72f * u)
                lineTo(-0.32f * u, 0.48f * u)
                lineTo(-0.46f * u, -0.06f * u)
                close()
            }
            drawPath(body, color = accentFill)
            drawPath(body, color = whiteBright, style = Stroke(width = 5f))
            drawBeastEyes(u, -0.14f * u, whiteBright, Color(0xFFFFD54F).copy(alpha = alpha))
            val beak = Path().apply {
                moveTo(-0.18f * u, 0.08f * u)
                lineTo(0.18f * u, 0.08f * u)
                lineTo(0f, 0.56f * u * openJaw)
                close()
            }
            drawPath(beak, color = Color(0xFFFFF59D).copy(alpha = alpha))
        }

        MythicBeast.COSMIC_NOVA -> {
            // Colossal Galaxy Entity with swept starlight wings, twin Saturn rings & roaring supernova core!
            drawWings(u, 1.72f, Color(0xFF7E22CE).copy(alpha = alpha * 0.85f), glowFill, sharp = true)
            drawOval(
                color = Color(0xFFFDE047).copy(alpha = alpha * 0.9f),
                topLeft = Offset(-1.25f * u, -0.30f * u),
                size = Size(2.50f * u, 0.60f * u),
                style = Stroke(width = 7f),
            )
            val crown = Path().apply {
                moveTo(-0.48f * u, -0.45f * u)
                lineTo(-0.62f * u, -1.08f * u)
                lineTo(-0.22f * u, -0.68f * u)
                lineTo(0f, -1.28f * u)
                lineTo(0.22f * u, -0.68f * u)
                lineTo(0.62f * u, -1.08f * u)
                lineTo(0.48f * u, -0.45f * u)
                close()
            }
            drawPath(crown, color = Color(0xFFFDE047).copy(alpha = alpha * 0.92f))
            val entity = Path().apply {
                moveTo(0f, -0.62f * u)
                lineTo(0.56f * u, -0.10f * u)
                lineTo(0.38f * u, 0.58f * u * openJaw)
                lineTo(0f, 0.80f * u * openJaw)
                lineTo(-0.38f * u, 0.58f * u * openJaw)
                lineTo(-0.56f * u, -0.10f * u)
                close()
            }
            drawPath(entity, color = darkCore)
            drawPath(entity, color = glowFill, style = Stroke(width = 8f))
            drawBeastEyes(u, -0.15f * u, Color(0xFFFFF59D).copy(alpha = alpha), glowFill)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(whiteBright, Color(0xFF38BDF8).copy(alpha = alpha * 0.9f), Color.Transparent),
                    center = Offset(0f, 0.30f * u),
                    radius = 0.42f * u * openJaw,
                ),
                radius = 0.42f * u * openJaw,
                center = Offset(0f, 0.30f * u),
            )
            drawFangs(u, 0.12f * u, 0.12f * u + 0.42f * u * openJaw, 5, whiteBright)
        }
    }
}

private fun DrawScope.drawBeastEyes(u: Float, y: Float, inner: Color, outer: Color) {
    val lEye = Path().apply {
        moveTo(-0.40f * u, y - 0.12f * u)
        lineTo(-0.10f * u, y + 0.02f * u)
        lineTo(-0.34f * u, y + 0.10f * u)
        close()
    }
    val rEye = Path().apply {
        moveTo(0.40f * u, y - 0.12f * u)
        lineTo(0.10f * u, y + 0.02f * u)
        lineTo(0.34f * u, y + 0.10f * u)
        close()
    }
    drawPath(lEye, color = outer)
    drawPath(rEye, color = outer)
    drawPath(lEye, color = inner, style = Stroke(width = 4f))
    drawPath(rEye, color = inner, style = Stroke(width = 4f))
    drawCircle(inner, radius = 0.05f * u, center = Offset(-0.24f * u, y))
    drawCircle(inner, radius = 0.05f * u, center = Offset(0.24f * u, y))
}

private fun DrawScope.drawFangs(u: Float, topY: Float, botY: Float, count: Int, color: Color) {
    val startX = -0.34f * u
    val step = (0.68f * u) / count
    for (i in 0 until count) {
        val x0 = startX + i * step + step * 0.1f
        val x1 = x0 + step * 0.8f
        val xm = (x0 + x1) * 0.5f
        val toothTop = Path().apply {
            moveTo(x0, topY)
            lineTo(x1, topY)
            lineTo(xm, topY + (botY - topY) * 0.44f)
            close()
        }
        val toothBot = Path().apply {
            moveTo(x0, botY)
            lineTo(x1, botY)
            lineTo(xm, botY - (botY - topY) * 0.40f)
            close()
        }
        drawPath(toothTop, color = color)
        drawPath(toothBot, color = color)
    }
}

private fun DrawScope.drawWings(u: Float, span: Float, primary: Color, secondary: Color, sharp: Boolean) {
    for (side in intArrayOf(-1, 1)) {
        val sx = side.toFloat()
        val wing = Path().apply {
            moveTo(sx * 0.30f * u, -0.10f * u)
            lineTo(sx * span * u, -0.78f * u)
            lineTo(sx * span * 0.84f * u, if (sharp) -0.16f * u else -0.28f * u)
            lineTo(sx * span * 0.96f * u, 0.06f * u)
            lineTo(sx * span * 0.62f * u, 0.24f * u)
            lineTo(sx * 0.32f * u, 0.26f * u)
            close()
        }
        drawPath(wing, color = primary)
        drawPath(wing, color = secondary, style = Stroke(width = 5f))
    }
}
