package com.example.audio

data class AudioRange(val start: Double, val end: Double)

object AudioRangeUtils {
    fun validateAudioRange(range: AudioRange, duration: Double): String? {
        if (!duration.isFinite() || duration <= 0.0) return "El audio no tiene una duración válida."
        if (!range.start.isFinite() || !range.end.isFinite()) return "El rango debe contener tiempos válidos."
        if (range.start < 0.0 || range.end > duration + 0.01) return "El rango debe estar dentro de la duración del audio."
        if (range.end <= range.start) return "El final debe ser posterior al inicio."
        return null
    }

    fun getInitialPreviewRange(range: AudioRange, previewSeconds: Double = 5.0): AudioRange {
        return AudioRange(range.start, minOf(range.end, range.start + previewSeconds))
    }

    fun getFinalPreviewRange(range: AudioRange): AudioRange {
        return AudioRange(maxOf(range.start, range.end - 10.0), range.end)
    }
}
