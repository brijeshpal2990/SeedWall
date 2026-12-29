package com.seedwall.app.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.ui.components.SeedWallLogoMark
import com.seedwall.app.ui.theme.LocalMattePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SmoothOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SmoothInOut = CubicBezierEasing(0.45f, 0f, 0.2f, 1f)

/**
 * Silky 60/120fps Cold-Open Launch Glide / Flow Animation.
 *
 * Uses strictly GPU-composited graphicsLayer transforms (ZERO per-frame full-screen blur!)
 * and mounts Explore only after the exit settles so every single frame runs butter-smooth.
 */
@Composable
fun LaunchGlideOverlay(
    strings: AppStrings,
    onFinished: () -> Unit
) {
    val p = LocalMattePalette.current

    val topRibbonProgress = remember { Animatable(0f) }
    val bottomRibbonProgress = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val logoOffsetY = remember { Animatable(26f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Choreographed entrance (no CPU/GPU-heavy blur!)
        launch {
            topRibbonProgress.animateTo(1f, tween(durationMillis = 820, easing = SmoothOutExpo))
        }
        launch {
            delay(60)
            bottomRibbonProgress.animateTo(1f, tween(durationMillis = 860, easing = SmoothOutExpo))
        }
        launch {
            delay(140)
            logoAlpha.animateTo(1f, tween(durationMillis = 420, easing = SmoothInOut))
        }
        launch {
            delay(140)
            logoScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 220f))
        }
        launch {
            delay(140)
            logoOffsetY.animateTo(0f, tween(durationMillis = 560, easing = SmoothOutExpo))
        }
        launch {
            delay(280)
            textAlpha.animateTo(1f, tween(durationMillis = 380, easing = SmoothInOut))
        }
        launch {
            delay(280)
            textOffsetY.animateTo(0f, tween(durationMillis = 480, easing = SmoothOutExpo))
        }

        // Brief confident hold so user actually enjoys the mark
        delay(980)

        // Smooth parting glide exit
        val exitJob = launch {
            exitScale.animateTo(1.04f, tween(durationMillis = 280, easing = SmoothInOut))
        }
        exitAlpha.animateTo(0f, tween(durationMillis = 280, easing = SmoothInOut))
        exitJob.join()
        onFinished()
    }

    val topColors = if (p.isDark) {
        listOf(Color(0xFF1F2B36), Color(0xFF2D2B27), Color(0xFF423E38))
    } else {
        listOf(Color(0xFFA6B6C4), Color(0xFFD0C9BD), Color(0xFF6A655D))
    }
    val botColors = if (p.isDark) {
        listOf(Color(0xFF2B2A26), Color(0xFF3E3A33), Color(0xFF1E2D3A))
    } else {
        listOf(Color(0xFFD8D3C8), Color(0xFF8C867C), Color(0xFF3D5060))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(p.bgCanvas),
        contentAlignment = Alignment.Center
    ) {
        // Static-path top ribbon layer moved purely on GPU via graphicsLayer!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = topRibbonProgress.value
                    translationY = -(1f - t) * 260f
                    alpha = 0.25f + t * 0.75f
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                topColors.forEachIndexed { idx, col ->
                    val yBase = h * (0.14f + idx * 0.048f)
                    val path = Path().apply {
                        moveTo(-20f, -20f)
                        lineTo(w + 20f, -20f)
                        lineTo(w + 20f, yBase - h * 0.07f)
                        cubicTo(
                            w * 0.68f, yBase + h * 0.13f,
                            w * 0.30f, yBase - h * 0.09f,
                            -20f, yBase + h * 0.09f
                        )
                        close()
                    }
                    drawPath(path, col.copy(alpha = 0.88f - idx * 0.14f))
                    if (idx == 0) {
                        val accent = Path().apply {
                            moveTo(-20f, yBase + h * 0.09f)
                            cubicTo(
                                w * 0.30f, yBase - h * 0.09f,
                                w * 0.68f, yBase + h * 0.13f,
                                w + 20f, yBase - h * 0.07f
                            )
                        }
                        drawPath(accent, Color(0xFF2D5E8C).copy(alpha = 0.35f), style = Stroke(width = 3f))
                    }
                }
            }
        }

        // Static-path bottom ribbon layer moved purely on GPU via graphicsLayer!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = bottomRibbonProgress.value
                    translationY = (1f - t) * 260f
                    alpha = 0.25f + t * 0.75f
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                botColors.forEachIndexed { idx, col ->
                    val yBase = h * (0.87f - idx * 0.05f)
                    val path = Path().apply {
                        moveTo(-20f, h + 20f)
                        lineTo(w + 20f, h + 20f)
                        lineTo(w + 20f, yBase - h * 0.10f)
                        cubicTo(
                            w * 0.66f, yBase + h * 0.09f,
                            w * 0.34f, yBase - h * 0.12f,
                            -20f, yBase + h * 0.07f
                        )
                        close()
                    }
                    drawPath(path, col.copy(alpha = 0.90f - idx * 0.14f))
                    if (idx == 2) {
                        val accent = Path().apply {
                            moveTo(-20f, yBase + h * 0.07f)
                            cubicTo(
                                w * 0.34f, yBase - h * 0.12f,
                                w * 0.66f, yBase + h * 0.09f,
                                w + 20f, yBase - h * 0.10f
                            )
                        }
                        drawPath(accent, Color(0xFF2D5E8C).copy(alpha = 0.32f), style = Stroke(width = 3f))
                    }
                }
            }
        }

        // Center Logo & Wordmark with silky spring + glide
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    translationY = logoOffsetY.value
                }
            ) {
                SeedWallLogoMark(modifier = Modifier.size(116.dp))
            }
            Spacer(Modifier.height(14.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = p.inkPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.offlineTag,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = p.inkSecondary
                )
            }
        }
    }
}
