package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioAnalysisFrame
import com.example.audio.AudioEngine
import com.example.audio.AudioRange
import com.example.audio.AudioRangeUtils
import com.example.export.VideoExporter
import com.example.model.AudioLayer
import com.example.model.BackgroundLayer
import com.example.model.LayerSelection
import com.example.model.ProjectState
import com.example.model.QualityPreset
import com.example.model.TextLayer
import com.example.model.VisualizerLayer
import com.example.model.VisualizerType
import com.example.model.defaultProject
import com.example.model.defaultVisualizer
import com.example.model.newTextLayer
import com.example.render.CompositionRenderer
import com.example.state.ProjectPersistence
import com.example.state.ProjectStore
import com.example.state.synchronizeSpectrumMirror
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ProjectStore()
    val audioEngine = AudioEngine(application)
    val renderer = CompositionRenderer(application)

    val project: StateFlow<ProjectState> = store.project
    val pastHistory = store.past
    val futureHistory = store.future

    private val _selectedLayer = MutableStateFlow<LayerSelection>(
        LayerSelection.Visualizer(store.current.visualizers.first().id)
    )
    val selectedLayer: StateFlow<LayerSelection> = _selectedLayer.asStateFlow()

    private val _previewQuality = MutableStateFlow(QualityPreset.MEDIA)
    val previewQuality: StateFlow<QualityPreset> = _previewQuality.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTimeSec = MutableStateFlow(0.0)
    val currentTimeSec: StateFlow<Double> = _currentTimeSec.asStateFlow()

    private val _rangeError = MutableStateFlow<String?>(null)
    val rangeError: StateFlow<String?> = _rangeError.asStateFlow()

    private val _exportProgress = MutableStateFlow<Float?>(null)
    val exportProgress: StateFlow<Float?> = _exportProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _animTickMs = MutableStateFlow(0.0)
    val animTickMs: StateFlow<Double> = _animTickMs.asStateFlow()

    private var exportJob: Job? = null
    private var lastAudioLoadedPath: String? = null

    init {
        viewModelScope.launch {
            val startNanos = System.nanoTime()
            while (isActive) {
                val fps = store.current.fps.value.coerceIn(24, 60)
                val frameDelayMs = (1000L / fps).coerceAtLeast(16L)
                _animTickMs.value = (System.nanoTime() - startNanos) / 1_000_000.0
                delay(frameDelayMs)
            }
        }
    }

    fun selectLayer(selection: LayerSelection) {
        _selectedLayer.value = selection
    }

    fun setPreviewQuality(quality: QualityPreset) {
        _previewQuality.value = quality
    }

    fun setFullscreen(fullscreen: Boolean) {
        _isFullscreen.value = fullscreen
    }

    fun dismissStatus() {
        _statusMessage.value = null
    }

    fun updateProject(transform: (ProjectState) -> ProjectState) {
        val next = transform(store.current)
        store.update(next)
        audioEngine.updateVolume(next.audio.volume)
    }

    fun updateAudio(transform: (AudioLayer) -> AudioLayer) {
        updateProject { state -> state.copy(audio = transform(state.audio)) }
    }

    fun updateBackground(transform: (BackgroundLayer) -> BackgroundLayer) {
        updateProject { state -> state.copy(background = transform(state.background)) }
    }

    fun addVisualizer(type: VisualizerType) {
        val vis = defaultVisualizer(type)
        updateProject { state ->
            state.copy(visualizers = state.visualizers + vis)
        }
        _selectedLayer.value = LayerSelection.Visualizer(vis.id)
    }

    fun updateVisualizer(id: String, transform: (VisualizerLayer) -> VisualizerLayer) {
        updateProject { state ->
            val updatedList = state.visualizers.map { vis ->
                if (vis.id == id) transform(vis) else vis
            }
            val syncedSpectrum = synchronizeSpectrumMirror(updatedList, state.spectrum)
            state.copy(visualizers = updatedList, spectrum = syncedSpectrum)
        }
    }

    fun removeVisualizer(id: String) {
        val current = store.current
        if (current.visualizers.size <= 1) return
        val remaining = current.visualizers.filterNot { it.id == id }
        val syncedSpectrum = synchronizeSpectrumMirror(remaining, current.spectrum)
        store.update(current.copy(visualizers = remaining, spectrum = syncedSpectrum))
        if (_selectedLayer.value == LayerSelection.Visualizer(id)) {
            _selectedLayer.value = LayerSelection.Visualizer(remaining.first().id)
        }
    }

    fun addTextLayer() {
        val layer = newTextLayer()
        updateProject { state -> state.copy(texts = state.texts + layer) }
        _selectedLayer.value = LayerSelection.Text(layer.id)
    }

    fun updateTextLayer(id: String, transform: (TextLayer) -> TextLayer) {
        updateProject { state ->
            state.copy(texts = state.texts.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removeTextLayer(id: String) {
        val remaining = store.current.texts.filterNot { it.id == id }
        updateProject { state -> state.copy(texts = remaining) }
        if (_selectedLayer.value == LayerSelection.Text(id)) {
            _selectedLayer.value = LayerSelection.Visualizer(store.current.visualizers.first().id)
        }
    }

    fun renameLayer(selection: LayerSelection, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        when (selection) {
            LayerSelection.Audio -> updateAudio { it.copy(name = clean) }
            LayerSelection.Background -> updateBackground { it.copy(name = clean) }
            is LayerSelection.Visualizer -> updateVisualizer(selection.id) { vis ->
                when (vis) {
                    is com.example.model.SpectrumVisualizerLayer -> vis.copy(name = clean)
                    is com.example.model.OscillatorVisualizerLayer -> vis.copy(name = clean)
                    is com.example.model.KaleidoscopeVisualizerLayer -> vis.copy(name = clean)
                }
            }
            is LayerSelection.Text -> updateTextLayer(selection.id) { it.copy(name = clean) }
        }
    }

    fun newProject() {
        viewModelScope.launch {
            audioEngine.stopPlayback()
            _isPlaying.value = false
            _currentTimeSec.value = 0.0
            _rangeError.value = null
            renderer.resetSmoothing()
            val fresh = defaultProject()
            store.update(fresh)
            _selectedLayer.value = LayerSelection.Visualizer(fresh.visualizers.first().id)
            _statusMessage.value = "Nuevo proyecto creado."
        }
    }

    fun undo() {
        store.undo()
        ensureValidSelection()
        syncAudioTrackIfChanged()
    }

    fun redo() {
        store.redo()
        ensureValidSelection()
        syncAudioTrackIfChanged()
    }

    private fun ensureValidSelection() {
        val p = store.current
        when (val sel = _selectedLayer.value) {
            is LayerSelection.Visualizer -> {
                if (p.visualizers.none { it.id == sel.id }) {
                    _selectedLayer.value = LayerSelection.Visualizer(p.visualizers.first().id)
                }
            }
            is LayerSelection.Text -> {
                if (p.texts.none { it.id == sel.id }) {
                    _selectedLayer.value = LayerSelection.Visualizer(p.visualizers.first().id)
                }
            }
            else -> Unit
        }
    }

    private fun syncAudioTrackIfChanged() {
        val path = store.current.audio.localPath
        if (path != null && path != lastAudioLoadedPath) {
            viewModelScope.launch {
                runCatching {
                    audioEngine.loadAudio(path)
                    lastAudioLoadedPath = path
                }
            }
        }
    }

    fun importAudio(uri: Uri) {
        viewModelScope.launch {
            try {
                _statusMessage.value = "Procesando audio..."
                audioEngine.stopPlayback()
                _isPlaying.value = false
                _currentTimeSec.value = 0.0
                _rangeError.value = null
                renderer.resetSmoothing()

                val (name, path) = ProjectPersistence.importMediaFromUri(
                    context = getApplication(),
                    uri = uri,
                    prefix = "audio",
                    fallbackName = "audio.mp3"
                )
                val decoded = audioEngine.loadAudio(path)
                lastAudioLoadedPath = path
                audioEngine.updateVolume(store.current.audio.volume)

                updateAudio {
                    it.copy(
                        fileName = name,
                        localPath = path,
                        duration = decoded.durationSec,
                        start = 0.0,
                        end = decoded.durationSec
                    )
                }
                _statusMessage.value = "Audio importado: $name"
            } catch (e: Throwable) {
                _statusMessage.value = "Error al importar audio: ${e.message ?: "formato no compatible"}"
            }
        }
    }

    fun importBackground(uri: Uri) {
        viewModelScope.launch {
            try {
                val (name, path) = ProjectPersistence.importMediaFromUri(
                    context = getApplication(),
                    uri = uri,
                    prefix = "bg",
                    fallbackName = "background.png"
                )
                updateBackground {
                    it.copy(fileName = name, localPath = path)
                }
                _statusMessage.value = "Imagen de fondo importada: $name"
            } catch (e: Throwable) {
                _statusMessage.value = "Error al importar imagen: ${e.message ?: "archivo inválido"}"
            }
        }
    }

    fun clearBackgroundImage() {
        updateBackground { it.copy(fileName = null, localPath = null) }
    }

    fun togglePlayPause() {
        val audio = store.current.audio
        if (audio.localPath.isNullOrBlank() || audio.duration <= 0.0) {
            _rangeError.value = "Importa un audio válido primero."
            return
        }
        val effectiveEnd = if (audio.end > audio.start) audio.end else audio.duration
        val error = AudioRangeUtils.validateAudioRange(AudioRange(audio.start, effectiveEnd), audio.duration)
        if (error != null) {
            _rangeError.value = error
            return
        }
        _rangeError.value = null

        viewModelScope.launch {
            if (_isPlaying.value) {
                audioEngine.stopPlayback()
                _isPlaying.value = false
            } else {
                val seekPos = if (_currentTimeSec.value < audio.start || _currentTimeSec.value >= effectiveEnd) {
                    audio.start
                } else {
                    _currentTimeSec.value
                }
                startPlaybackRange(
                    seekStart = seekPos,
                    playEnd = effectiveEnd,
                    rangeStart = audio.start,
                    rangeEnd = effectiveEnd
                )
            }
        }
    }

    fun stopPlayback() {
        viewModelScope.launch {
            audioEngine.stopPlayback()
            _isPlaying.value = false
            _currentTimeSec.value = store.current.audio.start
        }
    }

    fun seekTo(timeSec: Double) {
        val audio = store.current.audio
        val effectiveEnd = if (audio.end > audio.start) audio.end else audio.duration
        val clamped = timeSec.coerceIn(audio.start, maxOf(audio.start, effectiveEnd))
        _currentTimeSec.value = clamped
        if (_isPlaying.value) {
            viewModelScope.launch {
                startPlaybackRange(
                    seekStart = clamped,
                    playEnd = effectiveEnd,
                    rangeStart = audio.start,
                    rangeEnd = effectiveEnd
                )
            }
        }
    }

    fun previewInitialRange() {
        val audio = store.current.audio
        val effectiveEnd = if (audio.end > audio.start) audio.end else audio.duration
        val range = AudioRangeUtils.getInitialPreviewRange(AudioRange(audio.start, effectiveEnd))
        playSpecificRange(range, audio.start, effectiveEnd)
    }

    fun previewFinalRange() {
        val audio = store.current.audio
        val effectiveEnd = if (audio.end > audio.start) audio.end else audio.duration
        val range = AudioRangeUtils.getFinalPreviewRange(AudioRange(audio.start, effectiveEnd))
        playSpecificRange(range, audio.start, effectiveEnd)
    }

    private fun playSpecificRange(range: AudioRange, fullStart: Double, fullEnd: Double) {
        val audio = store.current.audio
        if (audio.localPath.isNullOrBlank()) {
            _rangeError.value = "Importa un audio primero."
            return
        }
        val error = AudioRangeUtils.validateAudioRange(range, audio.duration)
        if (error != null) {
            _rangeError.value = error
            return
        }
        _rangeError.value = null
        viewModelScope.launch {
            startPlaybackRange(range.start, range.end, fullStart, fullEnd)
        }
    }

    private suspend fun startPlaybackRange(
        seekStart: Double,
        playEnd: Double,
        rangeStart: Double,
        rangeEnd: Double
    ) {
        val audio = store.current.audio
        audioEngine.updateVolume(audio.volume)
        _currentTimeSec.value = seekStart
        _isPlaying.value = true
        audioEngine.startPlayback(
            startSec = seekStart,
            endSec = playEnd,
            rangeStartSec = rangeStart,
            rangeEndSec = rangeEnd,
            fadeInSec = audio.fadeIn,
            fadeOutSec = audio.fadeOut,
            onPositionChanged = { pos -> _currentTimeSec.value = pos },
            onCompleted = { _isPlaying.value = false }
        )
    }

    fun currentAnalysisFrame(): AudioAnalysisFrame? {
        if (audioEngine.currentTrack == null) return null
        return audioEngine.readAnalysisFrame(_currentTimeSec.value)
    }

    fun saveProject(uri: Uri, asTemplate: Boolean) {
        viewModelScope.launch {
            try {
                ProjectPersistence.saveProjectArchive(
                    context = getApplication(),
                    uri = uri,
                    project = store.current,
                    asTemplate = asTemplate
                )
                _statusMessage.value = if (asTemplate) {
                    "Plantilla guardada sin audio."
                } else {
                    "Proyecto .vproj guardado correctamente."
                }
            } catch (e: Throwable) {
                _statusMessage.value = "No se pudo guardar: ${e.message ?: "error de escritura"}"
            }
        }
    }

    fun openProject(uri: Uri) {
        viewModelScope.launch {
            try {
                audioEngine.stopPlayback()
                _isPlaying.value = false
                renderer.resetSmoothing()
                val opened = ProjectPersistence.openProjectArchive(getApplication(), uri)
                val finalAudio = if (!opened.audio.localPath.isNullOrBlank()) {
                    val decoded = audioEngine.loadAudio(opened.audio.localPath)
                    lastAudioLoadedPath = opened.audio.localPath
                    opened.audio.copy(
                        duration = if (opened.audio.duration > 0.0) opened.audio.duration else decoded.durationSec,
                        end = if (opened.audio.end > 0.0) opened.audio.end else decoded.durationSec
                    )
                } else {
                    lastAudioLoadedPath = null
                    opened.audio
                }
                val finalProject = opened.copy(audio = finalAudio)
                store.update(finalProject)
                audioEngine.updateVolume(finalProject.audio.volume)
                _currentTimeSec.value = finalProject.audio.start
                _selectedLayer.value = LayerSelection.Visualizer(finalProject.visualizers.first().id)
                _statusMessage.value = "Proyecto cargado: ${finalProject.name}"
            } catch (e: Throwable) {
                _statusMessage.value = e.message ?: "No se pudo abrir el proyecto .vproj."
            }
        }
    }

    fun exportVideoToUri(uri: Uri) {
        val current = store.current
        if (current.audio.localPath.isNullOrBlank() || current.audio.duration <= 0.0) {
            _statusMessage.value = "Carga un audio válido antes de exportar."
            return
        }
        val effectiveEnd = if (current.audio.end > current.audio.start) current.audio.end else current.audio.duration
        val error = AudioRangeUtils.validateAudioRange(AudioRange(current.audio.start, effectiveEnd), current.audio.duration)
        if (error != null) {
            _statusMessage.value = error
            return
        }

        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            try {
                audioEngine.stopPlayback()
                _isPlaying.value = false
                _exportProgress.value = 0f
                _statusMessage.value = "Exportando video... 0%"
                VideoExporter.exportToMp4Uri(
                    context = getApplication(),
                    destinationUri = uri,
                    project = current,
                    audioEngine = audioEngine,
                    onProgress = { progress, message ->
                        _exportProgress.value = progress
                        _statusMessage.value = message
                    }
                )
                _exportProgress.value = null
            } catch (_: CancellationException) {
                _exportProgress.value = null
                _statusMessage.value = "Exportación cancelada."
            } catch (e: Throwable) {
                _exportProgress.value = null
                _statusMessage.value = "No se pudo exportar: ${e.message ?: "error de codificación"}"
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportProgress.value = null
        _statusMessage.value = "Exportación cancelada."
    }

    override fun onCleared() {
        super.onCleared()
        exportJob?.cancel()
        audioEngine.release()
        renderer.clearCaches()
    }
}
