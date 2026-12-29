package com.seedwall.app.motion

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import com.seedwall.app.domain.model.DeviceTier

data class DeviceCapabilities(
    val tier: DeviceTier,
    val totalRamGb: Float,
    val cpuCores: Int,
    val isLowRam: Boolean,
    val refreshRateHz: Float
)

/**
 * Auto-detects device capability on startup with safe fallbacks so flagship devices
 * auto-enable blur transitions & bouncy motion while budget/low-end devices stay smooth.
 */
object DeviceTierDetector {
    fun detect(context: Context): DeviceCapabilities {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val totalRamGb = memInfo.totalMem.toFloat() / (1024f * 1024f * 1024f)
            val isLowRam = am.isLowRamDevice
            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
            val refreshHz = display?.refreshRate ?: 60f

            val isFlagship = !isLowRam && (
                (totalRamGb >= 7.2f && cores >= 8) ||
                    (totalRamGb >= 5.5f && refreshHz >= 90f)
                )

            DeviceCapabilities(
                tier = if (isFlagship) DeviceTier.FLAGSHIP else DeviceTier.STANDARD_LOW,
                totalRamGb = totalRamGb,
                cpuCores = cores,
                isLowRam = isLowRam,
                refreshRateHz = refreshHz
            )
        }.getOrElse {
            DeviceCapabilities(
                tier = DeviceTier.STANDARD_LOW,
                totalRamGb = 0f,
                cpuCores = 4,
                isLowRam = false,
                refreshRateHz = 60f
            )
        }
    }
}
