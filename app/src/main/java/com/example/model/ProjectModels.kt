package com.example.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import java.util.UUID

@Serializable
enum class AspectRatio(val label: String) {
    @SerialName("16:9") RATIO_16_9("16:9"),
    @SerialName("4:3") RATIO_4_3("4:3"),
    @SerialName("1:1") RATIO_1_1("1:1");

    fun heightForWidth(width: Int): Int = when (this) {
        RATIO_16_9 -> (width * 9f / 16f).toInt()
        RATIO_4_3 -> (width * 3f / 4f).toInt()
        RATIO_1_1 -> width
    }

    fun ratioValue(): Float = when (this) {
        RATIO_16_9 -> 16f / 9f
        RATIO_4_3 -> 4f / 3f
        RATIO_1_1 -> 1f
    }
}

@Serializable
enum class Fps(val value: Int) {
    @SerialName("24") FPS_24(24),
    @SerialName("30") FPS_30(30),
    @SerialName("60") FPS_60(60)
}

@Serializable
enum class QualityPreset(val key: String, val label: String) {
    @SerialName("ultrabaja") ULTRABAJA("ultrabaja", "Ultrabaja"),
    @SerialName("baja") BAJA("baja", "Baja"),
    @SerialName("media") MEDIA("media", "Media"),
    @SerialName("alta") ALTA("alta", "Alta"),
    @SerialName("maxima") MAXIMA("maxima", "Máxima");

    fun previewScale(): Float = when (this) {
        ULTRABAJA -> 0.30f
        BAJA -> 0.50f
        MEDIA -> 0.75f
        ALTA, MAXIMA -> 1.0f
    }

    fun exportShortSide(): Int = when (this) {
        ULTRABAJA -> 480
        BAJA -> 720
        MEDIA, ALTA, MAXIMA -> 1080
    }

    fun exportBitrate(): Int = when (this) {
        ULTRABAJA -> 1_500_000
        BAJA -> 3_500_000
        MEDIA -> 6_000_000
        ALTA -> 12_000_000
        MAXIMA -> 20_000_000
    }
}

@Serializable
enum class SpectrumPreset(val key: String, val label: String) {
    @SerialName("bars") BARS("bars", "Barras sólidas"),
    @SerialName("blocks") BLOCKS("blocks", "Bloques"),
    @SerialName("points") POINTS("points", "Puntos"),
    @SerialName("dots") DOTS("dots", "Puntos finos"),
    @SerialName("lines") LINES("lines", "Línea"),
    @SerialName("area") AREA("area", "Área"),
    @SerialName("radial") RADIAL("radial", "Radial")
}

@Serializable
enum class OscillatorSource(val key: String, val label: String) {
    @SerialName("waveform") WAVEFORM("waveform", "Forma de onda"),
    @SerialName("fft") FFT("fft", "FFT")
}

@Serializable
enum class TexturePattern(val key: String, val label: String) {
    @SerialName("grid") GRID("grid", "Cuadrícula"),
    @SerialName("dots") DOTS("dots", "Puntos"),
    @SerialName("lines") LINES("lines", "Líneas")
}

enum class VisualizerType(val label: String) {
    SPECTRUM("Espectro"),
    OSCILLATOR("Oscilador"),
    KALEIDOSCOPE("Kaleidoscopio")
}

@Serializable
data class GradientStop(
    val color: String
)

@Serializable
data class LegacyGradient(
    val start: String = "#7dd3fc",
    val end: String = "#c084fc",
    val angle: Float = 90f
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface VisualizerLayer {
    val id: String
    val name: String
    val x: Float
    val y: Float
    val scale: Float
    val rotation: Float
    val inclination: Float
    val sensitivity: Float
    val maxHeight: Float
    val responseSpeed: Float
    val opacity: Float
    val color: String
    val gradient: List<GradientStop>
    val gradientAngle: Float
    val useGradient: Boolean
    val shadow: Float
    val blur: Float
}

@Serializable
@SerialName("spectrum")
data class SpectrumVisualizerLayer(
    override val id: String = newId(),
    override val name: String = "Espectro",
    override val x: Float = 50f,
    override val y: Float = 72f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val inclination: Float = 0f,
    override val sensitivity: Float = 0.7f,
    override val maxHeight: Float = 180f,
    override val responseSpeed: Float = 0.7f,
    override val opacity: Float = 1f,
    override val color: String = "#7dd3fc",
    override val gradient: List<GradientStop> = defaultGradientStops(),
    override val gradientAngle: Float = 90f,
    override val useGradient: Boolean = true,
    override val shadow: Float = 12f,
    override val blur: Float = 0f,
    val preset: SpectrumPreset = SpectrumPreset.BARS,
    val count: Int = 64,
    val size: Float = 18f,
    val barWidth: Float = 0.86f,
    val barSpacing: Float = 0.14f,
    val blockGap: Float = 2f,
    val blockRounding: Float = 0f,
    val blockHeight: Float = 6f,
    val mirror: Boolean = false,
    val minFrequency: Float = 20f,
    val maxFrequency: Float = 20000f,
    val riseSmoothing: Float = 0.65f,
    val fallSmoothing: Float = 0.35f
) : VisualizerLayer

@Serializable
@SerialName("oscillator")
data class OscillatorVisualizerLayer(
    override val id: String = newId(),
    override val name: String = "Oscilador",
    override val x: Float = 50f,
    override val y: Float = 50f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val inclination: Float = 0f,
    override val sensitivity: Float = 0.7f,
    override val maxHeight: Float = 180f,
    override val responseSpeed: Float = 0.7f,
    override val opacity: Float = 1f,
    override val color: String = "#7dd3fc",
    override val gradient: List<GradientStop> = defaultGradientStops(),
    override val gradientAngle: Float = 90f,
    override val useGradient: Boolean = true,
    override val shadow: Float = 12f,
    override val blur: Float = 0f,
    val source: OscillatorSource = OscillatorSource.WAVEFORM,
    val amplitude: Float = 1f,
    val lineWidth: Float = 2f,
    val samples: Int = 256
) : VisualizerLayer

@Serializable
@SerialName("kaleidoscope")
data class KaleidoscopeVisualizerLayer(
    override val id: String = newId(),
    override val name: String = "Kaleidoscopio",
    override val x: Float = 50f,
    override val y: Float = 50f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val inclination: Float = 0f,
    override val sensitivity: Float = 0.7f,
    override val maxHeight: Float = 180f,
    override val responseSpeed: Float = 0.7f,
    override val opacity: Float = 1f,
    override val color: String = "#7dd3fc",
    override val gradient: List<GradientStop> = defaultGradientStops(),
    override val gradientAngle: Float = 90f,
    override val useGradient: Boolean = true,
    override val shadow: Float = 12f,
    override val blur: Float = 0f,
    val segments: Int = 8,
    val radius: Float = 0.75f,
    val reflectionDepth: Int = 3,
    val audioResponse: Float = 0.7f
) : VisualizerLayer

@Serializable
data class AudioLayer(
    val type: String = "audio",
    val name: String = "Audio",
    val fileName: String? = null,
    val localPath: String? = null,
    val duration: Double = 0.0,
    val start: Double = 0.0,
    val end: Double = 0.0,
    val volume: Float = 1f,
    val fadeIn: Double = 0.0,
    val fadeOut: Double = 0.0
)

@Serializable
data class BackgroundTexture(
    val enabled: Boolean = false,
    val pattern: TexturePattern = TexturePattern.GRID,
    val size: Float = 12f,
    val spacing: Float = 24f,
    val opacity: Float = 0.25f,
    val color: String = "#ffffff",
    val angle: Float = 0f
)

@Serializable
data class BackgroundLayer(
    val type: String = "background",
    val name: String = "Imagen de fondo",
    val fileName: String? = null,
    val localPath: String? = null,
    val x: Float = 50f,
    val y: Float = 50f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val opacity: Float = 1f,
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val texture: BackgroundTexture = BackgroundTexture()
)

@Serializable
data class SpectrumLayer(
    val type: String = "spectrum",
    val name: String = "Espectro",
    val preset: SpectrumPreset = SpectrumPreset.BARS,
    val x: Float = 50f,
    val y: Float = 72f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val inclination: Float = 0f,
    val count: Int = 64,
    val size: Float = 18f,
    val barWidth: Float = 0.86f,
    val barSpacing: Float = 0.14f,
    val blockGap: Float = 2f,
    val blockRounding: Float = 0f,
    val blockHeight: Float = 6f,
    val mirror: Boolean = false,
    val minFrequency: Float = 20f,
    val maxFrequency: Float = 20000f,
    val sensitivity: Float = 0.7f,
    val maxHeight: Float = 180f,
    val riseSmoothing: Float = 0.65f,
    val fallSmoothing: Float = 0.35f,
    val responseSpeed: Float = 0.7f,
    val opacity: Float = 1f,
    val color: String = "#7dd3fc",
    val gradient: LegacyGradient = LegacyGradient(),
    val useGradient: Boolean = true,
    val shadow: Float = 12f,
    val blur: Float = 0f
)

@Serializable
data class TextLayer(
    val type: String = "text",
    val id: String = newId(),
    val name: String = "Texto",
    val text: String = "Tu texto aquí",
    val fontFamily: String = "Space Grotesk",
    val fontSize: Float = 64f,
    val color: String = "#ffffff",
    val x: Float = 50f,
    val y: Float = 18f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val letterSpacing: Float = 0f,
    val shadow: Float = 8f,
    val blur: Float = 0f,
    val reactive: Boolean = false
)

@Serializable
data class ProjectState(
    val version: Int = 1,
    val name: String = "Proyecto sin título",
    val aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
    val fps: Fps = Fps.FPS_30,
    val quality: QualityPreset = QualityPreset.MEDIA,
    val audio: AudioLayer = AudioLayer(),
    val background: BackgroundLayer = BackgroundLayer(),
    val spectrum: SpectrumLayer = SpectrumLayer(),
    val visualizers: List<VisualizerLayer> = listOf(defaultVisualizer(VisualizerType.SPECTRUM)),
    val texts: List<TextLayer> = emptyList()
)

fun newId(): String = UUID.randomUUID().toString()

fun defaultGradientStops(): List<GradientStop> = listOf(
    GradientStop("#7dd3fc"),
    GradientStop("#c084fc")
)

fun defaultVisualizer(type: VisualizerType): VisualizerLayer = when (type) {
    VisualizerType.SPECTRUM -> SpectrumVisualizerLayer(id = newId())
    VisualizerType.OSCILLATOR -> OscillatorVisualizerLayer(id = newId())
    VisualizerType.KALEIDOSCOPE -> KaleidoscopeVisualizerLayer(id = newId())
}

fun defaultProject(): ProjectState = ProjectState(
    visualizers = listOf(defaultVisualizer(VisualizerType.SPECTRUM))
)

fun newTextLayer(): TextLayer = TextLayer(id = newId())

sealed interface LayerSelection {
    data object Audio : LayerSelection
    data object Background : LayerSelection
    data class Visualizer(val id: String) : LayerSelection
    data class Text(val id: String) : LayerSelection
}
