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
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandGreenBright
import com.example.ui.theme.BrandGreenLight
import com.example.ui.theme.CarbsAmber
import com.example.ui.theme.FatGold
import com.example.ui.theme.ProteinPurple
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitOrbSpec(
    val radiusFractionX: Float,
    val radiusFractionY: Float,
    val phaseOffsetRad: Float,
    val speedCycles: Int,
    val dotRadiusDp: Float,
    val color: Color,
    val alpha: Float
)

/**
 * Ambient moving calorie & macro energy orbs orbiting gently around the dashboard ring.
 * Tapping triggers a finite radiating burst of energy sparks.
 */
@Composable
fun FloatingEnergyOrbsCanvas(
    isOverTarget: Boolean,
    modifier: Modifier = Modifier,
    burstTriggerFraction: Float = 0f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "calorie_orbs_loop")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "calorie_orbs_phase"
    )

    val primaryGlow = if (isOverTarget) CarbsAmber else BrandGreen
    val secondaryGlow = if (isOverTarget) FatGold else BrandGreenBright

    val orbs = remember(primaryGlow, secondaryGlow) {
        listOf(
            OrbitOrbSpec(0.42f, 0.34f, 0.0f, 1, 7.5f, primaryGlow, 0.36f),
            OrbitOrbSpec(0.38f, 0.41f, 1.3f, 2, 6.0f, ProteinPurple, 0.34f),
            OrbitOrbSpec(0.45f, 0.30f, 2.5f, 1, 6.5f, CarbsAmber, 0.34f),
            OrbitOrbSpec(0.35f, 0.44f, 3.8f, 2, 5.5f, FatGold, 0.36f),
            OrbitOrbSpec(0.46f, 0.38f, 4.9f, 1, 5.0f, secondaryGlow, 0.32f),
            OrbitOrbSpec(0.31f, 0.28f, 5.6f, 3, 4.0f, BrandGreenLight, 0.28f)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "Animated moving nutrition and energy orbs"
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        orbs.forEachIndexed { idx, orb ->
            val angle = phase * orb.speedCycles + orb.phaseOffsetRad
            val wobble = sin(phase * 2f + idx) * 6.dp.toPx()
            val x = cx + cos(angle) * (size.width * orb.radiusFractionX) + wobble
            val y = cy + sin(angle) * (size.height * orb.radiusFractionY) - wobble * 0.5f
            val r = orb.dotRadiusDp.dp.toPx()

            drawCircle(
                color = orb.color.copy(alpha = orb.alpha * 0.45f),
                radius = r * 1.9f,
                center = Offset(x, y)
            )
            drawCircle(
                color = orb.color.copy(alpha = orb.alpha),
                radius = r,
                center = Offset(x, y)
            )
        }

        if (burstTriggerFraction > 0f && burstTriggerFraction < 1f) {
            val burstAlpha = (1f - burstTriggerFraction).coerceIn(0f, 1f)
            val maxRadius = size.minDimension * 0.48f
            val count = 10
            for (i in 0 until count) {
                val theta = ((i.toFloat() / count) * 2.0 * PI).toFloat() + burstTriggerFraction * 0.6f
                val dist = (size.minDimension * 0.16f) + maxRadius * burstTriggerFraction
                val bx = cx + cos(theta) * dist
                val by = cy + sin(theta) * dist
                val sparkColor = when (i % 4) {
                    0 -> primaryGlow
                    1 -> ProteinPurple
                    2 -> CarbsAmber
                    else -> FatGold
                }
                drawCircle(
                    color = sparkColor.copy(alpha = burstAlpha * 0.85f),
                    radius = (4.5f * (1f - burstTriggerFraction * 0.5f)).dp.toPx(),
                    center = Offset(bx, by)
                )
            }
        }
    }
}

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

    val trackSurface = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val skyTintTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val skyTintBottom = trackSurface
    val runnerColor = if (goalReached) BrandGreen else MaterialTheme.colorScheme.primary
    val accentColor = BrandGreenBright
    val groundLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val cloudColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)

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
                color = if (goalReached) BrandGreen else groundLineColor,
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
                color = if (goalReached) BrandGreen else CarbsAmber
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
                val colors = listOf(BrandGreen, CarbsAmber, ProteinPurple, FatGold)
                for (i in 0 until 6) {
                    val angle = -PI.toFloat() * (0.15f + 0.14f * i)
                    val radius = (6.dp.toPx()) + burstProgress * 22.dp.toPx()
                    val px = originX + cos(angle) * radius
                    val py = originY + sin(angle) * radius
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = pAlpha),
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
    val ringColor = MaterialTheme.colorScheme.primary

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
                color = ringColor.copy(alpha = 0.12f),
                radius = orbitRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx())
            )

            val satellites = listOf(
                Triple(0f, BrandGreen, 6.dp.toPx()),
                Triple(2.1f, CarbsAmber, 5.dp.toPx()),
                Triple(4.2f, ProteinPurple, 5.dp.toPx())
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
