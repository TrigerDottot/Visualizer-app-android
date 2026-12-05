package com.example.ui

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.AudioAnalysisFrame
import com.example.model.AspectRatio
import com.example.model.ProjectState
import com.example.model.QualityPreset
import com.example.render.CompositionRenderer
import com.example.ui.theme.CoralError
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderBright
import com.example.ui.theme.StudioControl
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun PreviewStage(
    project: ProjectState,
    previewQuality: QualityPreset,
    animTickMs: Double,
    isPlaying: Boolean,
    currentTimeSec: Double,
    rangeError: String?,
    renderer: CompositionRenderer,
    analysisFrameProvider: () -> AudioAnalysisFrame?,
    onAspectRatioChange: (AspectRatio) -> Unit,
    onPreviewQualityChange: (QualityPreset) -> Unit,
    onImportAudio: () -> Unit,
    onImportBackground: () -> Unit,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Double) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compactMode) 10.dp else 18.dp, vertical = if (compactMode) 6.dp else 12.dp)
    ) {
        // Stage toolbar
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                StudioDropdownField(
                    label = "",
                    selected = project.aspectRatio,
                    options = AspectRatio.entries,
                    optionLabel = { "Relación ${it.label}" },
                    onSelect = onAspectRatioChange
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                StudioDropdownField(
                    label = "",
                    selected = previewQuality,
                    options = listOf(QualityPreset.ULTRABAJA, QualityPreset.BAJA, QualityPreset.MEDIA, QualityPreset.ALTA),
                    optionLabel = { "Calidad ${it.label}" },
                    onSelect = onPreviewQualityChange
                )
            }
            if (!compactMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LiveEmerald)
                    )
                    Text("En tiempo real", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        // Canvas viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(StudioSurface)
                .border(1.dp, StudioBorder, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)),
            contentAlignment = Alignment.Center
        ) {
            CompositionCanvasView(
                project = project,
                previewQuality = previewQuality,
                animTickMs = animTickMs,
                isPlaying = isPlaying,
                currentTimeSec = currentTimeSec,
                renderer = renderer,
                analysisFrameProvider = analysisFrameProvider,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(project.aspectRatio.ratioValue(), matchHeightConstraintsFirst = true)
                    .padding(4.dp)
            )

            if (project.audio.localPath.isNullOrBlank()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioObsidian.copy(alpha = 0.78f))
                        .border(1.dp, StudioBorderBright, RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = VioletAccent,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "Importa tu audio o imagen de fondo",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onImportAudio,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletDeep, contentColor = TextPrimary),
                            border = BorderStroke(1.dp, VioletAccent),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("stage_import_audio_button")
                        ) {
                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar audio", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onImportBackground,
                            border = BorderStroke(1.dp, StudioBorderBright),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("stage_import_image_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Imagen", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Transport bar
        TransportBar(
            project = project,
            isPlaying = isPlaying,
            currentTimeSec = currentTimeSec,
            isFullscreen = false,
            onPlayPause = onPlayPause,
            onStop = onStop,
            onSeek = onSeek,
            onToggleFullscreen = onToggleFullscreen
        )

        if (!rangeError.isNullOrBlank()) {
            Text(
                text = rangeError,
                style = MaterialTheme.typography.bodySmall,
                color = CoralError,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }
}

@Composable
fun CompositionCanvasView(
    project: ProjectState,
    previewQuality: QualityPreset,
    animTickMs: Double,
    isPlaying: Boolean,
    currentTimeSec: Double,
    renderer: CompositionRenderer,
    analysisFrameProvider: () -> AudioAnalysisFrame?,
    modifier: Modifier = Modifier
) {
    var offscreenBitmap by remember { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            offscreenBitmap?.recycle()
            offscreenBitmap = null
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width.roundToInt().coerceAtLeast(1)
        val h = size.height.roundToInt().coerceAtLeast(1)
        val analysis = analysisFrameProvider()
        val timeMs = if (isPlaying) currentTimeSec * 1000.0 else animTickMs
        val scale = previewQuality.previewScale()

        if (scale >= 0.99f) {
            drawIntoCanvas { canvas ->
                renderer.renderComposition(
                    canvas = canvas.nativeCanvas,
                    project = project,
                    timeMs = timeMs,
                    width = w,
                    height = h,
                    frequencies = analysis?.frequencies,
                    sampleRate = analysis?.sampleRate ?: 44100,
                    fftSize = analysis?.fftSize ?: 512,
                    waveform = analysis?.waveform
                )
            }
        } else {
            val scaledW = max(160, (w * scale).roundToInt())
            val scaledH = max(90, (h * scale).roundToInt())
            val bmp = offscreenBitmap?.takeIf { !it.isRecycled && it.width == scaledW && it.height == scaledH }
                ?: Bitmap.createBitmap(scaledW, scaledH, Bitmap.Config.ARGB_8888).also {
                    offscreenBitmap?.recycle()
                    offscreenBitmap = it
                }
            val offCanvas = android.graphics.Canvas(bmp)
            renderer.renderComposition(
                canvas = offCanvas,
                project = project,
                timeMs = timeMs,
                width = scaledW,
                height = scaledH,
                frequencies = analysis?.frequencies,
                sampleRate = analysis?.sampleRate ?: 44100,
                fftSize = analysis?.fftSize ?: 512,
                waveform = analysis?.waveform
            )
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawBitmap(
                    bmp,
                    Rect(0, 0, scaledW, scaledH),
                    Rect(0, 0, w, h),
                    null
                )
            }
        }
    }
}

@Composable
fun TransportBar(
    project: ProjectState,
    isPlaying: Boolean,
    currentTimeSec: Double,
    isFullscreen: Boolean,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Double) -> Unit,
    onToggleFullscreen: () -> Unit
) {
    val start = project.audio.start.toFloat()
    val end = maxOf(start + 1f, (if (project.audio.end > project.audio.start) project.audio.end else project.audio.duration).toFloat())
    val pos = currentTimeSec.toFloat().coerceIn(start, end)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
            .background(StudioControl)
            .border(1.dp, StudioBorder, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onStop, modifier = Modifier.testTag("stop_button")) {
            Icon(Icons.Default.Stop, contentDescription = "Detener", tint = TextSecondary)
        }
        IconButton(
            onClick = onPlayPause,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(VioletPrimary)
                .testTag("play_pause_button")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                tint = TextPrimary
            )
        }
        Text(
            text = "${formatTimecode(currentTimeSec)} / ${formatTimecode(if (project.audio.end > 0.0) project.audio.end else project.audio.duration)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Slider(
            value = pos,
            onValueChange = { onSeek(it.toDouble()) },
            valueRange = start..end,
            colors = SliderDefaults.colors(
                thumbColor = VioletAccent,
                activeTrackColor = VioletPrimary,
                inactiveTrackColor = StudioSurface
            ),
            modifier = Modifier.weight(1f).testTag("seek_slider")
        )
        IconButton(onClick = onToggleFullscreen, modifier = Modifier.testTag("fullscreen_button")) {
            Icon(
                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                contentDescription = "Pantalla completa",
                tint = TextSecondary
            )
        }
    }
}

@Composable
fun FullscreenPreviewOverlay(
    project: ProjectState,
    previewQuality: QualityPreset,
    animTickMs: Double,
    isPlaying: Boolean,
    currentTimeSec: Double,
    renderer: CompositionRenderer,
    analysisFrameProvider: () -> AudioAnalysisFrame?,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Double) -> Unit,
    onExitFullscreen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
        ) {
            CompositionCanvasView(
                project = project,
                previewQuality = previewQuality,
                animTickMs = animTickMs,
                isPlaying = isPlaying,
                currentTimeSec = currentTimeSec,
                renderer = renderer,
                analysisFrameProvider = analysisFrameProvider,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(project.aspectRatio.ratioValue())
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        TransportBar(
            project = project,
            isPlaying = isPlaying,
            currentTimeSec = currentTimeSec,
            isFullscreen = true,
            onPlayPause = onPlayPause,
            onStop = onStop,
            onSeek = onSeek,
            onToggleFullscreen = onExitFullscreen
        )
    }
}

fun formatTimecode(seconds: Double): String {
    val safe = seconds.coerceAtLeast(0.0).toInt()
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}
