package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.CalorieFitLogo
import com.example.ui.theme.CalorieFitTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isProfileLoaded: Boolean,
    hasCompletedOnboarding: Boolean,
    onNavigateNext: (goToHome: Boolean) -> Unit
) {
    val scale = remember { Animatable(0.86f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(durationMillis = 500))
    }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 450))
    }

    LaunchedEffect(isProfileLoaded, hasCompletedOnboarding) {
        if (isProfileLoaded) {
            delay(950)
            onNavigateNext(hasCompletedOnboarding)
        }
    }

    val isDark = CalorieFitTheme.colors.isDark
    val bgColor = MaterialTheme.colorScheme.background
    val mintTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f)
    val wavePrimary = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    }
    val waveSecondary = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.14f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(mintTop, bgColor, bgColor)
                )
            )
            .testTag("splash_screen")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val backWave = Path().apply {
                moveTo(0f, h * 0.80f)
                cubicTo(w * 0.30f, h * 0.72f, w * 0.68f, h * 0.88f, w, h * 0.77f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = backWave, color = waveSecondary)

            val frontWave = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.28f, h * 0.92f, w * 0.65f, h * 0.79f, w, h * 0.86f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = frontWave, color = wavePrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp)
                .alpha(alpha.value)
                .scale(scale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CalorieFitLogo(size = 88.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "CalorieFit",
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Track Calories. Reach Your Goals.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
