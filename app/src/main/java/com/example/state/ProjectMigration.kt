package com.example.state

import com.example.model.AspectRatio
import com.example.model.AudioLayer
import com.example.model.BackgroundLayer
import com.example.model.BackgroundTexture
import com.example.model.Fps
import com.example.model.GradientStop
import com.example.model.KaleidoscopeVisualizerLayer
import com.example.model.LegacyGradient
import com.example.model.OscillatorSource
import com.example.model.OscillatorVisualizerLayer
import com.example.model.ProjectState
import com.example.model.QualityPreset
import com.example.model.SpectrumLayer
import com.example.model.SpectrumPreset
import com.example.model.SpectrumVisualizerLayer
import com.example.model.TextLayer
import com.example.model.TexturePattern
import com.example.model.VisualizerLayer
import com.example.model.VisualizerType
import com.example.model.defaultGradientStops
import com.example.model.defaultProject
import com.example.model.defaultVisualizer
import com.example.model.newId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

object ProjectMigration {
    val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun isValidRawProject(rawText: String): Boolean {
        val root = runCatching { jsonCodec.parseToJsonElement(rawText) as? JsonObject }.getOrNull() ?: return false
        if (root.int("version") != 1) return false
        val audio = root.obj("audio")
        val background = root.obj("background")
        if (!hasIdentity(audio, "audio") || !hasIdentity(background, "background")) return false
        val visualizers = root["visualizers"] as? JsonArray
        if (visualizers != null) {
            return visualizers.isNotEmpty() && visualizers.all { isSupportedVisualizer(it as? JsonObject) }
        }
        val spectrum = root.obj("spectrum")
        return hasIdentity(spectrum, "spectrum")
    }

    fun migrate(rawText: String): ProjectState {
        val root = runCatching { jsonCodec.parseToJsonElement(rawText).jsonObject }.getOrNull()
            ?: return defaultProject()
        return migrate(root)
    }

    fun migrate(raw: JsonObject): ProjectState {
        val defaults = defaultProject()

        val aspectRatio = when (raw.str("aspectRatio")) {
            "4:3" -> AspectRatio.RATIO_4_3
            "1:1" -> AspectRatio.RATIO_1_1
            else -> AspectRatio.RATIO_16_9
        }
        val fps = when (raw.int("fps")) {
            24 -> Fps.FPS_24
            60 -> Fps.FPS_60
            else -> Fps.FPS_30
        }
        val quality = when (raw.str("quality")) {
            "ultrabaja" -> QualityPreset.ULTRABAJA
            "baja" -> QualityPreset.BAJA
            "alta" -> QualityPreset.ALTA
            "maxima" -> QualityPreset.MAXIMA
            else -> QualityPreset.MEDIA
        }

        val audioObj = raw.obj("audio")
        val audio = AudioLayer(
            type = "audio",
            name = audioObj.str("name") ?: defaults.audio.name,
            fileName = audioObj.str("fileName"),
            localPath = audioObj.str("localPath"),
            duration = audioObj.dbl("duration") ?: 0.0,
            start = audioObj.dbl("start") ?: 0.0,
            end = audioObj.dbl("end") ?: 0.0,
            volume = audioObj.flt("volume") ?: 1f,
            fadeIn = audioObj.dbl("fadeIn") ?: 0.0,
            fadeOut = audioObj.dbl("fadeOut") ?: 0.0
        )

        val bgObj = raw.obj("background")
        val texObj = bgObj.obj("texture")
        val texture = BackgroundTexture(
            enabled = texObj.bool("enabled") ?: false,
            pattern = when (texObj.str("pattern")) {
                "dots" -> TexturePattern.DOTS
                "lines" -> TexturePattern.LINES
                else -> TexturePattern.GRID
            },
            size = texObj.flt("size") ?: 12f,
            spacing = texObj.flt("spacing") ?: 24f,
            opacity = texObj.flt("opacity") ?: 0.25f,
            color = texObj.str("color") ?: "#ffffff",
            angle = texObj.flt("angle") ?: 0f
        )
        val background = BackgroundLayer(
            type = "background",
            name = bgObj.str("name") ?: defaults.background.name,
            fileName = bgObj.str("fileName"),
            localPath = bgObj.str("localPath"),
            x = bgObj.flt("x") ?: 50f,
            y = bgObj.flt("y") ?: 50f,
            scale = bgObj.flt("scale") ?: 1f,
            rotation = bgObj.flt("rotation") ?: 0f,
            flipX = bgObj.bool("flipX") ?: false,
            flipY = bgObj.bool("flipY") ?: false,
            opacity = bgObj.flt("opacity") ?: 1f,
            brightness = bgObj.flt("brightness") ?: 1f,
            contrast = bgObj.flt("contrast") ?: 1f,
            saturation = bgObj.flt("saturation") ?: 1f,
            texture = texture
        )

        val rawVisualizers = raw["visualizers"] as? JsonArray
        val legacySpectrumObj = raw.obj("spectrum")
        val visualizers = if (rawVisualizers != null && rawVisualizers.isNotEmpty()) {
            rawVisualizers.mapNotNull { it as? JsonObject }.map { normalizeVisualizer(it) }
        } else if (legacySpectrumObj != null) {
            listOf(normalizeVisualizer(legacySpectrumObj, forceType = VisualizerType.SPECTRUM))
        } else {
            listOf(defaultVisualizer(VisualizerType.SPECTRUM))
        }.ifEmpty { listOf(defaultVisualizer(VisualizerType.SPECTRUM)) }

        val spectrumMirror = synchronizeSpectrumMirror(
            visualizers = visualizers,
            baseSpectrum = SpectrumLayer(
                name = legacySpectrumObj.str("name") ?: "Espectro",
                preset = parseSpectrumPreset(legacySpectrumObj.str("preset")),
                x = legacySpectrumObj.flt("x") ?: 50f,
                y = legacySpectrumObj.flt("y") ?: 72f,
                scale = legacySpectrumObj.flt("scale") ?: 1f,
                rotation = legacySpectrumObj.flt("rotation") ?: 0f,
                inclination = legacySpectrumObj.flt("inclination") ?: 0f,
                count = legacySpectrumObj.int("count") ?: 64,
                size = legacySpectrumObj.flt("size") ?: 18f,
                barWidth = legacySpectrumObj.flt("barWidth") ?: 0.86f,
                barSpacing = legacySpectrumObj.flt("barSpacing") ?: 0.14f,
                blockGap = legacySpectrumObj.flt("blockGap") ?: 2f,
                blockRounding = legacySpectrumObj.flt("blockRounding") ?: 0f,
                blockHeight = legacySpectrumObj.flt("blockHeight") ?: 6f,
                mirror = legacySpectrumObj.bool("mirror") ?: false,
                minFrequency = legacySpectrumObj.flt("minFrequency") ?: 20f,
                maxFrequency = legacySpectrumObj.flt("maxFrequency") ?: 20000f,
                sensitivity = legacySpectrumObj.flt("sensitivity") ?: 0.7f,
                maxHeight = legacySpectrumObj.flt("maxHeight") ?: 180f,
                riseSmoothing = legacySpectrumObj.flt("riseSmoothing") ?: 0.65f,
                fallSmoothing = legacySpectrumObj.flt("fallSmoothing") ?: 0.35f,
                responseSpeed = legacySpectrumObj.flt("responseSpeed") ?: 0.7f,
                opacity = legacySpectrumObj.flt("opacity") ?: 1f,
                color = legacySpectrumObj.str("color") ?: "#7dd3fc",
                gradient = legacySpectrumObj.obj("gradient")?.let { g ->
                    LegacyGradient(
                        start = g.str("start") ?: "#7dd3fc",
                        end = g.str("end") ?: "#c084fc",
                        angle = g.flt("angle") ?: 90f
                    )
                } ?: LegacyGradient(),
                useGradient = legacySpectrumObj.bool("useGradient") ?: true,
                shadow = legacySpectrumObj.flt("shadow") ?: 12f,
                blur = legacySpectrumObj.flt("blur") ?: 0f
            )
        )

        val texts = (raw["texts"] as? JsonArray)?.mapNotNull { it as? JsonObject }?.map { t ->
            TextLayer(
                type = "text",
                id = t.str("id")?.takeIf { it.isNotBlank() } ?: newId(),
                name = t.str("name") ?: "Texto",
                text = t.str("text") ?: "Tu texto aquí",
                fontFamily = t.str("fontFamily") ?: "Space Grotesk",
                fontSize = t.flt("fontSize") ?: 64f,
                color = t.str("color") ?: "#ffffff",
                x = t.flt("x") ?: 50f,
                y = t.flt("y") ?: 18f,
                scale = t.flt("scale") ?: 1f,
                rotation = t.flt("rotation") ?: 0f,
                opacity = t.flt("opacity") ?: 1f,
                letterSpacing = t.flt("letterSpacing") ?: 0f,
                shadow = t.flt("shadow") ?: 8f,
                blur = t.flt("blur") ?: 0f,
                reactive = t.bool("reactive") ?: false
            )
        } ?: emptyList()

        return ProjectState(
            version = 1,
            name = raw.str("name") ?: defaults.name,
            aspectRatio = aspectRatio,
            fps = fps,
            quality = quality,
            audio = audio,
            background = background,
            spectrum = spectrumMirror,
            visualizers = visualizers,
            texts = texts
        )
    }

    private fun normalizeVisualizer(obj: JsonObject, forceType: VisualizerType? = null): VisualizerLayer {
        val type = forceType ?: when (obj.str("type")) {
            "oscillator" -> VisualizerType.OSCILLATOR
            "kaleidoscope" -> VisualizerType.KALEIDOSCOPE
            else -> VisualizerType.SPECTRUM
        }
        val legacyGrad = obj.obj("gradient")
        val legacyAngle = legacyGrad?.flt("angle")
        val gradient = parseGradientStops(obj["gradient"])
        val gradientAngle = obj.flt("gradientAngle") ?: legacyAngle ?: 90f
        val id = obj.str("id")?.takeIf { it.isNotBlank() } ?: newId()
        val x = obj.flt("x") ?: 50f
        val scale = obj.flt("scale") ?: 1f
        val rotation = obj.flt("rotation") ?: 0f
        val inclination = obj.flt("inclination") ?: 0f
        val sensitivity = obj.flt("sensitivity") ?: 0.7f
        val maxHeight = obj.flt("maxHeight") ?: 180f
        val responseSpeed = obj.flt("responseSpeed") ?: 0.7f
        val opacity = obj.flt("opacity") ?: 1f
        val color = obj.str("color") ?: "#7dd3fc"
        val useGradient = obj.bool("useGradient") ?: true
        val shadow = obj.flt("shadow") ?: 12f
        val blur = obj.flt("blur") ?: 0f

        return when (type) {
            VisualizerType.OSCILLATOR -> OscillatorVisualizerLayer(
                id = id,
                name = obj.str("name") ?: "Oscilador",
                x = x,
                y = obj.flt("y") ?: 50f,
                scale = scale,
                rotation = rotation,
                inclination = inclination,
                sensitivity = sensitivity,
                maxHeight = maxHeight,
                responseSpeed = responseSpeed,
                opacity = opacity,
                color = color,
                gradient = gradient,
                gradientAngle = gradientAngle,
                useGradient = useGradient,
                shadow = shadow,
                blur = blur,
                source = if (obj.str("source") == "fft") OscillatorSource.FFT else OscillatorSource.WAVEFORM,
                amplitude = obj.flt("amplitude") ?: 1f,
                lineWidth = obj.flt("lineWidth") ?: 2f,
                samples = obj.int("samples") ?: 256
            )
            VisualizerType.KALEIDOSCOPE -> KaleidoscopeVisualizerLayer(
                id = id,
                name = obj.str("name") ?: "Kaleidoscopio",
                x = x,
                y = obj.flt("y") ?: 50f,
                scale = scale,
                rotation = rotation,
                inclination = inclination,
                sensitivity = sensitivity,
                maxHeight = maxHeight,
                responseSpeed = responseSpeed,
                opacity = opacity,
                color = color,
                gradient = gradient,
                gradientAngle = gradientAngle,
                useGradient = useGradient,
                shadow = shadow,
                blur = blur,
                segments = obj.int("segments") ?: 8,
                radius = obj.flt("radius") ?: 0.75f,
                reflectionDepth = obj.int("reflectionDepth") ?: 3,
                audioResponse = obj.flt("audioResponse") ?: 0.7f
            )
            VisualizerType.SPECTRUM -> SpectrumVisualizerLayer(
                id = id,
                name = obj.str("name") ?: "Espectro",
                x = x,
                y = obj.flt("y") ?: 72f,
                scale = scale,
                rotation = rotation,
                inclination = inclination,
                sensitivity = sensitivity,
                maxHeight = maxHeight,
                responseSpeed = responseSpeed,
                opacity = opacity,
                color = color,
                gradient = gradient,
                gradientAngle = gradientAngle,
                useGradient = useGradient,
                shadow = shadow,
                blur = blur,
                preset = parseSpectrumPreset(obj.str("preset")),
                count = obj.int("count") ?: 64,
                size = obj.flt("size") ?: 18f,
                barWidth = obj.flt("barWidth") ?: 0.86f,
                barSpacing = obj.flt("barSpacing") ?: 0.14f,
                blockGap = obj.flt("blockGap") ?: 2f,
                blockRounding = obj.flt("blockRounding") ?: 0f,
                blockHeight = obj.flt("blockHeight") ?: 6f,
                mirror = obj.bool("mirror") ?: false,
                minFrequency = obj.flt("minFrequency") ?: 20f,
                maxFrequency = obj.flt("maxFrequency") ?: 20000f,
                riseSmoothing = obj.flt("riseSmoothing") ?: 0.65f,
                fallSmoothing = obj.flt("fallSmoothing") ?: 0.35f
            )
        }
    }

    private fun parseGradientStops(el: JsonElement?): List<GradientStop> {
        if (el is JsonArray) {
            val stops = el.mapNotNull { item ->
                (item as? JsonObject)?.str("color")?.let { GradientStop(it) }
            }
            if (stops.size >= 2) return stops
        }
        if (el is JsonObject) {
            val start = el.str("start")
            val end = el.str("end")
            if (start != null && end != null) {
                return listOf(GradientStop(start), GradientStop(end))
            }
        }
        return defaultGradientStops()
    }

    private fun parseSpectrumPreset(value: String?): SpectrumPreset = when (value) {
        "blocks" -> SpectrumPreset.BLOCKS
        "points" -> SpectrumPreset.POINTS
        "dots" -> SpectrumPreset.DOTS
        "lines" -> SpectrumPreset.LINES
        "area" -> SpectrumPreset.AREA
        "radial" -> SpectrumPreset.RADIAL
        else -> SpectrumPreset.BARS
    }

    private fun hasIdentity(obj: JsonObject?, expectedType: String): Boolean {
        if (obj == null) return false
        return obj.str("type") == expectedType && !obj.str("name").isNullOrBlank()
    }

    private fun isSupportedVisualizer(obj: JsonObject?): Boolean {
        if (obj == null) return false
        val t = obj.str("type")
        return (t == "spectrum" || t == "oscillator" || t == "kaleidoscope") &&
            !obj.str("id").isNullOrBlank() &&
            !obj.str("name").isNullOrBlank()
    }
}

private fun JsonObject?.obj(key: String): JsonObject? = this?.get(key) as? JsonObject
private fun JsonObject?.str(key: String): String? = (this?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
private fun JsonObject?.int(key: String): Int? = (this?.get(key) as? JsonPrimitive)?.intOrNull
private fun JsonObject?.flt(key: String): Float? = (this?.get(key) as? JsonPrimitive)?.floatOrNull
private fun JsonObject?.dbl(key: String): Double? = (this?.get(key) as? JsonPrimitive)?.doubleOrNull
private fun JsonObject?.bool(key: String): Boolean? = (this?.get(key) as? JsonPrimitive)?.booleanOrNull
