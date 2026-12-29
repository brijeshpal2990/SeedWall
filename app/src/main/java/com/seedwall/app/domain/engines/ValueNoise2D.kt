package com.seedwall.app.domain.engines

import kotlin.math.floor

/**
 * Fast deterministic 2D value noise & FBM used across TOPO, FLOW, WAVES, and NOISE engines.
 */
class ValueNoise2D(seed: Long) {
    private val perm = IntArray(512)

    init {
        val base = IntArray(256) { it }
        var state = seed * 6364136223846793005L + 1442695040888963407L
        for (i in 255 downTo 1) {
            state = state * 6364136223846793005L + 1442695040888963407L
            val j = ((state ushr 33) % (i + 1)).toInt()
            val tmp = base[i]
            base[i] = base[j]
            base[j] = tmp
        }
        for (i in 0 until 512) {
            perm[i] = base[i and 255]
        }
    }

    private fun fade(t: Float): Float = t * t * t * (t * (t * 6f - 15f) + 10f)

    private fun hash(ix: Int, iy: Int): Float {
        val h = perm[(perm[ix and 255] + (iy and 255)) and 255]
        return h.toFloat() / 255f
    }

    fun sample(x: Float, y: Float): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val u = fade(fx)
        val v = fade(fy)
        val n00 = hash(ix, iy)
        val n10 = hash(ix + 1, iy)
        val n01 = hash(ix, iy + 1)
        val n11 = hash(ix + 1, iy + 1)
        val nx0 = n00 + (n10 - n00) * u
        val nx1 = n01 + (n11 - n01) * u
        return nx0 + (nx1 - nx0) * v
    }

    fun fbm(x: Float, y: Float, octaves: Int = 4): Float {
        var value = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            value += sample(x * freq, y * freq) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2.02f
        }
        return if (norm > 0f) value / norm else 0f
    }
}
