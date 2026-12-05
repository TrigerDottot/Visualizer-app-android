package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

object FftAnalyzer {
    private const val MIN_DECIBELS = -100.0
    private const val MAX_DECIBELS = -30.0

    fun computeFrequencies(waveform: FloatArray): IntArray {
        val n = waveform.size
        if (n < 2 || (n and (n - 1)) != 0) return IntArray(0)

        val real = DoubleArray(n)
        val imag = DoubleArray(n)

        // Blackman window matching Web Audio AnalyserNode
        val alpha = 0.16
        val a0 = (1.0 - alpha) / 2.0
        val a1 = 0.5
        val a2 = alpha / 2.0
        for (i in 0 until n) {
            val phase = 2.0 * PI * i / (n - 1)
            val window = a0 - a1 * cos(phase) + a2 * cos(2.0 * phase)
            real[i] = waveform[i].toDouble() * window
        }

        fftInPlace(real, imag)

        val binCount = n / 2
        val result = IntArray(binCount)
        val range = MAX_DECIBELS - MIN_DECIBELS
        for (i in 0 until binCount) {
            val re = real[i]
            val im = imag[i]
            val magnitude = sqrt(re * re + im * im) / n
            val db = if (magnitude > 1e-10) 20.0 * log10(magnitude) else MIN_DECIBELS
            val normalized = ((db - MIN_DECIBELS) / range).coerceIn(0.0, 1.0)
            result[i] = (normalized * 255.0).toInt().coerceIn(0, 255)
        }
        return result
    }

    private fun fftInPlace(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val half = len / 2
            val angleStep = -2.0 * PI / len
            val wLenCos = cos(angleStep)
            val wLenSin = sin(angleStep)
            var i = 0
            while (i < n) {
                var wCos = 1.0
                var wSin = 0.0
                for (k in 0 until half) {
                    val evenIdx = i + k
                    val oddIdx = evenIdx + half
                    val tRe = real[oddIdx] * wCos - imag[oddIdx] * wSin
                    val tIm = real[oddIdx] * wSin + imag[oddIdx] * wCos
                    real[oddIdx] = real[evenIdx] - tRe
                    imag[oddIdx] = imag[evenIdx] - tIm
                    real[evenIdx] = real[evenIdx] + tRe
                    imag[evenIdx] = imag[evenIdx] + tIm

                    val nextCos = wCos * wLenCos - wSin * wLenSin
                    wSin = wCos * wLenSin + wSin * wLenCos
                    wCos = nextCos
                }
                i += len
            }
            len = len shl 1
        }
    }
}
