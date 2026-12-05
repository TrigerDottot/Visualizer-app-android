package com.example.render

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import com.example.model.GradientStop
import kotlin.math.cos
import kotlin.math.sin

object GradientHelper {
    private val fallbackStops = listOf(
        GradientStop("#7dd3fc"),
        GradientStop("#c084fc")
    )

    fun normalizeGradientStops(stops: List<GradientStop>): List<GradientStop> {
        val valid = stops.filter { it.color.isNotBlank() }
        return when {
            valid.isEmpty() -> fallbackStops
            valid.size == 1 -> listOf(valid[0], valid[0])
            else -> valid
        }
    }

    fun moveGradientStop(stops: List<GradientStop>, index: Int, direction: Int): List<GradientStop> {
        val nextIndex = index + direction
        if (index !in stops.indices || nextIndex !in stops.indices) return stops.toList()
        val result = stops.toMutableList()
        val temp = result[index]
        result[index] = result[nextIndex]
        result[nextIndex] = temp
        return result
    }

    fun removeGradientStop(stops: List<GradientStop>, index: Int): List<GradientStop> {
        if (stops.size <= 2 || index !in stops.indices) return stops.toList()
        return stops.filterIndexed { i, _ -> i != index }
    }

    fun parseHexColor(hex: String, fallback: Int = Color.WHITE): Int {
        return runCatching {
            val normalized = if (hex.startsWith("#")) hex else "#$hex"
            Color.parseColor(normalized)
        }.getOrDefault(fallback)
    }

    fun createLinearGradientShader(
        stops: List<GradientStop>,
        angleDegrees: Float,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ): Shader {
        val normalized = normalizeGradientStops(stops)
        val radians = Math.toRadians(angleDegrees.toDouble())
        val centerX = x + width / 2f
        val centerY = y + height / 2f
        val offsetX = (cos(radians) * width / 2f).toFloat()
        val offsetY = (sin(radians) * height / 2f).toFloat()
        val colors = normalized.map { parseHexColor(it.color) }.toIntArray()
        val positions = FloatArray(normalized.size) { index ->
            index.toFloat() / (normalized.size - 1).coerceAtLeast(1)
        }
        return LinearGradient(
            centerX - offsetX,
            centerY - offsetY,
            centerX + offsetX,
            centerY + offsetY,
            colors,
            positions,
            Shader.TileMode.CLAMP
        )
    }
}
