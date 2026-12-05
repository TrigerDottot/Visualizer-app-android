package com.example.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BackgroundLayer
import com.example.model.KaleidoscopeVisualizerLayer
import com.example.model.OscillatorSource
import com.example.model.OscillatorVisualizerLayer
import com.example.model.ProjectState
import com.example.model.SpectrumPreset
import com.example.model.SpectrumVisualizerLayer
import com.example.model.TexturePattern
import com.example.model.VisualizerLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

class CompositionRenderer(private val context: Context) {
    private val imageCache = LinkedHashMap<String, Bitmap>(4, 0.75f, true)
    private var cachedBgKey: String? = null
    private var cachedBgBitmap: Bitmap? = null
    private val previousSpectrumById = HashMap<String, IntArray>()
    private val typefaceCache = HashMap<String, Typeface>()

    private val bgFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#090b12")
    }

    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val texturePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val visPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun resetSmoothing() {
        previousSpectrumById.clear()
    }

    fun clearCaches() {
        imageCache.clear()
        cachedBgBitmap?.recycle()
        cachedBgBitmap = null
        cachedBgKey = null
        previousSpectrumById.clear()
    }

    fun renderComposition(
        canvas: Canvas,
        project: ProjectState,
        timeMs: Double,
        width: Int,
        height: Int,
        frequencies: IntArray? = null,
        sampleRate: Int = 44100,
        fftSize: Int = 512,
        waveform: FloatArray? = null
    ) {
        if (width <= 0 || height <= 0) return

        val scaleX = width / 1000f
        val scaleY = height / 562.5f
        val uniformScale = min(scaleX, scaleY)

        canvas.save()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgFillPaint)

        val needsKaleidoscopeBg = project.visualizers.any { it is KaleidoscopeVisualizerLayer } &&
            (!project.background.localPath.isNullOrBlank() || project.background.texture.enabled)

        val backgroundSurface = if (needsKaleidoscopeBg) {
            getOrBuildBackgroundBitmap(project.background, width, height)
        } else {
            null
        }

        if (backgroundSurface != null) {
            canvas.drawBitmap(backgroundSurface, 0f, 0f, null)
        } else {
            renderBackground(canvas, project.background, width, height)
        }

        for (visualizer in project.visualizers) {
            val smoothedFrequencies = if (frequencies != null && frequencies.isNotEmpty()) {
                val rise = (visualizer as? SpectrumVisualizerLayer)?.riseSmoothing ?: project.spectrum.riseSmoothing
                val fall = (visualizer as? SpectrumVisualizerLayer)?.fallSmoothing ?: project.spectrum.fallSmoothing
                val prev = previousSpectrumById[visualizer.id]
                val next = smoothSpectrumData(frequencies, prev, rise, fall, visualizer.sensitivity)
                previousSpectrumById[visualizer.id] = next
                next
            } else {
                null
            }

            renderVisualizer(
                canvas = canvas,
                visualizer = visualizer,
                timeMs = timeMs,
                width = width,
                height = height,
                frequencies = smoothedFrequencies,
                waveform = waveform,
                sampleRate = sampleRate,
                fftSize = fftSize,
                uniformScale = uniformScale,
                backgroundBitmap = backgroundSurface
            )
        }

        for (text in project.texts) {
            canvas.save()
            canvas.translate(text.x * width / 100f, text.y * height / 100f)
            canvas.rotate(text.rotation)

            val audioPulse = if (text.reactive && frequencies != null && frequencies.isNotEmpty()) {
                val b0 = frequencies[0]
                val b1 = frequencies[min(1, frequencies.size - 1)]
                1f + ((b0 + b1) / (2f * 255f)) * 0.25f
            } else {
                1f
            }
            val finalScale = text.scale * audioPulse

            textPaint.reset()
            textPaint.isAntiAlias = true
            textPaint.color = GradientHelper.parseHexColor(text.color, Color.WHITE)
            textPaint.alpha = (text.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
            textPaint.textSize = max(4f, text.fontSize * uniformScale * finalScale)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = resolveTypeface(text.fontFamily)
            textPaint.letterSpacing = if (textPaint.textSize > 0f) {
                (text.letterSpacing * uniformScale) / textPaint.textSize
            } else 0f

            if (text.shadow > 0f) {
                textPaint.setShadowLayer(text.shadow * uniformScale, 0f, 0f, Color.argb(204, 0, 0, 0))
            }
            if (text.blur > 0f) {
                textPaint.maskFilter = BlurMaskFilter(max(0.5f, text.blur * uniformScale), BlurMaskFilter.Blur.NORMAL)
            }

            val fm = textPaint.fontMetrics
            val baselineOffset = -(fm.ascent + fm.descent) / 2f
            canvas.drawText(text.text, 0f, baselineOffset, textPaint)
            canvas.restore()
        }

        canvas.restore()
    }

    private fun getOrBuildBackgroundBitmap(bg: BackgroundLayer, width: Int, height: Int): Bitmap? {
        val key = "${width}x${height}:${bg.hashCode()}"
        if (cachedBgKey == key && cachedBgBitmap != null && !cachedBgBitmap!!.isRecycled) {
            return cachedBgBitmap
        }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgFillPaint)
        renderBackground(c, bg, width, height)
        cachedBgBitmap?.recycle()
        cachedBgBitmap = bmp
        cachedBgKey = key
        return bmp
    }

    private fun renderBackground(canvas: Canvas, layer: BackgroundLayer, width: Int, height: Int) {
        val path = layer.localPath
        if (!path.isNullOrBlank()) {
            val bitmap = loadBitmap(path)
            if (bitmap != null && !bitmap.isRecycled) {
                canvas.save()
                imagePaint.reset()
                imagePaint.isAntiAlias = true
                imagePaint.isFilterBitmap = true
                imagePaint.alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
                imagePaint.colorFilter = buildImageColorFilter(
                    brightness = layer.brightness,
                    contrast = layer.contrast,
                    saturation = layer.saturation
                )

                canvas.translate(layer.x * width / 100f, layer.y * height / 100f)
                canvas.rotate(layer.rotation)
                canvas.scale(
                    (if (layer.flipX) -1f else 1f) * layer.scale,
                    (if (layer.flipY) -1f else 1f) * layer.scale
                )

                val ratio = max(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
                val drawW = bitmap.width * ratio
                val drawH = bitmap.height * ratio
                val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
                canvas.drawBitmap(bitmap, null, dst, imagePaint)
                canvas.restore()
            }
        }

        val t = layer.texture
        if (t.enabled) {
            canvas.save()
            texturePaint.reset()
            texturePaint.isAntiAlias = true
            val baseColor = GradientHelper.parseHexColor(t.color, Color.WHITE)
            texturePaint.color = baseColor
            texturePaint.alpha = (t.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
            texturePaint.strokeWidth = max(1f, t.size * 0.15f)
            texturePaint.style = if (t.pattern == TexturePattern.DOTS) Paint.Style.FILL else Paint.Style.STROKE

            canvas.translate(width / 2f, height / 2f)
            canvas.rotate(t.angle)
            val spacing = max(4f, t.spacing)
            val maxDim = max(width, height).toFloat()

            when (t.pattern) {
                TexturePattern.DOTS -> {
                    var x = -maxDim
                    while (x < maxDim) {
                        var y = -maxDim
                        while (y < maxDim) {
                            canvas.drawRect(x, y, x + t.size, y + t.size, texturePaint)
                            y += spacing
                        }
                        x += spacing
                    }
                }
                TexturePattern.LINES -> {
                    var x = -maxDim
                    while (x < maxDim) {
                        canvas.drawLine(x, -maxDim, x, maxDim, texturePaint)
                        x += spacing
                    }
                }
                TexturePattern.GRID -> {
                    var x = -maxDim
                    while (x < maxDim) {
                        canvas.drawLine(x, -maxDim, x, maxDim, texturePaint)
                        x += spacing
                    }
                    var y = -maxDim
                    while (y < maxDim) {
                        canvas.drawLine(-maxDim, y, maxDim, y, texturePaint)
                        y += spacing
                    }
                }
            }
            canvas.restore()
        }
    }

    private fun renderVisualizer(
        canvas: Canvas,
        visualizer: VisualizerLayer,
        timeMs: Double,
        width: Int,
        height: Int,
        frequencies: IntArray?,
        waveform: FloatArray?,
        sampleRate: Int,
        fftSize: Int,
        uniformScale: Float,
        backgroundBitmap: Bitmap?
    ) {
        canvas.save()
        canvas.translate(visualizer.x * width / 100f, visualizer.y * height / 100f)
        canvas.rotate(visualizer.rotation)
        canvas.scale(visualizer.scale, visualizer.scale)
        if (visualizer.inclination != 0f) {
            val skewX = tan(Math.toRadians(visualizer.inclination.toDouble())).toFloat()
            canvas.skew(skewX, 0f)
        }

        visPaint.reset()
        visPaint.isAntiAlias = true
        visPaint.alpha = (visualizer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()

        if (visualizer.shadow > 0f) {
            visPaint.setShadowLayer(
                visualizer.shadow * uniformScale,
                0f,
                0f,
                Color.argb(204, 0, 0, 0)
            )
        }
        if (visualizer.blur > 0f) {
            visPaint.maskFilter = BlurMaskFilter(
                max(0.5f, visualizer.blur * uniformScale),
                BlurMaskFilter.Blur.NORMAL
            )
        }

        if (visualizer.useGradient) {
            visPaint.shader = GradientHelper.createLinearGradientShader(
                stops = visualizer.gradient,
                angleDegrees = visualizer.gradientAngle,
                x = -500f * uniformScale,
                y = -281.25f * uniformScale,
                width = 1000f * uniformScale,
                height = 562.5f * uniformScale
            )
        } else {
            visPaint.shader = null
            visPaint.color = GradientHelper.parseHexColor(visualizer.color, Color.parseColor("#7dd3fc"))
            visPaint.alpha = (visualizer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        }

        when (visualizer) {
            is SpectrumVisualizerLayer -> {
                canvas.save()
                canvas.scale(uniformScale, uniformScale)
                drawSpectrum(canvas, visualizer, timeMs, frequencies, sampleRate, fftSize)
                canvas.restore()
            }
            is OscillatorVisualizerLayer -> {
                canvas.save()
                canvas.scale(uniformScale, uniformScale)
                drawOscillator(canvas, visualizer, timeMs, frequencies, waveform)
                canvas.restore()
            }
            is KaleidoscopeVisualizerLayer -> {
                drawKaleidoscope(canvas, visualizer, width, height, frequencies, backgroundBitmap)
            }
        }

        canvas.restore()
    }

    private fun drawSpectrum(
        canvas: Canvas,
        s: SpectrumVisualizerLayer,
        timeMs: Double,
        frequencies: IntArray?,
        sampleRate: Int,
        fftSize: Int
    ) {
        val count = max(4, s.count)
        val logicalWidth = 1000f
        val slice = getFrequencySlice(frequencies, sampleRate, fftSize, s.minFrequency, s.maxFrequency)
        val points = buildSpectrumPoints(slice, count, logicalWidth, s.maxHeight, timeMs, s.maxHeight)
        val slot = logicalWidth / count
        val barWidth = max(1f, slot * min(1f, max(0.05f, s.barWidth * (1f - s.barSpacing))))

        when (s.preset) {
            SpectrumPreset.BARS -> {
                visPaint.style = Paint.Style.FILL
                for (pt in points) {
                    canvas.drawRect(pt.x - barWidth / 2f, pt.y, pt.x + barWidth / 2f, 0f, visPaint)
                    if (s.mirror) {
                        canvas.drawRect(pt.x - barWidth / 2f, 0f, pt.x + barWidth / 2f, -pt.y, visPaint)
                    }
                }
            }
            SpectrumPreset.BLOCKS -> {
                visPaint.style = Paint.Style.FILL
                for (pt in points) {
                    drawBlocks(canvas, pt.x, pt.y, barWidth, s.blockGap, s.blockHeight, s.blockRounding, s.mirror)
                }
            }
            SpectrumPreset.POINTS, SpectrumPreset.DOTS -> {
                visPaint.style = Paint.Style.FILL
                val divisor = if (s.preset == SpectrumPreset.DOTS) 4.2f else 3f
                val radius = max(1f, s.size / divisor)
                for (pt in points) {
                    canvas.drawCircle(pt.x, pt.y, radius, visPaint)
                    if (s.mirror) {
                        canvas.drawCircle(pt.x, -pt.y, radius, visPaint)
                    }
                }
            }
            SpectrumPreset.AREA -> {
                visPaint.style = Paint.Style.FILL
                val path = Path()
                points.forEachIndexed { index, pt ->
                    if (index == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                path.lineTo(points.last().x, 0f)
                path.lineTo(points.first().x, 0f)
                path.close()
                canvas.drawPath(path, visPaint)
                if (s.mirror) {
                    val mirrorPath = Path()
                    points.forEachIndexed { index, pt ->
                        if (index == 0) mirrorPath.moveTo(pt.x, -pt.y) else mirrorPath.lineTo(pt.x, -pt.y)
                    }
                    mirrorPath.lineTo(points.last().x, 0f)
                    mirrorPath.lineTo(points.first().x, 0f)
                    mirrorPath.close()
                    canvas.drawPath(mirrorPath, visPaint)
                }
            }
            SpectrumPreset.LINES -> {
                visPaint.style = Paint.Style.STROKE
                visPaint.strokeWidth = max(1.5f, s.size / 6f)
                visPaint.strokeCap = Paint.Cap.ROUND
                visPaint.strokeJoin = Paint.Join.ROUND
                val path = Path()
                points.forEachIndexed { index, pt ->
                    if (index == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                canvas.drawPath(path, visPaint)
                if (s.mirror) {
                    val mirrorPath = Path()
                    points.forEachIndexed { index, pt ->
                        if (index == 0) mirrorPath.moveTo(pt.x, -pt.y) else mirrorPath.lineTo(pt.x, -pt.y)
                    }
                    canvas.drawPath(mirrorPath, visPaint)
                }
            }
            SpectrumPreset.RADIAL -> {
                visPaint.style = Paint.Style.STROKE
                visPaint.strokeWidth = max(1.5f, barWidth * 0.65f)
                visPaint.strokeCap = Paint.Cap.ROUND
                val baseRadius = max(20f, logicalWidth * 0.22f)
                for (i in 0 until count) {
                    val angle = (i.toDouble() / count) * PI * 2.0 - PI / 2.0
                    val y = points[i].y
                    val cosA = cos(angle).toFloat()
                    val sinA = sin(angle).toFloat()
                    canvas.drawLine(
                        cosA * baseRadius,
                        sinA * baseRadius,
                        cosA * (baseRadius - y),
                        sinA * (baseRadius - y),
                        visPaint
                    )
                    if (s.mirror) {
                        val innerRadius = max(8f, baseRadius + y * 0.45f)
                        canvas.drawLine(
                            cosA * baseRadius,
                            sinA * baseRadius,
                            cosA * innerRadius,
                            sinA * innerRadius,
                            visPaint
                        )
                    }
                }
            }
        }
    }

    private fun drawBlocks(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        gap: Float,
        blockHeight: Float,
        rounding: Float,
        mirror: Boolean
    ) {
        val totalHeight = abs(y)
        val step = max(1f, blockHeight)
        val count = min(64, max(1, ceil(totalHeight / step).toInt()))
        val unit = max(1f, step - gap)

        for (block in 0 until count) {
            val blockY = -(block + 1) * step + gap
            val actualH = min(unit, totalHeight - block * step)
            if (actualH <= 0f) continue
            val r = min(rounding, min(width / 2f, actualH / 2f))
            val left = x - width / 2f
            val right = x + width / 2f
            if (r <= 0f) {
                canvas.drawRect(left, blockY, right, blockY + actualH, visPaint)
                if (mirror) {
                    canvas.drawRect(left, -blockY - actualH, right, -blockY, visPaint)
                }
            } else {
                canvas.drawRoundRect(left, blockY, right, blockY + actualH, r, r, visPaint)
                if (mirror) {
                    canvas.drawRoundRect(left, -blockY - actualH, right, -blockY, r, r, visPaint)
                }
            }
        }
    }

    private fun drawOscillator(
        canvas: Canvas,
        v: OscillatorVisualizerLayer,
        timeMs: Double,
        frequencies: IntArray?,
        waveform: FloatArray?
    ) {
        val count = v.samples.coerceIn(2, 2048)
        val amplitude = max(0f, v.amplitude) * max(1f, v.maxHeight)
        visPaint.style = Paint.Style.STROKE
        visPaint.strokeWidth = max(0.5f, v.lineWidth)
        visPaint.strokeCap = Paint.Cap.ROUND
        visPaint.strokeJoin = Paint.Join.ROUND

        val path = Path()
        for (i in 0 until count) {
            val x = -500f + i * 1000f / max(1, count - 1)
            val normalized = when (v.source) {
                OscillatorSource.FFT -> {
                    if (frequencies != null && frequencies.isNotEmpty()) {
                        val idx = (i * (frequencies.size - 1)) / max(1, count - 1)
                        (frequencies[idx] / 255f - 0.5f) * 2f
                    } else {
                        (sin(timeMs * 0.004 + i * 0.08) * 0.35).toFloat()
                    }
                }
                OscillatorSource.WAVEFORM -> {
                    if (waveform != null && waveform.isNotEmpty()) {
                        val idx = (i * (waveform.size - 1)) / max(1, count - 1)
                        waveform[idx].coerceIn(-1f, 1f)
                    } else {
                        (sin(timeMs * 0.004 + i * 0.08) * 0.35).toFloat()
                    }
                }
            }
            val y = -normalized * amplitude
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, visPaint)
    }

    private fun drawKaleidoscope(
        canvas: Canvas,
        v: KaleidoscopeVisualizerLayer,
        width: Int,
        height: Int,
        frequencies: IntArray?,
        backgroundBitmap: Bitmap?
    ) {
        val segments = v.segments.coerceIn(2, 128)
        val depth = v.reflectionDepth.coerceIn(1, 8)
        val response = v.audioResponse.coerceIn(0f, 1f)
        val audio = if (frequencies != null && frequencies.isNotEmpty()) frequencies[0] / 255f else 0f
        val minHalf = min(width, height) / 2f
        val radius = max(1f, min(minHalf, v.radius.coerceIn(0f, 1f) * minHalf * (1f + audio * response)))

        if (backgroundBitmap != null && !backgroundBitmap.isRecycled) {
            val halfAngleDeg = 180f / segments
            val dstRect = RectF(-width / 2f, -height / 2f, width / 2f, height / 2f)
            for (layer in 0 until depth) {
                val layerRadius = radius * (1f - layer.toFloat() / (depth + 1))
                val arcRect = RectF(-layerRadius, -layerRadius, layerRadius, layerRadius)
                for (segment in 0 until segments) {
                    val angleDeg = segment * 360f / segments
                    canvas.save()
                    canvas.rotate(angleDeg)
                    val wedge = Path().apply {
                        moveTo(0f, 0f)
                        arcTo(arcRect, -halfAngleDeg, halfAngleDeg * 2f, false)
                        close()
                    }
                    canvas.clipPath(wedge)
                    if (segment % 2 == 1) {
                        canvas.scale(-1f, 1f)
                    }
                    canvas.drawBitmap(backgroundBitmap, null, dstRect, null)
                    canvas.restore()
                }
            }
            return
        }

        visPaint.style = Paint.Style.STROKE
        visPaint.strokeWidth = max(2f, minHalf * 0.008f)
        visPaint.strokeCap = Paint.Cap.ROUND
        for (segment in 0 until segments) {
            val angleDeg = segment * 360f / segments
            val sample = if (frequencies != null && frequencies.isNotEmpty()) {
                val idx = (segment * frequencies.size) / segments
                frequencies[idx.coerceIn(0, frequencies.lastIndex)] / 255f
            } else {
                0f
            }
            val pulse = 1f + sample * response * 0.35f
            canvas.save()
            canvas.rotate(angleDeg)
            canvas.drawLine(0f, 0f, radius * pulse, 0f, visPaint)
            canvas.restore()
        }
    }

    private fun loadBitmap(path: String): Bitmap? {
        imageCache[path]?.let { if (!it.isRecycled) return it }
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp = runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull() ?: return null
        if (imageCache.size >= 4) {
            val oldest = imageCache.keys.firstOrNull()
            if (oldest != null) imageCache.remove(oldest)
        }
        imageCache[path] = bmp
        return bmp
    }

    private fun resolveTypeface(familyName: String): Typeface {
        typefaceCache[familyName]?.let { return it }
        val resolved = when (familyName.lowercase().trim()) {
            "space grotesk" -> ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.SANS_SERIF
            "plus jakarta sans" -> ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
            "jetbrains mono", "monospace" -> ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
            "playfair display", "serif" -> ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
            else -> Typeface.SANS_SERIF
        }
        typefaceCache[familyName] = resolved
        return resolved
    }

    companion object {
        data class SpectrumPoint(val x: Float, val y: Float)

        fun getFrequencySlice(
            frequencies: IntArray?,
            sampleRate: Int,
            fftSize: Int,
            minFrequency: Float,
            maxFrequency: Float
        ): IntArray? {
            if (frequencies == null || frequencies.isEmpty()) return null
            val binWidth = sampleRate.toFloat() / fftSize.coerceAtLeast(2)
            val start = floor(minFrequency / binWidth).toInt().coerceIn(0, frequencies.size - 1)
            val end = ceil(maxFrequency / binWidth).toInt().coerceIn(start + 1, frequencies.size)
            return frequencies.copyOfRange(start, end)
        }

        fun buildSpectrumPoints(
            frequencies: IntArray?,
            count: Int,
            width: Float,
            amplitude: Float,
            timeMs: Double = 0.0,
            maxHeight: Float = amplitude
        ): List<SpectrumPoint> {
            return List(count) { i ->
                val x = -width / 2f + i * width / max(1, count - 1)
                val wave = if (frequencies != null && frequencies.isNotEmpty()) {
                    val idx = (i * (frequencies.size - 1)) / max(1, count - 1)
                    frequencies[idx] / 255f
                } else {
                    ((sin(timeMs * 0.004 + i * 0.31) + 1.0) / 2.0).toFloat()
                }
                SpectrumPoint(x, -min(maxHeight, wave * amplitude))
            }
        }

        fun applySpectrumResponse(
            target: Float,
            previous: Float,
            riseSmoothing: Float,
            fallSmoothing: Float,
            sensitivity: Float = 1f
        ): Float {
            val smoothing = if (target >= previous) riseSmoothing else fallSmoothing
            val smoothingFactor = 0.02f + smoothing.coerceIn(0f, 1f) * 0.98f
            val sensitivityFactor = 0.1f + sensitivity.coerceIn(0f, 1f) * 0.9f
            val alpha = min(1f, smoothingFactor * sensitivityFactor)
            return previous + (target - previous) * alpha
        }

        fun smoothSpectrumData(
            current: IntArray,
            previous: IntArray?,
            riseSmoothing: Float,
            fallSmoothing: Float,
            sensitivity: Float
        ): IntArray {
            if (previous == null || previous.size != current.size) return current.copyOf()
            return IntArray(current.size) { index ->
                applySpectrumResponse(
                    target = current[index].toFloat(),
                    previous = previous[index].toFloat(),
                    riseSmoothing = riseSmoothing,
                    fallSmoothing = fallSmoothing,
                    sensitivity = sensitivity
                ).roundToInt().coerceIn(0, 255)
            }
        }

        private fun buildImageColorFilter(
            brightness: Float,
            contrast: Float,
            saturation: Float
        ): ColorMatrixColorFilter? {
            if (brightness == 1f && contrast == 1f && saturation == 1f) return null
            val result = ColorMatrix()

            if (saturation != 1f) {
                val sat = ColorMatrix().apply { setSaturation(saturation.coerceAtLeast(0f)) }
                result.postConcat(sat)
            }
            if (brightness != 1f) {
                val b = brightness.coerceAtLeast(0f)
                val bright = ColorMatrix(
                    floatArrayOf(
                        b, 0f, 0f, 0f, 0f,
                        0f, b, 0f, 0f, 0f,
                        0f, 0f, b, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(bright)
            }
            if (contrast != 1f) {
                val c = contrast.coerceAtLeast(0f)
                val t = 128f * (1f - c)
                val cont = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(cont)
            }
            return ColorMatrixColorFilter(result)
        }
    }
}
