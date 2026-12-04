package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.model.WalkingPace
import com.example.ui.theme.CalorieFitTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive horizontal motion track featuring a live articulated walker/runner sprite,
 * scrolling background scenery, moving pace motes, and goal-flag celebration particles.
 */
@Composable
fun AnimatedStepRunnerTrack(
    steps: Int,
    goal: Int,
    walkingPace: WalkingPace,
    liveCadenceSpm: Int,
    modifier: Modifier = Modifier
) {
    val safeGoal = goal.coerceAtLeast(1)
    val rawProgress = (steps.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val goalReached = steps >= safeGoal
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 500),
        label = "runner_track_progress"
    )

    val boostAnim = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val strideDurationMs = when {
        liveCadenceSpm >= 115 || walkingPace == WalkingPace.BRISK -> 620
        liveCadenceSpm > 0 || walkingPace == WalkingPace.MODERATE -> 850
        else -> 1150
    }

    val infiniteTransition = rememberInfiniteTransition(label = "step_runner_loop")
    val stridePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = strideDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "runner_stride_phase"
    )

    val sceneryScroll by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = strideDurationMs * 3, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "runner_scenery_scroll"
    )

    val semantic = CalorieFitTheme.colors
    val skyTintTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (semantic.isDark) 0.72f else 0.5f)
    val skyTintBottom = MaterialTheme.colorScheme.surfaceContainerHigh
    val runnerColor = if (goalReached) semantic.brandAccent else MaterialTheme.colorScheme.primary
    val accentColor = semantic.brandAccentBright
    val groundLineColor = MaterialTheme.colorScheme.outline
    val cloudColor = if (semantic.isDark) {
        MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
    }
    val pendingFlagColor = semantic.carbsAccent
    val confettiColors = listOf(
        semantic.brandAccent,
        semantic.carbsAccent,
        semantic.proteinAccent,
        semantic.fatAccent
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                role = Role.Button,
                onClickLabel = "Animate stride burst"
            ) {
                scope.launch {
                    boostAnim.snapTo(0f)
                    boostAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 650, easing = LinearEasing)
                    )
                }
            }
            .testTag("steps_moving_runner_track")
            .semantics {
                contentDescription = "Animated runner moving along step goal track"
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padX = 20.dp.toPx()
            val trackW = (w - padX * 2f).coerceAtLeast(1f)
            val groundY = h - 14.dp.toPx()

            // Sky backdrop gradient
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(skyTintTop, skyTintBottom)
                ),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )

            // Moving clouds drifting across sky
            for (c in 0..2) {
                val cloudProgress = (sceneryScroll + c * 0.34f) % 1f
                val cloudX = w * (1.1f - cloudProgress * 1.25f)
                val cloudY = (11f + (c % 2) * 7f).dp.toPx()
                drawCircle(color = cloudColor, radius = 7.dp.toPx(), center = Offset(cloudX, cloudY))
                drawCircle(color = cloudColor, radius = 5.dp.toPx(), center = Offset(cloudX - 6.dp.toPx(), cloudY + 1.5.dp.toPx()))
                drawCircle(color = cloudColor, radius = 5.5.dp.toPx(), center = Offset(cloudX + 6.dp.toPx(), cloudY + 1.5.dp.toPx()))
            }

            // Base ground track + filled progress trail
            drawLine(
                color = groundLineColor,
                start = Offset(padX, groundY),
                end = Offset(w - padX, groundY),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Scrolling ground dashes
            val dashSpacing = 22.dp.toPx()
            val dashOffset = sceneryScroll * dashSpacing
            var dashX = padX - dashOffset
            while (dashX < w - padX) {
                if (dashX >= padX) {
                    drawLine(
                        color = groundLineColor.copy(alpha = 0.45f),
                        start = Offset(dashX, groundY + 5.dp.toPx()),
                        end = Offset((dashX + 8.dp.toPx()).coerceAtMost(w - padX), groundY + 5.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                dashX += dashSpacing
            }

            val runnerX = padX + trackW * animatedProgress
            if (animatedProgress > 0f) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(runnerColor, accentColor),
                        startX = padX,
                        endX = runnerX
                    ),
                    start = Offset(padX, groundY),
                    end = Offset(runnerX, groundY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Trailing motion motes behind runner
            for (m in 0..2) {
                val motePhase = (sceneryScroll * 2f + m * 0.33f) % 1f
                val moteX = (runnerX - 10.dp.toPx() - motePhase * 28.dp.toPx()).coerceAtLeast(padX)
                val moteY = groundY - 8.dp.toPx() - sin(motePhase * PI).toFloat() * 10.dp.toPx()
                val moteAlpha = (1f - motePhase) * 0.55f
                if (runnerX > padX + 8.dp.toPx()) {
                    drawCircle(
                        color = accentColor.copy(alpha = moteAlpha),
                        radius = (2.8f - motePhase * 1.4f).dp.toPx(),
                        center = Offset(moteX, moteY)
                    )
                }
            }

            // Goal flag on the right with waving pennant
            val flagX = w - padX
            val flagTopY = groundY - 26.dp.toPx()
            drawLine(
                color = if (goalReached) runnerColor else groundLineColor,
                start = Offset(flagX, groundY),
                end = Offset(flagX, flagTopY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            val wave = sin(stridePhase) * 2.dp.toPx()
            val pennant = Path().apply {
                moveTo(flagX, flagTopY)
                lineTo(flagX - 13.dp.toPx(), flagTopY + 5.dp.toPx() + wave)
                lineTo(flagX, flagTopY + 11.dp.toPx())
                close()
            }
            drawPath(
                path = pennant,
                color = if (goalReached) runnerColor else pendingFlagColor
            )

            // Articulated moving walker/runner figure
            val swing = sin(stridePhase)
            val lift = kotlin.math.abs(cos(stridePhase))
            val bounce = lift * 2.2.dp.toPx() + sin(boostAnim.value * PI).toFloat() * 7.dp.toPx()
            val hipY = groundY - 12.dp.toPx() - bounce
            val shoulderY = hipY - 11.dp.toPx()
            val headCenterY = shoulderY - 5.5.dp.toPx()
            val leanX = 2.dp.toPx()

            // Head
            drawCircle(
                color = runnerColor,
                radius = 3.8.dp.toPx(),
                center = Offset(runnerX + leanX, headCenterY)
            )
            // Torso
            drawLine(
                color = runnerColor,
                start = Offset(runnerX + leanX * 0.8f, shoulderY),
                end = Offset(runnerX, hipY),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Front & back arms swinging opposite to legs
            val armReach = 7.5.dp.toPx() * swing
            drawLine(
                color = accentColor,
                start = Offset(runnerX + leanX * 0.7f, shoulderY + 1.dp.toPx()),
                end = Offset(runnerX + armReach, shoulderY + 7.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = runnerColor.copy(alpha = 0.8f),
                start = Offset(runnerX + leanX * 0.7f, shoulderY + 1.dp.toPx()),
                end = Offset(runnerX - armReach, shoulderY + 7.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Striding legs
            val legStride = 8.5.dp.toPx() * swing
            val footLiftA = if (swing > 0) 2.5.dp.toPx() * swing else 0f
            val footLiftB = if (swing < 0) 2.5.dp.toPx() * (-swing) else 0f
            drawLine(
                color = runnerColor,
                start = Offset(runnerX, hipY),
                end = Offset(runnerX - legStride, groundY - footLiftA),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor,
                start = Offset(runnerX, hipY),
                end = Offset(runnerX + legStride, groundY - footLiftB),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Tap-burst or Goal-Reached celebration confetti particles
            val celebrationActive = goalReached || (boostAnim.value > 0f && boostAnim.value < 1f)
            if (celebrationActive) {
                val pAlpha = if (boostAnim.value in 0.01f..0.99f) 1f - boostAnim.value else 0.75f
                val burstProgress = if (boostAnim.value in 0.01f..0.99f) boostAnim.value else (sceneryScroll % 1f)
                val originX = if (goalReached && boostAnim.value == 0f) flagX else runnerX
                val originY = hipY
                for (i in 0 until 6) {
                    val angle = -PI.toFloat() * (0.15f + 0.14f * i)
                    val radius = (6.dp.toPx()) + burstProgress * 22.dp.toPx()
                    val px = originX + cos(angle) * radius
                    val py = originY + sin(angle) * radius
                    drawCircle(
                        color = confettiColors[i % confettiColors.size].copy(alpha = pAlpha),
                        radius = 2.4.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

/**
 * Ambient orbiting rings & floating particles behind onboarding hero artwork.
 */
@Composable
fun FloatingOnboardingBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "onboarding_orbs_loop")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "onboarding_phase"
    )
    val semantic = CalorieFitTheme.colors
    val ringColor = MaterialTheme.colorScheme.primary
    val satelliteBrand = semantic.brandAccent
    val satelliteCarbs = semantic.carbsAccent
    val satelliteProtein = semantic.proteinAccent

    Box(
        modifier = modifier
            .testTag("onboarding_moving_orbs"),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val orbitRadius = 114.dp.toPx()

            drawCircle(
                color = ringColor.copy(alpha = if (semantic.isDark) 0.22f else 0.12f),
                radius = orbitRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx())
            )

            val satellites = listOf(
                Triple(0f, satelliteBrand, 6.dp.toPx()),
                Triple(2.1f, satelliteCarbs, 5.dp.toPx()),
                Triple(4.2f, satelliteProtein, 5.dp.toPx())
            )
            satellites.forEach { (offset, color, radius) ->
                val theta = phase + offset
                val sx = cx + cos(theta) * orbitRadius
                val sy = cy + sin(theta) * (orbitRadius * 0.85f)
                drawCircle(
                    color = color.copy(alpha = 0.35f),
                    radius = radius * 1.8f,
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = color.copy(alpha = 0.8f),
                    radius = radius,
                    center = Offset(sx, sy)
                )
            }
        }
        content()
    }
}
