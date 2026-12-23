package com.example.core.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.Formatters
import com.example.domain.models.CleanupResult
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.NovanexTextStyles
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NovanexCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && !reduceMotion) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "card_press"
    )

    val topColor = if (elevated && colors.isDark) colors.surfaceElevated else colors.surface
    val bottomColor = colors.surface
    val borderColor by animateColorAsState(
        targetValue = when {
            pressed && onClick != null -> colors.secondaryAccent.copy(alpha = 0.55f)
            accentBorder != null -> accentBorder.copy(alpha = 0.65f)
            colors.isDark -> colors.cardBorder.copy(alpha = 0.65f)
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "card_border"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                if (onClick != null) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = if (borderColor == Color.Transparent) null else BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (colors.isDark) {
                        Modifier.background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    } else {
                        Modifier.background(colors.surface)
                    }
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NovanexLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val colors = LocalNovanexColors.current
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val radius = this.size.minDimension * 0.44f

        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 90).toDouble())
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(listOf(colors.surfaceElevated, colors.surface))
        )
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(listOf(colors.accent, colors.secondaryAccent)),
            style = Stroke(width = this.size.minDimension * 0.07f)
        )

        val sparkPath = Path().apply {
            moveTo(cx - radius * 0.32f, cy + radius * 0.36f)
            lineTo(cx - radius * 0.14f, cy - radius * 0.30f)
            lineTo(cx + radius * 0.14f, cy + radius * 0.16f)
            lineTo(cx + radius * 0.34f, cy - radius * 0.38f)
        }
        drawPath(
            path = sparkPath,
            brush = Brush.linearGradient(listOf(colors.accent, colors.secondaryAccent)),
            style = Stroke(width = this.size.minDimension * 0.09f, cap = StrokeCap.Round)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovanexTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val colors = LocalNovanexColors.current
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = NovanexTextStyles.LargeDashboardHeading.copy(
                        fontSize = if (onBack == null) 28.sp else 24.sp,
                        lineHeight = if (onBack == null) 34.sp else 30.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = NovanexTextStyles.SmallMetadata,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = colors.textPrimary
                    )
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            titleContentColor = colors.textPrimary
        )
    )
}

@Composable
fun StaggeredEntrance(
    delayIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        visible = true
    }
    if (reduceMotion) {
        content()
    } else {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(
                animationSpec = tween(durationMillis = 260, delayMillis = (delayIndex * 35).coerceAtMost(240))
            ) + slideInVertically(
                initialOffsetY = { it / 10 },
                animationSpec = tween(durationMillis = 280, delayMillis = (delayIndex * 35).coerceAtMost(240))
            )
        ) {
            content()
        }
    }
}

data class ChartSlice(
    val label: String,
    val valueBytes: Long,
    val color: Color
)

@Composable
fun DonutStorageChart(
    slices: List<ChartSlice>,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    strokeWidth: Dp = 20.dp
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current
    var targetSweep by remember { mutableStateOf(0f) }
    LaunchedEffect(slices) { targetSweep = 1f }
    val animatedSweepState = animateFloatAsState(
        targetValue = if (reduceMotion) 1f else targetSweep,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )
    val total = slices.sumOf { it.valueBytes }.coerceAtLeast(1L)
    val leadColor = slices.firstOrNull { it.valueBytes > 0L }?.color ?: colors.accent

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val sweepFactor = animatedSweepState.value
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(leadColor.copy(alpha = 0.12f * sweepFactor), Color.Transparent)
                )
            )

            drawArc(
                color = colors.surfaceElevated,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            var currentAngle = -90f
            slices.filter { it.valueBytes > 0L }.forEach { slice ->
                val rawSweep = (slice.valueBytes.toFloat() / total.toFloat()) * 360f * sweepFactor
                val gap = if (rawSweep > 4f) 2.5f else 0f
                drawArc(
                    color = slice.color,
                    startAngle = currentAngle,
                    sweepAngle = (rawSweep - gap).coerceAtLeast(0.5f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                currentAngle += rawSweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                targetState = centerValue,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "donut_center_val"
            ) { value ->
                Text(
                    text = value,
                    style = NovanexTextStyles.NumericMetric,
                    color = colors.textPrimary
                )
            }
            Text(
                text = centerLabel,
                style = NovanexTextStyles.SmallMetadata,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun PulseStatusDot(
    color: Color,
    active: Boolean = true,
    modifier: Modifier = Modifier,
    dotSize: Dp = 10.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val pulseState = if (active && !reduceMotion) {
        rememberInfiniteTransition(label = "pulse_dot").animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
    } else {
        null
    }
    Canvas(modifier = modifier.size(dotSize)) {
        val t = pulseState?.value ?: 0.7f
        val r = this.size.minDimension / 2f
        drawCircle(
            color = color.copy(alpha = 0.28f * t),
            radius = r * (0.75f + 0.25f * t)
        )
        drawCircle(
            color = color,
            radius = r * 0.48f
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = NovanexTextStyles.SmallMetadata,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PermissionGateCard(
    title: String,
    description: String,
    icon: ImageVector = Icons.Rounded.Security,
    primaryButtonLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryButtonLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    NovanexCard(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        accentBorder = colors.secondaryAccent.copy(alpha = 0.5f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.secondaryAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondaryAccent
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = NovanexTextStyles.CardTitle,
                color = colors.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = description,
            style = NovanexTextStyles.Body,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("permission_primary_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color(0xFF042215)
                )
            ) {
                Text(primaryButtonLabel, style = NovanexTextStyles.ButtonText, maxLines = 1)
            }
            if (secondaryButtonLabel != null && onSecondaryAction != null) {
                OutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("permission_secondary_btn"),
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(
                        secondaryButtonLabel,
                        style = NovanexTextStyles.ButtonText,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun HonestLimitationBanner(
    text: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    val colors = LocalNovanexColors.current
    val tint = if (isWarning) colors.warning else colors.secondaryAccent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = NovanexTextStyles.SmallMetadata,
            color = colors.textSecondary
        )
    }
}

@Composable
fun LoadingStateView(
    message: String = stringResource(R.string.state_loading),
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = message,
            style = NovanexTextStyles.Body,
            color = colors.textSecondary
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.Rounded.FolderOpen,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = NovanexTextStyles.CardTitle,
            color = colors.textPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = NovanexTextStyles.SmallMetadata,
                color = colors.textSecondary
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onAction) {
                Text(actionLabel, color = colors.accent)
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    itemCount: Int,
    totalBytes: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNovanexColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = colors.error
            )
        },
        title = {
            Text(
                text = stringResource(R.string.cleaner_confirm_title),
                style = NovanexTextStyles.ScreenTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.cleaner_confirm_body,
                    itemCount,
                    Formatters.formatBytes(totalBytes)
                ),
                style = NovanexTextStyles.Body,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_btn")
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun CleanupResultDialog(
    result: CleanupResult,
    onDismiss: () -> Unit
) {
    val colors = LocalNovanexColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = colors.accent
            )
        },
        title = {
            Text(
                text = stringResource(R.string.cleaner_result_title),
                style = NovanexTextStyles.ScreenTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.cleaner_result_deleted, result.deletedCount),
                    style = NovanexTextStyles.Body,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(
                        R.string.cleaner_result_bytes,
                        Formatters.formatBytes(result.deletedBytes)
                    ),
                    style = NovanexTextStyles.CardTitle,
                    color = colors.accent
                )
                if (result.failedCount > 0) {
                    Text(
                        text = stringResource(R.string.cleaner_result_failed, result.failedCount),
                        style = NovanexTextStyles.SmallMetadata,
                        color = colors.error
                    )
                }
                if (result.skippedCount > 0) {
                    Text(
                        text = stringResource(R.string.cleaner_result_skipped, result.skippedCount),
                        style = NovanexTextStyles.SmallMetadata,
                        color = colors.warning
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.secondaryAccent,
                    contentColor = Color.White
                )
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        }
    )
}

@Composable
fun NovanexBlueSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = HyperOsBlue,
            checkedBorderColor = HyperOsBlue,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (colors.isDark) colors.surfaceElevated else Color(0xFFD5DAE3),
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun NovanexSkeletonBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    val colors = LocalNovanexColors.current
    val base = if (colors.isDark) colors.surfaceElevated else Color(0xFFEBEFF5)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(base)
    )
}

