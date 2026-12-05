package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioLayer
import com.example.model.BackgroundLayer
import com.example.model.Fps
import com.example.model.KaleidoscopeVisualizerLayer
import com.example.model.LayerSelection
import com.example.model.OscillatorSource
import com.example.model.OscillatorVisualizerLayer
import com.example.model.ProjectState
import com.example.model.QualityPreset
import com.example.model.SpectrumPreset
import com.example.model.SpectrumVisualizerLayer
import com.example.model.TextLayer
import com.example.model.TexturePattern
import com.example.model.VisualizerLayer
import com.example.render.GradientHelper
import com.example.ui.theme.StudioBorderBright
import com.example.ui.theme.StudioControl
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary

@Composable
fun PropertiesPanel(
    project: ProjectState,
    selectedLayer: LayerSelection,
    onImportAudio: () -> Unit,
    onImportBackground: () -> Unit,
    onClearBackground: () -> Unit,
    onPreviewInitialAudio: () -> Unit,
    onPreviewFinalAudio: () -> Unit,
    onUpdateAudio: ((AudioLayer) -> AudioLayer) -> Unit,
    onUpdateBackground: ((BackgroundLayer) -> BackgroundLayer) -> Unit,
    onUpdateVisualizer: (String, (VisualizerLayer) -> VisualizerLayer) -> Unit,
    onUpdateText: (String, (TextLayer) -> TextLayer) -> Unit,
    onUpdateFps: (Fps) -> Unit,
    onUpdateQuality: (QualityPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedName = when (selectedLayer) {
        LayerSelection.Audio -> "Audio"
        LayerSelection.Background -> "Imagen de fondo"
        is LayerSelection.Visualizer -> project.visualizers.find { it.id == selectedLayer.id }?.name ?: "Visualizador"
        is LayerSelection.Text -> project.texts.find { it.id == selectedLayer.id }?.name ?: "Texto"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioPanel)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Propiedades", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            Text(
                text = selectedName,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        when (selectedLayer) {
            LayerSelection.Audio -> AudioPropertiesSection(
                audio = project.audio,
                onImportAudio = onImportAudio,
                onPreviewInitial = onPreviewInitialAudio,
                onPreviewFinal = onPreviewFinalAudio,
                onUpdate = { updated -> onUpdateAudio { updated } }
            )
            LayerSelection.Background -> BackgroundPropertiesSection(
                background = project.background,
                onImportBackground = onImportBackground,
                onClearBackground = onClearBackground,
                onUpdate = { updated -> onUpdateBackground { updated } }
            )
            is LayerSelection.Visualizer -> {
                val visualizer = project.visualizers.find { it.id == selectedLayer.id }
                if (visualizer != null) {
                    VisualizerPropertiesSection(
                        visualizer = visualizer,
                        onUpdate = { updated -> onUpdateVisualizer(visualizer.id) { updated } }
                    )
                }
            }
            is LayerSelection.Text -> {
                val textLayer = project.texts.find { it.id == selectedLayer.id }
                if (textLayer != null) {
                    TextPropertiesSection(
                        text = textLayer,
                        onUpdate = { updated -> onUpdateText(textLayer.id) { updated } }
                    )
                }
            }
        }

        SectionHeader("Exportación")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioDropdownField(
                label = "FPS",
                selected = project.fps,
                options = Fps.entries,
                optionLabel = { "${it.value} FPS" },
                onSelect = onUpdateFps,
                modifier = Modifier.weight(1f)
            )
            StudioDropdownField(
                label = "Calidad",
                selected = project.quality,
                options = QualityPreset.entries,
                optionLabel = { it.label },
                onSelect = onUpdateQuality,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AudioPropertiesSection(
    audio: AudioLayer,
    onImportAudio: () -> Unit,
    onPreviewInitial: () -> Unit,
    onPreviewFinal: () -> Unit,
    onUpdate: (AudioLayer) -> Unit
) {
    StudioTextField(
        label = "Nombre de capa",
        value = audio.name,
        onValueChange = { onUpdate(audio.copy(name = it)) }
    )

    Button(
        onClick = onImportAudio,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VioletDeep, contentColor = TextPrimary),
        border = BorderStroke(1.dp, VioletAccent),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("import_audio_property_button")
    ) {
        Icon(Icons.Default.AudioFile, contentDescription = null)
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text(audio.fileName ?: "Importar audio (.wav / .mp3)")
    }

    SectionHeader("Rango de audio")
    val maxDuration = maxOf(1f, audio.duration.toFloat())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField(
            label = "Inicio (s)",
            value = audio.start.toFloat(),
            min = 0f,
            max = maxDuration,
            step = 0.1f,
            onValueChange = { onUpdate(audio.copy(start = it.toDouble())) },
            modifier = Modifier.weight(1f),
            testTag = "audio_start_input"
        )
        StudioNumberField(
            label = "Fin (s)",
            value = audio.end.toFloat(),
            min = 0f,
            max = maxDuration,
            step = 0.1f,
            onValueChange = { onUpdate(audio.copy(end = it.toDouble())) },
            modifier = Modifier.weight(1f),
            testTag = "audio_end_input"
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onPreviewInitial,
            border = BorderStroke(1.dp, StudioBorderBright),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("preview_start_button")
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Text("Inicio", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = onPreviewFinal,
            border = BorderStroke(1.dp, StudioBorderBright),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("preview_end_button")
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Text("Fin", style = MaterialTheme.typography.labelMedium)
        }
    }

    SectionHeader("Fundidos y volumen")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField(
            label = "Fundido entrada (s)",
            value = audio.fadeIn.toFloat(),
            min = 0f,
            max = 30f,
            step = 0.5f,
            onValueChange = { onUpdate(audio.copy(fadeIn = it.toDouble())) },
            modifier = Modifier.weight(1f)
        )
        StudioNumberField(
            label = "Fundido salida (s)",
            value = audio.fadeOut.toFloat(),
            min = 0f,
            max = 30f,
            step = 0.5f,
            onValueChange = { onUpdate(audio.copy(fadeOut = it.toDouble())) },
            modifier = Modifier.weight(1f)
        )
    }

    StudioSliderField(
        label = "Volumen (independiente del espectro)",
        value = audio.volume,
        min = 0f,
        max = 1f,
        onValueChange = { onUpdate(audio.copy(volume = it)) }
    )
}

@Composable
private fun BackgroundPropertiesSection(
    background: BackgroundLayer,
    onImportBackground: () -> Unit,
    onClearBackground: () -> Unit,
    onUpdate: (BackgroundLayer) -> Unit
) {
    StudioTextField(
        label = "Nombre de capa",
        value = background.name,
        onValueChange = { onUpdate(background.copy(name = it)) }
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onImportBackground,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VioletDeep, contentColor = TextPrimary),
            border = BorderStroke(1.dp, VioletAccent),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_image_property_button")
        ) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
            Text(background.fileName ?: "Importar imagen", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!background.localPath.isNullOrBlank()) {
            OutlinedButton(
                onClick = onClearBackground,
                border = BorderStroke(1.dp, StudioBorderBright),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Quitar imagen", tint = TextSecondary)
            }
        }
    }

    SectionHeader("Transformación")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("X (%)", background.x, -100f, 200f, 1f, { onUpdate(background.copy(x = it)) }, Modifier.weight(1f))
        StudioNumberField("Y (%)", background.y, -100f, 200f, 1f, { onUpdate(background.copy(y = it)) }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("Escala (×)", background.scale, 0.1f, 10f, 0.05f, { onUpdate(background.copy(scale = it)) }, Modifier.weight(1f))
        StudioNumberField("Ángulo (°)", background.rotation, -360f, 360f, 1f, { onUpdate(background.copy(rotation = it)) }, Modifier.weight(1f))
    }
    StudioSwitchRow("Voltear horizontal", background.flipX, { onUpdate(background.copy(flipX = it)) })
    StudioSwitchRow("Voltear vertical", background.flipY, { onUpdate(background.copy(flipY = it)) })

    SectionHeader("Ajustes de imagen")
    StudioSliderField("Opacidad", background.opacity, 0f, 1f, { onUpdate(background.copy(opacity = it)) })
    StudioSliderField("Brillo", background.brightness, 0f, 2f, { onUpdate(background.copy(brightness = it)) })
    StudioSliderField("Contraste", background.contrast, 0f, 2f, { onUpdate(background.copy(contrast = it)) })
    StudioSliderField("Saturación", background.saturation, 0f, 2f, { onUpdate(background.copy(saturation = it)) })

    SectionHeader("Trama de fondo")
    StudioSwitchRow(
        label = "Activar trama",
        checked = background.texture.enabled,
        onCheckedChange = { onUpdate(background.copy(texture = background.texture.copy(enabled = it))) }
    )
    if (background.texture.enabled) {
        StudioDropdownField(
            label = "Patrón",
            selected = background.texture.pattern,
            options = TexturePattern.entries,
            optionLabel = { it.label },
            onSelect = { onUpdate(background.copy(texture = background.texture.copy(pattern = it))) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioNumberField("Tamaño", background.texture.size, 1f, 100f, 1f, { onUpdate(background.copy(texture = background.texture.copy(size = it))) }, Modifier.weight(1f))
            StudioNumberField("Espaciado", background.texture.spacing, 4f, 200f, 1f, { onUpdate(background.copy(texture = background.texture.copy(spacing = it))) }, Modifier.weight(1f))
        }
        StudioSliderField("Opacidad trama", background.texture.opacity, 0f, 1f, { onUpdate(background.copy(texture = background.texture.copy(opacity = it))) })
        StudioNumberField("Ángulo trama (°)", background.texture.angle, -360f, 360f, 1f, { onUpdate(background.copy(texture = background.texture.copy(angle = it))) })
        StudioColorRow("Color de trama", background.texture.color, { onUpdate(background.copy(texture = background.texture.copy(color = it))) })
    }
}

@Composable
private fun VisualizerPropertiesSection(
    visualizer: VisualizerLayer,
    onUpdate: (VisualizerLayer) -> Unit
) {
    fun updateBase(
        name: String = visualizer.name,
        x: Float = visualizer.x,
        y: Float = visualizer.y,
        scale: Float = visualizer.scale,
        rotation: Float = visualizer.rotation,
        inclination: Float = visualizer.inclination,
        sensitivity: Float = visualizer.sensitivity,
        maxHeight: Float = visualizer.maxHeight,
        opacity: Float = visualizer.opacity,
        color: String = visualizer.color,
        gradient: List<com.example.model.GradientStop> = visualizer.gradient,
        gradientAngle: Float = visualizer.gradientAngle,
        useGradient: Boolean = visualizer.useGradient,
        shadow: Float = visualizer.shadow,
        blur: Float = visualizer.blur
    ): VisualizerLayer = when (visualizer) {
        is SpectrumVisualizerLayer -> visualizer.copy(
            name = name, x = x, y = y, scale = scale, rotation = rotation,
            inclination = inclination, sensitivity = sensitivity, maxHeight = maxHeight,
            opacity = opacity, color = color, gradient = gradient, gradientAngle = gradientAngle,
            useGradient = useGradient, shadow = shadow, blur = blur
        )
        is OscillatorVisualizerLayer -> visualizer.copy(
            name = name, x = x, y = y, scale = scale, rotation = rotation,
            inclination = inclination, sensitivity = sensitivity, maxHeight = maxHeight,
            opacity = opacity, color = color, gradient = gradient, gradientAngle = gradientAngle,
            useGradient = useGradient, shadow = shadow, blur = blur
        )
        is KaleidoscopeVisualizerLayer -> visualizer.copy(
            name = name, x = x, y = y, scale = scale, rotation = rotation,
            inclination = inclination, sensitivity = sensitivity, maxHeight = maxHeight,
            opacity = opacity, color = color, gradient = gradient, gradientAngle = gradientAngle,
            useGradient = useGradient, shadow = shadow, blur = blur
        )
    }

    StudioTextField("Nombre de capa", visualizer.name, { onUpdate(updateBase(name = it)) })

    SectionHeader("Transformación")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("X (%)", visualizer.x, -100f, 200f, 1f, { onUpdate(updateBase(x = it)) }, Modifier.weight(1f))
        StudioNumberField("Y (%)", visualizer.y, -100f, 200f, 1f, { onUpdate(updateBase(y = it)) }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("Tamaño (×)", visualizer.scale, 0.1f, 4f, 0.05f, { onUpdate(updateBase(scale = it)) }, Modifier.weight(1f))
        StudioNumberField("Ángulo (°)", visualizer.rotation, -360f, 360f, 1f, { onUpdate(updateBase(rotation = it)) }, Modifier.weight(1f))
    }
    StudioNumberField("Inclinación horizontal (°)", visualizer.inclination, -80f, 80f, 1f, { onUpdate(updateBase(inclination = it)) })

    when (visualizer) {
        is SpectrumVisualizerLayer -> {
            SectionHeader("Espectro")
            StudioDropdownField(
                label = "Preset",
                selected = visualizer.preset,
                options = SpectrumPreset.entries,
                optionLabel = { it.label },
                onSelect = { onUpdate(visualizer.copy(preset = it)) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioNumberField("Cantidad", visualizer.count.toFloat(), 4f, 256f, 1f, { onUpdate(visualizer.copy(count = it.toInt())) }, Modifier.weight(1f))
                StudioNumberField("Altura máxima", visualizer.maxHeight, 10f, 400f, 1f, { onUpdate(visualizer.copy(maxHeight = it)) }, Modifier.weight(1f))
            }
            if (visualizer.preset == SpectrumPreset.POINTS || visualizer.preset == SpectrumPreset.DOTS || visualizer.preset == SpectrumPreset.LINES) {
                StudioSliderField("Tamaño elemento", visualizer.size, 2f, 48f, { onUpdate(visualizer.copy(size = it)) }, valueLabel = "${visualizer.size.toInt()} px")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioNumberField("Frec. mínima (Hz)", visualizer.minFrequency, 0f, visualizer.maxFrequency, 10f, { onUpdate(visualizer.copy(minFrequency = it)) }, Modifier.weight(1f))
                StudioNumberField("Frec. máxima (Hz)", visualizer.maxFrequency, visualizer.minFrequency, 24000f, 50f, { onUpdate(visualizer.copy(maxFrequency = it)) }, Modifier.weight(1f))
            }
            StudioSliderField("Ancho de barra", visualizer.barWidth, 0.05f, 1f, { onUpdate(visualizer.copy(barWidth = it)) })
            StudioSliderField("Espaciado de barra", visualizer.barSpacing, 0f, 0.95f, { onUpdate(visualizer.copy(barSpacing = it)) })
            StudioSliderField("Suavizado de subida", visualizer.riseSmoothing, 0f, 1f, { onUpdate(visualizer.copy(riseSmoothing = it)) })
            StudioSliderField("Suavizado de bajada", visualizer.fallSmoothing, 0f, 1f, { onUpdate(visualizer.copy(fallSmoothing = it)) })
            StudioSliderField("Sensibilidad", visualizer.sensitivity, 0f, 1f, { onUpdate(visualizer.copy(sensitivity = it)) })
            StudioSwitchRow("Espejo", visualizer.mirror, { onUpdate(visualizer.copy(mirror = it)) })

            if (visualizer.preset == SpectrumPreset.BLOCKS) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioNumberField("Separación", visualizer.blockGap, 0f, 20f, 1f, { onUpdate(visualizer.copy(blockGap = it)) }, Modifier.weight(1f))
                    StudioNumberField("Altura bloque", visualizer.blockHeight, 1f, 40f, 1f, { onUpdate(visualizer.copy(blockHeight = it)) }, Modifier.weight(1f))
                    StudioNumberField("Redondeo", visualizer.blockRounding, 0f, 20f, 1f, { onUpdate(visualizer.copy(blockRounding = it)) }, Modifier.weight(1f))
                }
            }
        }
        is OscillatorVisualizerLayer -> {
            SectionHeader("Oscilador")
            StudioDropdownField(
                label = "Fuente",
                selected = visualizer.source,
                options = OscillatorSource.entries,
                optionLabel = { it.label },
                onSelect = { onUpdate(visualizer.copy(source = it)) }
            )
            StudioSliderField("Amplitud", visualizer.amplitude, 0f, 2f, { onUpdate(visualizer.copy(amplitude = it)) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioNumberField("Ancho línea", visualizer.lineWidth, 0.5f, 20f, 0.5f, { onUpdate(visualizer.copy(lineWidth = it)) }, Modifier.weight(1f))
                StudioNumberField("Muestras", visualizer.samples.toFloat(), 2f, 2048f, 16f, { onUpdate(visualizer.copy(samples = it.toInt())) }, Modifier.weight(1f))
            }
        }
        is KaleidoscopeVisualizerLayer -> {
            SectionHeader("Kaleidoscopio")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioNumberField("Segmentos", visualizer.segments.toFloat(), 2f, 128f, 1f, { onUpdate(visualizer.copy(segments = it.toInt())) }, Modifier.weight(1f))
                StudioNumberField("Profundidad", visualizer.reflectionDepth.toFloat(), 1f, 8f, 1f, { onUpdate(visualizer.copy(reflectionDepth = it.toInt())) }, Modifier.weight(1f))
            }
            StudioSliderField("Radio", visualizer.radius, 0f, 1f, { onUpdate(visualizer.copy(radius = it)) })
            StudioSliderField("Respuesta de audio", visualizer.audioResponse, 0f, 1f, { onUpdate(visualizer.copy(audioResponse = it)) })
        }
    }

    SectionHeader("Color y estilo")
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = !visualizer.useGradient,
                onClick = { onUpdate(updateBase(useGradient = false)) },
                colors = RadioButtonDefaults.colors(selectedColor = VioletAccent, unselectedColor = TextMuted)
            )
            Text("Sólido", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = visualizer.useGradient,
                onClick = { onUpdate(updateBase(useGradient = true)) },
                colors = RadioButtonDefaults.colors(selectedColor = VioletAccent, unselectedColor = TextMuted)
            )
            Text("Degradado", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }

    if (!visualizer.useGradient) {
        StudioColorRow("Color principal", visualizer.color, { onUpdate(updateBase(color = it)) })
    } else {
        GradientEditor(
            stops = GradientHelper.normalizeGradientStops(visualizer.gradient),
            onUpdateStops = { stops ->
                onUpdate(updateBase(gradient = stops, color = stops.first().color))
            }
        )
        StudioNumberField(
            label = "Ángulo del degradado (°)",
            value = visualizer.gradientAngle,
            min = -360f,
            max = 360f,
            step = 1f,
            onValueChange = { onUpdate(updateBase(gradientAngle = it)) }
        )
    }

    StudioSliderField("Opacidad", visualizer.opacity, 0f, 1f, { onUpdate(updateBase(opacity = it)) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("Sombra", visualizer.shadow, 0f, 80f, 1f, { onUpdate(updateBase(shadow = it)) }, Modifier.weight(1f))
        StudioNumberField("Desenfoque", visualizer.blur, 0f, 40f, 1f, { onUpdate(updateBase(blur = it)) }, Modifier.weight(1f))
    }
}

@Composable
private fun TextPropertiesSection(
    text: TextLayer,
    onUpdate: (TextLayer) -> Unit
) {
    val fontOptions = listOf(
        "Space Grotesk",
        "Plus Jakarta Sans",
        "JetBrains Mono",
        "Playfair Display",
        "sans-serif",
        "serif",
        "monospace"
    )

    StudioTextField("Nombre de capa", text.name, { onUpdate(text.copy(name = it)) })
    StudioTextField("Contenido", text.text, { onUpdate(text.copy(text = it)) }, testTag = "text_content_input")
    StudioDropdownField(
        label = "Fuente",
        selected = text.fontFamily,
        options = fontOptions,
        optionLabel = { it },
        onSelect = { onUpdate(text.copy(fontFamily = it)) }
    )

    SectionHeader("Transformación")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("X (%)", text.x, -100f, 200f, 1f, { onUpdate(text.copy(x = it)) }, Modifier.weight(1f))
        StudioNumberField("Y (%)", text.y, -100f, 200f, 1f, { onUpdate(text.copy(y = it)) }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("Escala (×)", text.scale, 0.1f, 10f, 0.05f, { onUpdate(text.copy(scale = it)) }, Modifier.weight(1f))
        StudioNumberField("Ángulo (°)", text.rotation, -360f, 360f, 1f, { onUpdate(text.copy(rotation = it)) }, Modifier.weight(1f))
    }

    SectionHeader("Estilo y color")
    StudioNumberField("Tamaño", text.fontSize, 8f, 240f, 1f, { onUpdate(text.copy(fontSize = it)) })
    StudioSliderField("Opacidad", text.opacity, 0f, 1f, { onUpdate(text.copy(opacity = it)) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioNumberField("Espaciado (px)", text.letterSpacing, -10f, 100f, 1f, { onUpdate(text.copy(letterSpacing = it)) }, Modifier.weight(1f))
        StudioNumberField("Sombra", text.shadow, 0f, 80f, 1f, { onUpdate(text.copy(shadow = it)) }, Modifier.weight(1f))
    }
    StudioNumberField("Desenfoque", text.blur, 0f, 40f, 1f, { onUpdate(text.copy(blur = it)) })
    StudioColorRow("Color", text.color, { onUpdate(text.copy(color = it)) })

    SectionHeader("Efectos")
    StudioSwitchRow("Reaccionar al ritmo del audio", text.reactive, { onUpdate(text.copy(reactive = it)) })
}
