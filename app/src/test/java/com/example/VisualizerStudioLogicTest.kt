package com.example

import com.example.audio.AudioRange
import com.example.audio.AudioRangeUtils
import com.example.audio.FftAnalyzer
import com.example.export.VideoExporter
import com.example.model.AspectRatio
import com.example.model.Fps
import com.example.model.GradientStop
import com.example.model.KaleidoscopeVisualizerLayer
import com.example.model.OscillatorSource
import com.example.model.OscillatorVisualizerLayer
import com.example.model.QualityPreset
import com.example.model.SpectrumPreset
import com.example.model.SpectrumVisualizerLayer
import com.example.model.VisualizerType
import com.example.model.defaultProject
import com.example.model.defaultVisualizer
import com.example.render.CompositionRenderer
import com.example.render.GradientHelper
import com.example.state.ProjectMigration
import com.example.state.ProjectStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VisualizerStudioLogicTest {

    @Test
    fun `default project initializes expected layers and settings`() {
        val project = defaultProject()
        assertEquals(AspectRatio.RATIO_16_9, project.aspectRatio)
        assertEquals(Fps.FPS_30, project.fps)
        assertEquals(1, project.visualizers.size)
        assertTrue(project.visualizers.first() is SpectrumVisualizerLayer)
        val spec = project.visualizers.first() as SpectrumVisualizerLayer
        assertEquals(SpectrumPreset.BARS, spec.preset)
        assertEquals(20000f, spec.maxFrequency, 0.01f)
        assertTrue(project.texts.isEmpty())
    }

    @Test
    fun `project store undoes and redoes global edits`() {
        val store = ProjectStore()
        store.update(store.current.copy(aspectRatio = AspectRatio.RATIO_1_1))
        assertEquals(AspectRatio.RATIO_1_1, store.current.aspectRatio)
        store.undo()
        assertEquals(AspectRatio.RATIO_16_9, store.current.aspectRatio)
        store.redo()
        assertEquals(AspectRatio.RATIO_1_1, store.current.aspectRatio)
    }

    @Test
    fun `migrates legacy spectrum gradient angle and visualizer types`() {
        val raw = """
            {
              "version": 1,
              "name": "Legacy",
              "aspectRatio": "1:1",
              "fps": 24,
              "quality": "alta",
              "audio": { "type": "audio", "name": "Audio" },
              "background": { "type": "background", "name": "Fondo" },
              "spectrum": {
                "type": "spectrum",
                "name": "Custom",
                "preset": "lines",
                "count": 32,
                "gradient": { "start": "#111111", "end": "#222222", "angle": 37 }
              }
            }
        """.trimIndent()
        assertTrue(ProjectMigration.isValidRawProject(raw))
        val migrated = ProjectMigration.migrate(raw)
        assertEquals(AspectRatio.RATIO_1_1, migrated.aspectRatio)
        assertEquals(Fps.FPS_24, migrated.fps)
        assertEquals(QualityPreset.ALTA, migrated.quality)
        val first = migrated.visualizers.first() as SpectrumVisualizerLayer
        assertEquals(SpectrumPreset.LINES, first.preset)
        assertEquals(32, first.count)
        assertEquals(37f, first.gradientAngle, 0.01f)
        assertEquals("#111111", first.gradient.first().color)
    }

    @Test
    fun `migrates multi-layer visualizers with type-specific defaults`() {
        val raw = """
            {
              "version": 1,
              "audio": { "type": "audio", "name": "Audio" },
              "background": { "type": "background", "name": "Fondo" },
              "visualizers": [
                { "type": "spectrum", "id": "s1", "name": "Spec", "count": 20 },
                { "type": "oscillator", "id": "o1", "name": "Osc", "source": "fft" },
                { "type": "kaleidoscope", "id": "k1", "name": "Kal", "segments": 12 }
              ]
            }
        """.trimIndent()
        val migrated = ProjectMigration.migrate(raw)
        assertEquals(3, migrated.visualizers.size)
        assertEquals(20, (migrated.visualizers[0] as SpectrumVisualizerLayer).count)
        assertEquals(OscillatorSource.FFT, (migrated.visualizers[1] as OscillatorVisualizerLayer).source)
        assertEquals(12, (migrated.visualizers[2] as KaleidoscopeVisualizerLayer).segments)
    }

    @Test
    fun `audio range validation and preview windows behave accurately`() {
        assertNull(AudioRangeUtils.validateAudioRange(AudioRange(0.0, 120.0), 120.0))
        assertNotNull(AudioRangeUtils.validateAudioRange(AudioRange(8.0, 4.0), 120.0))
        assertEquals(AudioRange(110.0, 120.0), AudioRangeUtils.getFinalPreviewRange(AudioRange(30.0, 120.0)))
        assertEquals(AudioRange(0.0, 5.0), AudioRangeUtils.getFinalPreviewRange(AudioRange(0.0, 5.0)))
        assertEquals(AudioRange(10.0, 15.0), AudioRangeUtils.getInitialPreviewRange(AudioRange(10.0, 120.0)))
        assertEquals(AudioRange(10.0, 12.0), AudioRangeUtils.getInitialPreviewRange(AudioRange(10.0, 12.0)))
    }

    @Test
    fun `gradient helpers reorder stops and never drop below two`() {
        val stops = listOf(
            GradientStop("#111111"),
            GradientStop("#222222"),
            GradientStop("#333333")
        )
        val moved = GradientHelper.moveGradientStop(stops, 0, 1)
        assertEquals(listOf("#222222", "#111111", "#333333"), moved.map { it.color })
        val removedOnce = GradientHelper.removeGradientStop(stops, 1)
        assertEquals(2, removedOnce.size)
        val removedTwice = GradientHelper.removeGradientStop(removedOnce, 0)
        assertEquals(2, removedTwice.size)
    }

    @Test
    fun `spectrum geometry and smoothing preserve bounds`() {
        val points = CompositionRenderer.buildSpectrumPoints(
            frequencies = intArrayOf(0, 128, 255),
            count = 3,
            width = 1000f,
            amplitude = 100f,
            maxHeight = 40f
        )
        assertEquals(-500f, points[0].x, 0.01f)
        assertEquals(0f, points[1].x, 0.01f)
        assertEquals(500f, points[2].x, 0.01f)
        assertEquals(-40f, points[2].y, 0.01f)

        val slice = CompositionRenderer.getFrequencySlice(
            frequencies = intArrayOf(0, 64, 128, 192, 255),
            sampleRate = 4,
            fftSize = 8,
            minFrequency = 1f,
            maxFrequency = 2f
        )
        assertNotNull(slice)
        assertEquals(listOf(128, 192), slice!!.toList())
    }

    @Test
    fun `fft analyzer detects dominant sine frequency bin`() {
        val sampleRate = 44100.0
        val n = 512
        val targetFreq = 1000.0
        val wave = FloatArray(n) { i ->
            sin(2.0 * PI * targetFreq * i / sampleRate).toFloat()
        }
        val bins = FftAnalyzer.computeFrequencies(wave)
        assertEquals(256, bins.size)
        val peakBin = bins.indices.maxByOrNull { bins[it] } ?: 0
        val expectedBin = ((targetFreq * n) / sampleRate).toInt()
        assertTrue("Expected peak near $expectedBin, got $peakBin", kotlin.math.abs(peakBin - expectedBin) <= 2)
        assertTrue(bins[peakBin] > 180)
    }

    @Test
    fun `export dimensions align to 16px multiples`() {
        val (w16, h16) = VideoExporter.resolveExportDimensions(AspectRatio.RATIO_16_9, QualityPreset.ALTA)
        assertEquals(0, w16 % 16)
        assertEquals(0, h16 % 16)
        assertFalse(w16 == h16)

        val (w1, h1) = VideoExporter.resolveExportDimensions(AspectRatio.RATIO_1_1, QualityPreset.BAJA)
        assertEquals(w1, h1)
        assertEquals(0, w1 % 16)
    }

    @Test
    fun `default visualizers produce unique ids`() {
        val ids = setOf(
            defaultVisualizer(VisualizerType.SPECTRUM).id,
            defaultVisualizer(VisualizerType.OSCILLATOR).id,
            defaultVisualizer(VisualizerType.KALEIDOSCOPE).id
        )
        assertEquals(3, ids.size)
    }
}
