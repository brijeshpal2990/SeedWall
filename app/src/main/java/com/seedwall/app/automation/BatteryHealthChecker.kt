package com.seedwall.app.automation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

data class BatteryHealthStatus(
    val isIgnoringBatteryOptimizations: Boolean,
    val isPowerSaveMode: Boolean
) {
    val isHealthyForHourly: Boolean get() = isIgnoringBatteryOptimizations && !isPowerSaveMode
}

object BatteryHealthChecker {
    fun check(context: Context): BatteryHealthStatus {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val ignoring = pm.isIgnoringBatteryOptimizations(context.packageName)
        val saving = pm.isPowerSaveMode
        return BatteryHealthStatus(ignoring, saving)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }
}
