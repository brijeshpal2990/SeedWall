package com.seedwall.app.domain.astro

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor

data class MoonPhaseInfo(
    /** 0.0 = New Moon, 0.25 = First Quarter, 0.5 = Full Moon, 0.75 = Last Quarter */
    val phase: Double,
    /** 0.0 = completely dark, 1.0 = full illumination */
    val illumination: Double,
    val labelEn: String,
    val labelHi: String
)

data class YearProgressInfo(
    val year: Int,
    val dayOfYear: Int,
    val totalDays: Int,
    val percent: Double
)

/**
 * Pure offline astronomical & calendar calculations (zero internet required).
 */
object AstroMath {
    private const val SYNODIC_MONTH = 29.53058867
    private const val KNOWN_NEW_MOON_JD = 2451550.1 // 2000-01-06 18:14 UT

    fun julianDate(date: LocalDate): Double {
        var y = date.year
        var m = date.monthValue
        val d = date.dayOfMonth
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    fun moonPhase(date: LocalDate = LocalDate.now()): MoonPhaseInfo {
        val jd = julianDate(date)
        val raw = (jd - KNOWN_NEW_MOON_JD) / SYNODIC_MONTH
        val phase = raw - floor(raw)
        val illumination = 0.5 * (1.0 - cos(2.0 * PI * phase))
        val (en, hi) = when {
            phase < 0.0625 || phase >= 0.9375 -> "New Moon" to "अमावस्या"
            phase < 0.1875 -> "Waxing Crescent" to "शुक्ल द्वितीया"
            phase < 0.3125 -> "First Quarter" to "अर्ध चंद्र"
            phase < 0.4375 -> "Waxing Gibbous" to "शुक्ल पक्ष"
            phase < 0.5625 -> "Full Moon" to "पूर्णिमा"
            phase < 0.6875 -> "Waning Gibbous" to "कृष्ण पक्ष"
            phase < 0.8125 -> "Last Quarter" to "अंतिम चतुर्थी"
            else -> "Waning Crescent" to "कृष्ण द्वितीया"
        }
        return MoonPhaseInfo(phase, illumination, en, hi)
    }

    fun yearProgress(date: LocalDate = LocalDate.now()): YearProgressInfo {
        val total = if (date.isLeapYear) 366 else 365
        val day = date.dayOfYear.coerceIn(1, total)
        return YearProgressInfo(
            year = date.year,
            dayOfYear = day,
            totalDays = total,
            percent = (day.toDouble() / total.toDouble()) * 100.0
        )
    }

    /**
     * Returns solar tint factor in [0f..1f]: 0 = midnight deep cool, 0.5 = midday bright, 1 = warm dusk.
     */
    fun timeOfDayFactor(time: LocalTime = LocalTime.now()): Float {
        val hour = time.hour + time.minute / 60f
        return when {
            hour < 5f -> 0.0f
            hour < 8f -> (hour - 5f) / 3f * 0.4f
            hour < 16f -> 0.4f + ((hour - 8f) / 8f) * 0.2f
            hour < 19.5f -> 0.6f + ((hour - 16f) / 3.5f) * 0.4f
            else -> (1f - ((hour - 19.5f) / 4.5f)).coerceIn(0f, 1f)
        }
    }
}
