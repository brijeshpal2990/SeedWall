package com.seedwall.app.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.seedwall.app.domain.model.DeviceTier

data class MotionSettings(
    val deviceTier: DeviceTier = DeviceTier.STANDARD_LOW,
    val blurEnabled: Boolean = false,
    val springMotionEnabled: Boolean = false,
    val launchAnimEnabled: Boolean = true
) {
    /** Global blur radius applied during navigation transitions/sheets (API 31+ safe) */
    val activeModalBlurRadius: Dp get() = if (blurEnabled) 10.dp else 0.dp
    val launchDurationMs: Int get() = if (springMotionEnabled || blurEnabled) 880 else 460

    fun <T> bouncySpring(): FiniteAnimationSpec<T> = if (springMotionEnabled || blurEnabled) {
        spring(dampingRatio = 0.74f, stiffness = 360f)
    } else {
        tween(durationMillis = 180)
    }

    fun <T> sheetSpring(): FiniteAnimationSpec<T> = if (springMotionEnabled || blurEnabled) {
        spring(dampingRatio = 0.76f, stiffness = 300f)
    } else {
        tween(durationMillis = 200)
    }

    fun <T> quickTickSpring(): FiniteAnimationSpec<T> = if (springMotionEnabled || blurEnabled) {
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    } else {
        tween(durationMillis = 140)
    }
}

val LocalMotionSettings = compositionLocalOf { MotionSettings() }
