package com.example.fps3d

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGold
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Full-screen ultra-smooth multi-touch FPS look/aim surface sitting underneath the buttons.
 * Any finger dragging outside a button smoothly rotates 3D yaw & pitch in real time!
 */
@Composable
fun FpsLookPad(
    input: FpsTouchInput,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    val lastPos = mutableMapOf<PointerId, Offset>()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        for (change in event.changes) {
                            if (change.isConsumed) {
                                lastPos.remove(change.id)
                                continue
                            }
                            if (change.pressed) {
                                val prev = lastPos[change.id]
                                if (prev != null) {
                                    val delta = change.position - prev
                                    input.addLookDelta(delta.x, delta.y)
                                    change.consume()
                                }
                                lastPos[change.id] = change.position
                            } else {
                                lastPos.remove(change.id)
                            }
                        }
                    }
                }
            },
    )
}

/**
 * Left-hand 3D FPS omnidirectional floating thumbstick with auto-sprint rim glow!
 */
@Composable
fun FpsMoveJoystick(
    input: FpsTouchInput,
    scaleFactor: Float,
    modifier: Modifier = Modifier,
) {
    val sizeDp = (132f * scaleFactor).dp
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var active by remember { mutableStateOf(false) }

    val sprintGlow = active && (-knobY / 48f) > 0.78f

    DisposableEffect(Unit) {
        onDispose {
            input.moveForward = 0f
            input.moveRight = 0f
        }
    }

    Box(
        modifier = modifier
            .size(sizeDp)
            .testTag("fps_move_joystick")
            .semantics { contentDescription = "عصا الحركة" }
            .pointerInput(scaleFactor) {
                awaitPointerEventScope {
                    var activeId: PointerId? = null
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxR = size.width * 0.39f
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (activeId == null) {
                            val d = event.changes.firstOrNull { it.pressed && !it.isConsumed }
                            if (d != null) {
                                activeId = d.id
                                active = true
                                val dx = d.position.x - center.x
                                val dy = d.position.y - center.y
                                val dist = hypot(dx, dy)
                                val clamped = dist.coerceAtMost(maxR)
                                val nx = if (dist > 1f) dx / dist else 0f
                                val ny = if (dist > 1f) dy / dist else 0f
                                knobX = nx * (clamped / maxR) * 48f
                                knobY = ny * (clamped / maxR) * 48f
                                input.moveRight = nx * (clamped / maxR)
                                input.moveForward = -ny * (clamped / maxR)
                                d.consume()
                            }
                        } else {
                            val c = event.changes.firstOrNull { it.id == activeId }
                            if (c == null || !c.pressed) {
                                activeId = null
                                active = false
                                knobX = 0f
                                knobY = 0f
                                input.moveForward = 0f
                                input.moveRight = 0f
                            } else {
                                val dx = c.position.x - center.x
                                val dy = c.position.y - center.y
                                val dist = hypot(dx, dy)
                                val clamped = dist.coerceAtMost(maxR)
                                val nx = if (dist > 1f) dx / dist else 0f
                                val ny = if (dist > 1f) dy / dist else 0f
                                knobX = nx * (clamped / maxR) * 48f
                                knobY = ny * (clamped / maxR) * 48f
                                input.moveRight = nx * (clamped / maxR)
                                input.moveForward = -ny * (clamped / maxR)
                                c.consume()
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.48f
            drawCircle(Color(0x660B1320), radius = r, center = center)
            drawCircle(
                color = if (sprintGlow) TacticalGold else if (active) TacticalCyan else Color(0x5594A3B8),
                radius = r - 2f,
                center = center,
                style = Stroke(width = if (sprintGlow) 4f else 2f),
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size((50f * scaleFactor).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        if (sprintGlow) listOf(TacticalGold, Color(0xFFEA580C))
                        else if (active) listOf(TacticalCyan, Color(0xFF0E7490))
                        else listOf(Color(0xCC475569), Color(0xCC1E293B)),
                    ),
                )
                .border(2.dp, Color.White.copy(alpha = if (active) 0.9f else 0.35f), CircleShape),
        )
    }
}

/**
 * Right-hand ergonomic FPS action cluster:
 * - Giant Blue-Frost Fire Trigger with recoil pulse & radial ammo arc
 * - ADS Holographic Sight toggle
 * - Jump, Crouch, Reload (with progress ring), and Weapon Inspect spin!
 */
@Composable
fun FpsActionCluster(
    hud: FpsHudSnapshot,
    input: FpsTouchInput,
    modifier: Modifier = Modifier,
) {
    val s = hud.settings.buttonSize.factor
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Upper tactical utility row: Inspect + ADS Scope
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FpsCircleButton(
                size = (48f * s).dp,
                icon = Icons.Filled.Visibility,
                accent = if (hud.inspecting) TacticalGold else Color(0xFFCBD5E1),
                active = hud.inspecting,
                tag = "inspect_button",
                contentDesc = "فحص السلاح",
                onPress = { input.inspectEvent = true },
            )
            FpsCircleButton(
                size = (56f * s).dp,
                icon = Icons.Filled.CenterFocusStrong,
                accent = TacticalCyan,
                active = hud.adsActive,
                tag = "ads_button",
                contentDesc = "تصويب بالمنظار",
                onPress = { input.adsActive = !input.adsActive },
            )
        }

        // Main thumb arc: Crouch/Reload + Jump/Giant Frost Fire
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Reload with spinning cyan progress arc
                Box(contentAlignment = Alignment.Center) {
                    FpsCircleButton(
                        size = (52f * s).dp,
                        icon = Icons.Filled.Refresh,
                        accent = if (hud.reloading || hud.ammo <= 6) TacticalCyan else Color(0xFFCBD5E1),
                        active = hud.reloading,
                        tag = "reload_button",
                        contentDesc = stringResource(R.string.cd_reload_button),
                        onPress = { input.reloadEvent = true },
                    )
                    if (hud.reloading) {
                        Canvas(modifier = Modifier.size((52f * s).dp)) {
                            drawArc(
                                color = TacticalCyan,
                                startAngle = -90f,
                                sweepAngle = hud.reloadProgress * 360f,
                                useCenter = false,
                                topLeft = Offset(3f, 3f),
                                size = Size(size.width - 6f, size.height - 6f),
                                style = Stroke(width = 4.5f, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
                // Crouch toggle
                FpsCircleButton(
                    size = (50f * s).dp,
                    icon = Icons.Filled.KeyboardArrowDown,
                    accent = if (hud.crouching) TacticalGold else Color(0xFFCBD5E1),
                    active = hud.crouching,
                    tag = "crouch_button",
                    contentDesc = "انحناء",
                    onPress = { input.crouchActive = !input.crouchActive },
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FpsCircleButton(
                    size = (56f * s).dp,
                    icon = Icons.Filled.KeyboardArrowUp,
                    accent = TacticalCyan,
                    active = false,
                    tag = "jump_button",
                    contentDesc = stringResource(R.string.cd_jump_button),
                    onPress = { input.jumpEvent = true },
                )
                FrostFireTrigger(
                    size = (92f * s).dp,
                    hud = hud,
                    input = input,
                )
            }
        }
    }
}

@Composable
private fun FrostFireTrigger(
    size: Dp,
    hud: FpsHudSnapshot,
    input: FpsTouchInput,
) {
    var pressed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            input.firing = false
        }
    }
    val kick = remember { Animatable(0f) }
    LaunchedEffect(hud.firePulse) {
        if (hud.firePulse > 0) {
            kick.snapTo(1f)
            kick.animateTo(0f, tween(85))
        }
    }
    val baseScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh),
        label = "frostFireScale",
    )
    val effectiveScale = baseScale + kick.value * 0.08f
    val ammoFrac = (hud.ammo.toFloat() / hud.maxAmmo.coerceAtLeast(1)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .size(size)
            .scale(effectiveScale)
            .testTag("fire_button")
            .semantics { contentDescription = "إطلاق النار" }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var activeId: PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (activeId == null) {
                            val d = event.changes.firstOrNull { it.pressed && !it.isConsumed }
                            if (d != null) {
                                activeId = d.id
                                pressed = true
                                input.firing = true
                                d.consume()
                            }
                        } else {
                            val c = event.changes.firstOrNull { it.id == activeId }
                            if (c == null || !c.pressed) {
                                activeId = null
                                pressed = false
                                input.firing = false
                            } else {
                                c.consume()
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension * 0.48f
            if (pressed) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(TacticalCyan.copy(alpha = 0.72f), Color.Transparent),
                        center = center,
                        radius = r * 1.18f,
                    ),
                    radius = r * 1.18f,
                    center = center,
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (pressed) listOf(Color(0xFF8BEFFF), Color(0xFF0284C7))
                    else listOf(Color(0xDD0EA5E9), Color(0xCC0C2E4A)),
                    center = center,
                    radius = r * 0.88f,
                ),
                radius = r * 0.86f,
                center = center,
            )
            drawCircle(Color(0xAA08101C), radius = r - 3f, center = center, style = Stroke(6f))
            val sweep = if (hud.reloading) hud.reloadProgress * 360f else ammoFrac * 360f
            drawArc(
                color = if (hud.ammo <= 6 && !hud.reloading) Color(0xFFFF4D6D) else Color(0xFF7FF7FF),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(3f, 3f),
                size = Size(this.size.width - 6f, this.size.height - 6f),
                style = Stroke(6.5f, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            Text(
                text = if (hud.reloading) "تلقيم" else "${hud.ammo}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun FpsCircleButton(
    size: Dp,
    icon: ImageVector,
    accent: Color,
    active: Boolean,
    tag: String,
    contentDesc: String,
    onPress: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh),
        label = tag,
    )
    Box(
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .scale(scale)
            .clip(CircleShape)
            .background(if (pressed || active) accent.copy(alpha = 0.36f) else Color(0xA80B1320))
            .border(
                width = if (pressed || active) 2.2.dp else 1.5.dp,
                color = if (pressed || active) Color.White else accent.copy(alpha = 0.8f),
                shape = CircleShape,
            )
            .testTag(tag)
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var downId: PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (downId == null) {
                            val d = event.changes.firstOrNull { it.pressed && !it.isConsumed }
                            if (d != null) {
                                downId = d.id
                                pressed = true
                                onPress()
                                d.consume()
                            }
                        } else {
                            val c = event.changes.firstOrNull { it.id == downId }
                            if (c == null || !c.pressed) {
                                downId = null
                                pressed = false
                            } else {
                                c.consume()
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (pressed || active) Color.White else accent,
            modifier = Modifier.size(24.dp),
        )
    }
}
