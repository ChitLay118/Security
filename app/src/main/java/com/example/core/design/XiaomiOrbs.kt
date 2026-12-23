package com.example.core.design

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HyperOsBatteryGreen
import com.example.ui.theme.HyperOsCoral
import com.example.ui.theme.HyperOsCoralAlert
import com.example.ui.theme.HyperOsCoralSoft
import com.example.ui.theme.HyperOsCyanGlow
import com.example.ui.theme.HyperOsCyanPrimary
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsEmeraldSplash
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.HyperOsRoyalBlueDeep
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Semantic aliases preserved for callers across the codebase
val HyperOsBlue = HyperOsRoyalBlue
val HyperOsCyan = HyperOsCyanPrimary
val HyperOsGreen = HyperOsEmerald
val HyperOsOrange = HyperOsCoral

/**
 * Full-bleed HyperOS Emerald (#45AE81) Splash Reveal with white Shield + Lightning cutout mark.
 * Automatically bypasses delay in Robolectric tests so instrumentation/unit tests run immediately.
 */
@Composable
fun NovanexEmeraldSplashOverlay(
    appName: String,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val isRobolectric = remember {
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    }
    var visible by remember { mutableStateOf(!isRobolectric && !reduceMotion) }

    LaunchedEffect(Unit) {
        if (!isRobolectric && !reduceMotion) {
            delay(520L)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(300, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        val logoScale = remember { Animatable(0.88f) }
        LaunchedEffect(Unit) {
            logoScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 420f))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HyperOsEmeraldSplash),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
            ) {
                Canvas(modifier = Modifier.size(96.dp)) {
                    drawShieldWithLightning(
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.44f,
                        shieldColor = Color.White,
                        boltColor = HyperOsEmeraldSplash
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = appName,
                    style = NovanexTextStyles.ScreenTitle.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Circular Xiaomi/HyperOS style checkbox (Coral for Cleaner, Royal Blue for Boost/Settings).
 */
@Composable
fun XiaomiCircularCheckbox(
    checked: Boolean,
    enabled: Boolean = true,
    checkedColor: Color = HyperOsCoral,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.cardBorder
            checked -> checkedColor
            else -> colors.textSecondary.copy(alpha = 0.55f)
        },
        animationSpec = tween(180),
        label = "xiaomi_chk_border"
    )
    val fillColor by animateColorAsState(
        targetValue = if (checked && enabled) checkedColor else Color.Transparent,
        animationSpec = tween(180),
        label = "xiaomi_chk_fill"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onCheckedChange),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(fillColor)
                .border(1.75.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * 1. 3D Gyroscopic Health Sphere & Orbital Ribbon + Particle Completion Burst (Dashboard & 1-Tap Optimise)
 */
@Composable
fun XiaomiScoreOrb(
    score: Int,
    statusSubtitle: String,
    buttonLabel: String?,
    isScanning: Boolean,
    scanProgress: Float,
    isCompleted: Boolean = false,
    ringAccentColor: Color = HyperOsCyanPrimary,
    secondaryAccentColor: Color = HyperOsRoyalBlue,
    onOrbOrButtonClick: () -> Unit,
    orbSize: Dp = 232.dp,
    buttonTestTag: String = "smart_scan_orb_button",
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "xiaomi_orb_press"
    )

    var entered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { entered = true }
    val entranceState = animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "xiaomi_orb_entrance"
    )

    val burstProgressState = animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f),
        label = "xiaomi_orb_burst"
    )

    val animatedScore by animateIntAsState(
        targetValue = score.coerceIn(0, 100),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "xiaomi_score_int"
    )

    val animatedScanProgState = animateFloatAsState(
        targetValue = scanProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "xiaomi_scan_prog"
    )

    val activePrimaryColor by animateColorAsState(
        targetValue = ringAccentColor,
        animationSpec = tween(320),
        label = "xiaomi_ring_color"
    )

    val infinite = if (!reduceMotion) rememberInfiniteTransition(label = "xiaomi_orb_loop") else null
    val orbitAngleState = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1700 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "xiaomi_orbit_angle"
    )
    val tiltWaveState = infinite?.animateFloat(
        initialValue = -35f,
        targetValue = 35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "xiaomi_tilt_wave"
    )
    val breathState = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1200 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "xiaomi_breath"
    )

    Box(
        modifier = modifier
            .size(orbSize)
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.48f
            val sphereRadius = size.minDimension * 0.41f
            val entrance = entranceState.value
            val breath = breathState?.value ?: 0.5f
            val orbit = orbitAngleState?.value ?: 0f
            val tiltDeg = tiltWaveState?.value ?: -22f
            val scanProg = animatedScanProgState.value
            val burst = burstProgressState.value

            // Ambient soft drop shadow (#14000000)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.085f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy + sphereRadius * 1.04f),
                    radius = sphereRadius * 0.94f
                ),
                topLeft = Offset(cx - sphereRadius * 0.86f, cy + sphereRadius * 0.86f),
                size = Size(sphereRadius * 1.72f, sphereRadius * 0.34f)
            )

            // Ambient outer aura
            val haloRadius = sphereRadius * (1.16f + 0.05f * breath)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activePrimaryColor.copy(alpha = if (isScanning || isCompleted) 0.24f else (0.10f + 0.06f * breath) * entrance),
                        secondaryAccentColor.copy(alpha = if (isScanning) 0.09f else 0.03f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(cx, cy)
            )

            val orbitRx = sphereRadius * 1.19f
            val orbitRy = sphereRadius * 0.36f
            val orbitTopLeft = Offset(cx - orbitRx, cy - orbitRy)
            val orbitSize = Size(orbitRx * 2f, orbitRy * 2f)

            // Back hemisphere pass of 3D tilted gyroscopic ribbon (passes BEHIND upper hemisphere)
            if (isScanning && burst < 0.5f) {
                rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                HyperOsCyanPrimary.copy(alpha = 0.20f),
                                HyperOsCyanGlow.copy(alpha = 0.50f),
                                HyperOsCyanPrimary.copy(alpha = 0.18f)
                            )
                        ),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = orbitTopLeft,
                        size = orbitSize,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Completion Burst Particle Dots (14 radial dots expanding with spring physics)
            if (burst > 0.02f) {
                val burstCount = 14
                for (i in 0 until burstCount) {
                    val deg = i * (360f / burstCount) + orbit * 0.25f
                    val rad = deg * PI.toFloat() / 180f
                    val dist = sphereRadius * (1.02f + 0.20f * burst)
                    val px = cx + dist * cos(rad)
                    val py = cy + dist * sin(rad)
                    val rDot = (if (i % 2 == 0) 3.8.dp else 2.4.dp).toPx() * burst
                    drawCircle(
                        color = HyperOsCyanGlow.copy(alpha = (0.85f * burst).coerceIn(0f, 1f)),
                        radius = rDot,
                        center = Offset(px, py)
                    )
                }
            }

            // 3D Sphere Body (Morphs cleanly from White Soft-Lit Sphere to Cyan-Blue Completed Sphere)
            if (burst > 0.15f) {
                draw3DSphere(
                    center = Offset(cx, cy),
                    radius = sphereRadius,
                    isDark = colors.isDark,
                    surface = colors.surface,
                    surfaceElevated = colors.surfaceElevated,
                    tintColor = activePrimaryColor
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            HyperOsCyanGlow.copy(alpha = burst),
                            Color(0xFF0088FF).copy(alpha = burst)
                        ),
                        start = Offset(cx, cy - sphereRadius),
                        end = Offset(cx, cy + sphereRadius)
                    ),
                    radius = sphereRadius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.30f * burst),
                    radius = sphereRadius - 1.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            } else {
                draw3DSphere(
                    center = Offset(cx, cy),
                    radius = sphereRadius,
                    isDark = colors.isDark,
                    surface = colors.surface,
                    surfaceElevated = colors.surfaceElevated,
                    tintColor = activePrimaryColor
                )
            }

            // Perimeter ring & front-hemisphere ribbon pass
            val ringRadius = sphereRadius * 0.99f
            val ringTopLeft = Offset(cx - ringRadius, cy - ringRadius)
            val ringSize = Size(ringRadius * 2f, ringRadius * 2f)
            val ringStroke = 5.dp.toPx()

            if (!isCompleted) {
                // Base track
                drawArc(
                    color = if (colors.isDark) colors.cardBorder.copy(alpha = 0.5f) else Color(0xFFEAEFF5),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = ringTopLeft,
                    size = ringSize,
                    style = Stroke(width = ringStroke)
                )

                if (isScanning) {
                    // Perimeter progress ring
                    drawArc(
                        brush = Brush.linearGradient(listOf(HyperOsCyanPrimary, HyperOsCyanGlow)),
                        startAngle = -90f,
                        sweepAngle = (scanProg * 360f).coerceAtLeast(22f),
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                    )
                    // Front hemisphere pass of 3D tilted gyroscopic ribbon (passes IN FRONT of lower hemisphere)
                    rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    HyperOsCyanPrimary.copy(alpha = 0.35f),
                                    HyperOsCyanGlow,
                                    Color(0xFF9DF0FF),
                                    HyperOsCyanPrimary.copy(alpha = 0.35f)
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = orbitTopLeft,
                            size = orbitSize,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val rad = (orbit * PI / 180.0)
                        if (sin(rad) >= 0.0) {
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = Offset(cx + (orbitRx * cos(rad)).toFloat(), cy + (orbitRy * sin(rad)).toFloat())
                            )
                        }
                    }
                } else {
                    // Settled uniform 360° circular ring scaled to health score + subtle orbiting highlight
                    val targetSweep = (360f * (score.coerceIn(25, 100) / 100f)) * entrance
                    drawArc(
                        brush = Brush.linearGradient(listOf(activePrimaryColor, HyperOsCyanGlow)),
                        startAngle = -90f,
                        sweepAngle = targetSweep,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                    )
                    rotate(degrees = orbit, pivot = Offset(cx, cy)) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.80f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy)
                            ),
                            startAngle = 0f,
                            sweepAngle = 62f,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = ringStroke * 0.85f, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        // Center Score + Superscript Unit/Denominator + Status + Pill Button inside Orb
        val centerTextColor = if (isCompleted) Color.White else colors.textPrimary
        val centerSubColor = if (isCompleted) Color.White.copy(alpha = 0.90f) else colors.textSecondary

        Column(
            modifier = Modifier
                .size(orbSize * 0.80f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onOrbOrButtonClick
                )
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = if (isScanning) "${(animatedScanProgState.value * 100).toInt()}" else "$animatedScore",
                    style = NovanexTextStyles.HeroScore,
                    color = centerTextColor
                )
                if (isScanning) {
                    Text(
                        text = "%",
                        style = NovanexTextStyles.SuperscriptUnit,
                        color = centerTextColor.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 9.dp, start = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusSubtitle,
                style = NovanexTextStyles.SmallMetadata,
                color = centerSubColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (buttonLabel != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val pillBg = when {
                    isCompleted -> Color.White.copy(alpha = 0.22f)
                    colors.isDark -> secondaryAccentColor.copy(alpha = 0.22f)
                    else -> colors.pillSurface
                }
                val pillTextColor = if (isCompleted) Color.White else secondaryAccentColor
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBg)
                        .clickable(onClick = onOrbOrButtonClick)
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                        .testTag(buttonTestTag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = buttonLabel,
                        style = NovanexTextStyles.ButtonText,
                        color = pillTextColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 2. Dual-Phase Orbital Speed Arc (Boost Speed)
 * Starts warm coral-orange (#FF5722) when probing and smoothly interpolates to cyan-blue (#00A8FF) as stabilized.
 */
@Composable
fun XiaomiBoostSpeedOrb(
    primaryNumber: String,
    unitSuffix: String,
    subtitle: String,
    phaseProgress: Float = 1f,
    ringColor: Color = HyperOsCyanPrimary,
    orbSize: Dp = 212.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current
    val animPhaseState = animateFloatAsState(
        targetValue = phaseProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "boost_phase"
    )
    val infinite = if (!reduceMotion) rememberInfiniteTransition(label = "boost_orbit_loop") else null
    val orbitAngleState = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "boost_orbit_angle"
    )

    Box(
        modifier = modifier.size(orbSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.47f
            val r = size.minDimension * 0.39f
            val angle = orbitAngleState?.value ?: 35f
            val phase = animPhaseState.value
            val dynamicArcColor = lerp(HyperOsCoral, ringColor, phase)

            // Ground shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = if (colors.isDark) 0.40f else 0.09f), Color.Transparent),
                    center = Offset(cx, cy + r * 1.08f),
                    radius = r * 0.85f
                ),
                topLeft = Offset(cx - r * 0.78f, cy + r * 0.90f),
                size = Size(r * 1.56f, r * 0.30f)
            )

            val orbitRx = r * 1.18f
            val orbitRy = r * 0.34f
            val orbitTopLeft = Offset(cx - orbitRx, cy - orbitRy)
            val orbitSize = Size(orbitRx * 2f, orbitRy * 2f)

            // Back half of 3D tilted orbital ring
            rotate(degrees = -22f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = dynamicArcColor.copy(alpha = 0.24f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = orbitTopLeft,
                    size = orbitSize,
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 3D Luminous Sphere
            draw3DSphere(
                center = Offset(cx, cy),
                radius = r,
                isDark = colors.isDark,
                surface = colors.surface,
                surfaceElevated = colors.surfaceElevated,
                tintColor = dynamicArcColor
            )

            // Perimeter 5dp arc + Front tilted orbital ribbon
            val ringRadius = r * 0.99f
            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            dynamicArcColor.copy(alpha = 0.35f),
                            dynamicArcColor,
                            Color.White.copy(alpha = 0.85f)
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(cx - ringRadius, cy - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            rotate(degrees = -22f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.linearGradient(listOf(dynamicArcColor.copy(alpha = 0.25f), dynamicArcColor)),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = orbitTopLeft,
                    size = orbitSize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                val rad = (angle * PI / 180.0)
                if (sin(rad) >= -0.15) {
                    drawCircle(
                        color = dynamicArcColor,
                        radius = 4.8.dp.toPx(),
                        center = Offset(cx + (orbitRx * cos(rad)).toFloat(), cy + (orbitRy * sin(rad)).toFloat())
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = primaryNumber,
                    style = NovanexTextStyles.HeroScore.copy(fontSize = 46.sp, lineHeight = 50.sp),
                    color = colors.textPrimary
                )
                if (unitSuffix.isNotBlank()) {
                    Text(
                        text = unitSuffix,
                        style = NovanexTextStyles.SuperscriptUnit,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = NovanexTextStyles.SmallMetadata,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * 3. 3D Translucent Coral Liquid-Plasma Orb (Cleaner)
 * Multi-layered harmonic sine ripples + translucent coral-peach gradient sphere + live ticker +
 * contracts cleanly into a 3D white sphere with Royal Blue broom icon when finished.
 */
@Composable
fun XiaomiCleanerWaveOrb(
    primaryValue: String,
    unitLabel: String,
    subtitle: String,
    scanPathTicker: String? = null,
    isFinished: Boolean = false,
    finishedLabel: String = "Finished cleaning",
    waveColor: Color = HyperOsCoral,
    active: Boolean = true,
    orbSize: Dp = 204.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current
    val infinite = if (active && !isFinished && !reduceMotion) rememberInfiniteTransition(label = "cleaner_wave_loop") else null
    val phaseState = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cleaner_wave_phase"
    )
    val finishProgressState = animateFloatAsState(
        targetValue = if (isFinished) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 320f),
        label = "cleaner_finish_morph"
    )

    Box(
        modifier = modifier.size(orbSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.48f
            val baseR = size.minDimension * 0.39f
            val phase = phaseState?.value ?: 0f
            val finishProg = finishProgressState.value

            // Ground shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = if (colors.isDark) 0.36f else 0.085f), Color.Transparent),
                    center = Offset(cx, cy + baseR * 1.06f),
                    radius = baseR * 0.86f
                ),
                topLeft = Offset(cx - baseR * 0.80f, cy + baseR * 0.88f),
                size = Size(baseR * 1.60f, baseR * 0.32f)
            )

            // Undulating harmonic coral plasma membrane layers (fade out on finish)
            val waveAlphaFactor = (1f - finishProg).coerceIn(0f, 1f)
            if (waveAlphaFactor > 0.02f) {
                val steps = 72
                for (layer in 0..1) {
                    val path = Path()
                    val amp = baseR * (if (layer == 0) 0.06f else 0.038f)
                    val layerRadius = baseR * (if (layer == 0) 1.08f else 1.03f)
                    val pOffset = if (layer == 0) phase else -phase * 1.35f
                    for (i in 0..steps) {
                        val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                        val wobble = sin(theta * 3f + pOffset) * 0.6f + cos(theta * 5f - pOffset) * 0.4f
                        val rr = layerRadius + amp * wobble
                        val x = cx + rr * cos(theta)
                        val y = cy + rr * sin(theta)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(
                        path = path,
                        color = HyperOsCoralSoft.copy(alpha = (if (layer == 0) 0.22f else 0.34f) * waveAlphaFactor),
                        style = Stroke(width = if (layer == 0) 7.dp.toPx() else 2.5.dp.toPx())
                    )
                }
            }

            // 3D Sphere Base
            draw3DSphere(
                center = Offset(cx, cy),
                radius = baseR,
                isDark = colors.isDark,
                surface = colors.surface,
                surfaceElevated = colors.surfaceElevated,
                tintColor = if (isFinished) HyperOsRoyalBlue else waveColor
            )

            // Translucent Coral-Peach liquid interior when not finished
            if (waveAlphaFactor > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HyperOsCoralSoft.copy(alpha = 0.14f * waveAlphaFactor),
                            waveColor.copy(alpha = 0.28f * waveAlphaFactor)
                        ),
                        center = Offset(cx + baseR * 0.15f, cy + baseR * 0.20f),
                        radius = baseR * 1.15f
                    ),
                    radius = baseR,
                    center = Offset(cx, cy)
                )
            }

            // Finished cleaning: draw crisp Royal Blue Broom / Sparkle vector inside white sphere
            if (finishProg > 0.25f) {
                val iconAlpha = finishProg.coerceIn(0f, 1f)
                val broomCenter = Offset(cx, cy - baseR * 0.14f)
                val s = baseR * 0.34f
                // Handle
                drawLine(
                    color = HyperOsRoyalBlue.copy(alpha = iconAlpha),
                    start = Offset(broomCenter.x + s * 0.55f, broomCenter.y - s * 0.72f),
                    end = Offset(broomCenter.x - s * 0.05f, broomCenter.y + s * 0.02f),
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Brush head trapezoid
                val brushPath = Path().apply {
                    moveTo(broomCenter.x - s * 0.38f, broomCenter.y - s * 0.08f)
                    lineTo(broomCenter.x + s * 0.24f, broomCenter.y + s * 0.22f)
                    lineTo(broomCenter.x - s * 0.12f, broomCenter.y + s * 0.75f)
                    lineTo(broomCenter.x - s * 0.70f, broomCenter.y + s * 0.45f)
                    close()
                }
                drawPath(
                    path = brushPath,
                    color = HyperOsRoyalBlue.copy(alpha = iconAlpha)
                )
                // Sparkle dot
                drawCircle(
                    color = HyperOsCyanGlow.copy(alpha = iconAlpha),
                    radius = 3.2.dp.toPx(),
                    center = Offset(broomCenter.x + s * 0.52f, broomCenter.y + s * 0.32f)
                )
            }
        }

        if (isFinished) {
            Text(
                text = finishedLabel,
                style = NovanexTextStyles.CardTitle,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = orbSize * 0.32f, start = 16.dp, end = 16.dp)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = primaryValue,
                        style = NovanexTextStyles.HeroScore.copy(fontSize = 36.sp, lineHeight = 40.sp),
                        color = colors.textPrimary
                    )
                    if (unitLabel.isNotBlank()) {
                        Text(
                            text = unitLabel,
                            style = NovanexTextStyles.SuperscriptUnit,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = 6.dp, start = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = scanPathTicker?.takeIf { it.isNotBlank() } ?: subtitle,
                    style = NovanexTextStyles.SmallMetadata,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 4. 3D Emerald Dot-Matrix Particle Radar Sphere (Security Scan)
 * 420+ spherical lattice points with zero per-frame allocations + radial harmonic swirl displacement.
 */
@Composable
fun XiaomiSecurityParticleOrb(
    countText: String,
    subtitle: String,
    scanItemTicker: String? = null,
    isScanning: Boolean = false,
    isCleanDone: Boolean = false,
    doneTitle: String = "Everything looks good",
    particleColor: Color = HyperOsEmerald,
    orbSize: Dp = 204.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current

    // Precompute 420 Fibonacci sphere lattice points once per composition (zero per-frame allocation)
    val latticePoints = remember {
        val count = 420
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        FloatArray(count * 3).also { arr ->
            for (i in 0 until count) {
                val y = 1.0 - (i.toDouble() / (count - 1)) * 2.0
                val radiusAtY = sqrt((1.0 - y * y).coerceAtLeast(0.0))
                val theta = goldenAngle * i
                arr[i * 3] = (cos(theta) * radiusAtY).toFloat()
                arr[i * 3 + 1] = y.toFloat()
                arr[i * 3 + 2] = (sin(theta) * radiusAtY).toFloat()
            }
        }
    }

    val doneMorphState = animateFloatAsState(
        targetValue = if (isCleanDone) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "sec_done_morph"
    )

    val infinite = if (!reduceMotion && !isCleanDone) rememberInfiniteTransition(label = "sec_particles_loop") else null
    val orbitState = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 3800 else 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sec_orbit_rad"
    )
    val turbulenceState = infinite?.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1900 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sec_turbulence"
    )

    Box(
        modifier = modifier.size(orbSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.47f
            val r = size.minDimension * 0.37f
            val rotY = orbitState?.value ?: 0.5f
            val turb = turbulenceState?.value ?: 0f
            val doneMorph = doneMorphState.value

            // Ground shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = if (colors.isDark) 0.36f else 0.085f), Color.Transparent),
                    center = Offset(cx, cy + r * 1.12f),
                    radius = r * 0.88f
                ),
                topLeft = Offset(cx - r * 0.80f, cy + r * 0.92f),
                size = Size(r * 1.60f, r * 0.32f)
            )

            // 420-dot 3D Spherical Cloud (contracts gently on completion)
            val cloudAlphaFactor = (1f - doneMorph * 0.88f).coerceIn(0f, 1f)
            if (cloudAlphaFactor > 0.05f) {
                val cosR = cos(rotY)
                val sinR = sin(rotY)
                val cloudRadius = r * (if (isScanning) 1.24f else 1.15f)
                val dotCount = latticePoints.size / 3
                val amp = if (isScanning) 0.09f else 0.035f
                for (i in 0 until dotCount) {
                    val x0 = latticePoints[i * 3]
                    val y0 = latticePoints[i * 3 + 1]
                    val z0 = latticePoints[i * 3 + 2]

                    val wave = 1f + amp * sin(x0 * 5f + turb) * cos(y0 * 4f - turb)
                    val xRot = x0 * cosR - z0 * sinR
                    val zRot = x0 * sinR + z0 * cosR
                    val depth = ((zRot + 1f) * 0.5f).coerceIn(0f, 1f)

                    val px = cx + xRot * cloudRadius * wave
                    val py = cy + y0 * cloudRadius * wave
                    val dotAlpha = (0.14f + 0.72f * depth) * cloudAlphaFactor
                    val dotRadius = (1.1.dp.toPx() + 1.4.dp.toPx() * depth)
                    drawCircle(
                        color = particleColor.copy(alpha = dotAlpha.coerceIn(0f, 1f)),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                }
            }

            // Crisp 3D Center Sphere
            draw3DSphere(
                center = Offset(cx, cy),
                radius = r * 0.88f,
                isDark = colors.isDark,
                surface = colors.surface,
                surfaceElevated = colors.surfaceElevated,
                tintColor = if (isCleanDone) HyperOsRoyalBlue else particleColor
            )

            // Royal Blue Shield + White Checkmark on Completion
            if (doneMorph > 0.25f) {
                val shieldR = r * 0.38f * doneMorph
                drawShieldWithCheckmark(
                    center = Offset(cx, cy - r * 0.12f),
                    radius = shieldR,
                    shieldColor = HyperOsRoyalBlue.copy(alpha = doneMorph),
                    checkColor = Color.White.copy(alpha = doneMorph)
                )
            }
        }

        if (isCleanDone) {
            Text(
                text = doneTitle,
                style = NovanexTextStyles.CardTitle,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = orbSize * 0.30f, start = 16.dp, end = 16.dp)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = countText,
                    style = NovanexTextStyles.HeroScore.copy(fontSize = 38.sp, lineHeight = 42.sp),
                    color = colors.textPrimary
                )
                Text(
                    text = scanItemTicker?.takeIf { it.isNotBlank() } ?: subtitle,
                    style = NovanexTextStyles.SmallMetadata,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 5. Battery Capacity Pill Block (#69D18A fill proportional to %)
 */
@Composable
fun XiaomiBatteryCapacityBlock(
    levelPercent: Int,
    statusLabel: String,
    subtitle: String,
    isCharging: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val animatedLevel by animateFloatAsState(
        targetValue = (levelPercent.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "xiaomi_battery_fill"
    )
    val fillBrush = if (levelPercent <= 20) {
        Brush.horizontalGradient(listOf(HyperOsCoralAlert, colors.warning))
    } else {
        Brush.horizontalGradient(listOf(HyperOsBatteryGreen, HyperOsEmerald))
    }
    val trackColor = if (colors.isDark) Color(0xFF1A3A28) else Color(0xFFCDEFD9)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedLevel.coerceAtLeast(0.08f))
                .background(fillBrush)
        )
        val primaryTextColor = if (levelPercent >= 52) Color.White else if (colors.isDark) Color.White else Color(0xFF0A2E1A)
        val secondaryTextColor = if (levelPercent >= 60) Color.White.copy(alpha = 0.92f) else if (colors.isDark) Color.White.copy(alpha = 0.86f) else Color(0xFF13462A)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = "$levelPercent",
                    style = NovanexTextStyles.HeroScore.copy(fontSize = 40.sp, lineHeight = 44.sp),
                    color = primaryTextColor
                )
                Text(
                    text = "%",
                    style = NovanexTextStyles.SuperscriptUnit,
                    color = primaryTextColor.copy(alpha = 0.92f),
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = statusLabel,
                    style = NovanexTextStyles.CardTitle,
                    color = primaryTextColor.copy(alpha = 0.96f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Text(
                text = subtitle,
                style = NovanexTextStyles.SmallMetadata,
                color = secondaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Immutable
data class BatteryChartSample(
    val levelPercent: Int,
    val timestampLabel: String
)

/**
 * Interactive smooth Canvas blue gradient battery discharge / live trace curve (100% - 25% grid).
 */
@Composable
fun XiaomiBatteryDischargeChart(
    samples: List<BatteryChartSample>,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    var selectedIdx by remember(samples.size) { mutableIntStateOf((samples.size - 1).coerceAtLeast(0)) }

    Column(modifier = modifier.fillMaxWidth()) {
        val currentSample = samples.getOrNull(selectedIdx.coerceIn(0, (samples.size - 1).coerceAtLeast(0)))
        if (currentSample != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentSample.levelPercent}%",
                    style = NovanexTextStyles.NumericMetric,
                    color = HyperOsRoyalBlue
                )
                Text(
                    text = currentSample.timestampLabel,
                    style = NovanexTextStyles.SmallMetadata,
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val gridStroke = colors.cardBorder.copy(alpha = 0.7f)
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .pointerInput(samples.size) {
                    if (samples.isEmpty()) return@pointerInput
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        selectedIdx = (ratio * (samples.size - 1)).toInt().coerceIn(0, samples.lastIndex)
                    }
                }
                .pointerInput(samples.size) {
                    if (samples.isEmpty()) return@pointerInput
                    detectDragGestures { change, _ ->
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        selectedIdx = (ratio * (samples.size - 1)).toInt().coerceIn(0, samples.lastIndex)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftPad = 34.dp.toPx()
                val rightPad = 10.dp.toPx()
                val topPad = 10.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

                // Horizontal reference grid lines for 100%, 75%, 50%, 25%
                listOf(100, 75, 50, 25).forEach { pct ->
                    val y = topPad + chartH * (1f - (pct / 100f))
                    drawLine(
                        color = gridStroke,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                if (samples.isNotEmpty()) {
                    val pts = if (samples.size == 1) listOf(samples.first(), samples.first()) else samples
                    val linePath = Path()
                    val areaPath = Path()
                    val stepX = chartW / (pts.size - 1).coerceAtLeast(1)

                    var prevX = leftPad
                    var prevY = topPad + chartH * (1f - (pts.first().levelPercent / 100f))
                    linePath.moveTo(prevX, prevY)
                    areaPath.moveTo(prevX, topPad + chartH)
                    areaPath.lineTo(prevX, prevY)

                    for (i in 1 until pts.size) {
                        val x = leftPad + i * stepX
                        val y = topPad + chartH * (1f - (pts[i].levelPercent.coerceIn(0, 100) / 100f))
                        val midX = (prevX + x) / 2f
                        linePath.cubicTo(midX, prevY, midX, y, x, y)
                        areaPath.cubicTo(midX, prevY, midX, y, x, y)
                        prevX = x
                        prevY = y
                    }
                    areaPath.lineTo(prevX, topPad + chartH)
                    areaPath.close()

                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                HyperOsRoyalBlue.copy(alpha = 0.26f),
                                HyperOsRoyalBlue.copy(alpha = 0.01f)
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )
                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(listOf(HyperOsCyanPrimary, HyperOsRoyalBlue)),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    val selIdx = selectedIdx.coerceIn(0, pts.lastIndex)
                    val selX = leftPad + selIdx * stepX
                    val selY = topPad + chartH * (1f - (pts[selIdx].levelPercent.coerceIn(0, 100) / 100f))
                    drawLine(
                        color = HyperOsRoyalBlue.copy(alpha = 0.35f),
                        start = Offset(selX, topPad),
                        end = Offset(selX, topPad + chartH),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(selX, selY))
                    drawCircle(color = HyperOsRoyalBlue, radius = 4.dp.toPx(), center = Offset(selX, selY))
                }
            }

            // Left percentage labels matching 100% - 25% grid
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(top = 2.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("100%", "75%", "50%", "25%").forEach { label ->
                    Text(
                        text = label,
                        style = NovanexTextStyles.SmallMetadata.copy(fontSize = 10.sp),
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

/**
 * 6. Deep Clean Occupied Storage Bar (#2979FF Occupied, #7CC4FA Cleanable, #EAECEF Available)
 */
@Composable
fun XiaomiStorageSegmentedBar(
    usedPercentText: String,
    occupiedLabel: String,
    availableText: String,
    usedFraction: Float,
    accessibleFraction: Float,
    occupiedLegend: String,
    availableLegend: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val animatedUsed by animateFloatAsState(
        targetValue = usedFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "xiaomi_storage_used"
    )
    val animatedAcc by animateFloatAsState(
        targetValue = accessibleFraction.coerceIn(0f, (1f - usedFraction).coerceAtLeast(0f)),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "xiaomi_storage_acc"
    )
    val trackColor = if (colors.isDark) colors.surfaceElevated else Color(0xFFEAECEF)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = usedPercentText.removeSuffix("%"),
                style = NovanexTextStyles.HeroScore.copy(fontSize = 50.sp, lineHeight = 54.sp),
                color = colors.textPrimary
            )
            Text(
                text = "%",
                style = NovanexTextStyles.SuperscriptUnit,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 9.dp, start = 2.dp)
            )
        }
        Text(
            text = occupiedLabel,
            style = NovanexTextStyles.Body,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(trackColor)
        ) {
            if (animatedUsed > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(animatedUsed.coerceAtLeast(0.02f))
                        .background(HyperOsRoyalBlue)
                )
            }
            if (animatedAcc > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(animatedAcc)
                        .background(Color(0xFF7CC4FA))
                )
            }
            val remainder = (1f - animatedUsed - animatedAcc).coerceAtLeast(0f)
            if (remainder > 0.01f) {
                Spacer(modifier = Modifier.weight(remainder))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = availableText,
                style = NovanexTextStyles.SmallMetadata,
                color = colors.textSecondary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = HyperOsRoyalBlue, label = occupiedLegend)
                LegendDot(color = Color(0xFF7CC4FA), label = availableLegend)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = LocalNovanexColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = NovanexTextStyles.SmallMetadata,
            color = colors.textSecondary
        )
    }
}

private fun DrawScope.draw3DSphere(
    center: Offset,
    radius: Float,
    isDark: Boolean,
    surface: Color,
    surfaceElevated: Color,
    tintColor: Color
) {
    val sphereColors = if (isDark) {
        listOf(
            surfaceElevated.copy(alpha = 0.98f),
            surface,
            tintColor.copy(alpha = 0.14f)
        )
    } else {
        listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFCFDFF),
            Color(0xFFEFF3F8)
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = sphereColors,
            center = Offset(center.x - radius * 0.24f, center.y - radius * 0.28f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    // Specular rim stroke
    drawCircle(
        color = if (isDark) tintColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.90f),
        radius = radius - 1.dp.toPx(),
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawShieldWithLightning(
    center: Offset,
    radius: Float,
    shieldColor: Color,
    boltColor: Color
) {
    val shield = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.86f, center.y - radius * 0.62f)
        cubicTo(
            center.x + radius * 0.88f, center.y + radius * 0.15f,
            center.x + radius * 0.45f, center.y + radius * 0.72f,
            center.x, center.y + radius * 1.02f
        )
        cubicTo(
            center.x - radius * 0.45f, center.y + radius * 0.72f,
            center.x - radius * 0.88f, center.y + radius * 0.15f,
            center.x - radius * 0.86f, center.y - radius * 0.62f
        )
        close()
    }
    drawPath(path = shield, color = shieldColor)

    val bolt = Path().apply {
        moveTo(center.x + radius * 0.10f, center.y - radius * 0.44f)
        lineTo(center.x - radius * 0.26f, center.y + radius * 0.06f)
        lineTo(center.x + radius * 0.04f, center.y + radius * 0.06f)
        lineTo(center.x - radius * 0.12f, center.y + radius * 0.50f)
        lineTo(center.x + radius * 0.28f, center.y - radius * 0.04f)
        lineTo(center.x - radius * 0.02f, center.y - radius * 0.04f)
        close()
    }
    drawPath(path = bolt, color = boltColor)
}

private fun DrawScope.drawShieldWithCheckmark(
    center: Offset,
    radius: Float,
    shieldColor: Color,
    checkColor: Color
) {
    val shield = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.85f, center.y - radius * 0.60f)
        cubicTo(
            center.x + radius * 0.86f, center.y + radius * 0.16f,
            center.x + radius * 0.44f, center.y + radius * 0.70f,
            center.x, center.y + radius * 0.98f
        )
        cubicTo(
            center.x - radius * 0.44f, center.y + radius * 0.70f,
            center.x - radius * 0.86f, center.y + radius * 0.16f,
            center.x - radius * 0.85f, center.y - radius * 0.60f
        )
        close()
    }
    drawPath(path = shield, color = shieldColor)

    val check = Path().apply {
        moveTo(center.x - radius * 0.34f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.08f, center.y + radius * 0.28f)
        lineTo(center.x + radius * 0.38f, center.y - radius * 0.24f)
    }
    drawPath(
        path = check,
        color = checkColor,
        style = Stroke(width = (radius * 0.20f).coerceAtLeast(2.5.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
