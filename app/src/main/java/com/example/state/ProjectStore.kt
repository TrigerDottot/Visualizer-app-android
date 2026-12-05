package com.example.state

import com.example.model.ProjectState
import com.example.model.SpectrumLayer
import com.example.model.SpectrumVisualizerLayer
import com.example.model.VisualizerLayer
import com.example.model.defaultProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProjectStore(initial: ProjectState = defaultProject()) {
    private val _project = MutableStateFlow(initial)
    val project: StateFlow<ProjectState> = _project.asStateFlow()

    private val _past = MutableStateFlow<List<ProjectState>>(emptyList())
    val past: StateFlow<List<ProjectState>> = _past.asStateFlow()

    private val _future = MutableStateFlow<List<ProjectState>>(emptyList())
    val future: StateFlow<List<ProjectState>> = _future.asStateFlow()

    val current: ProjectState get() = _project.value

    fun update(next: ProjectState) {
        val prev = _project.value
        if (prev == next) return
        _past.value = (_past.value + prev).takeLast(100)
        _project.value = next
        _future.value = emptyList()
    }

    fun replaceWithoutHistory(next: ProjectState) {
        _project.value = next
        _past.value = emptyList()
        _future.value = emptyList()
    }

    fun undo() {
        val currentPast = _past.value
        if (currentPast.isEmpty()) return
        val previous = currentPast.last()
        _future.value = listOf(_project.value) + _future.value
        _project.value = previous
        _past.value = currentPast.dropLast(1)
    }

    fun redo() {
        val currentFuture = _future.value
        if (currentFuture.isEmpty()) return
        val next = currentFuture.first()
        _past.value = (_past.value + _project.value).takeLast(100)
        _project.value = next
        _future.value = currentFuture.drop(1)
    }
}

fun synchronizeSpectrumMirror(visualizers: List<VisualizerLayer>, baseSpectrum: SpectrumLayer): SpectrumLayer {
    val first = visualizers.firstOrNull() as? SpectrumVisualizerLayer ?: return baseSpectrum
    return baseSpectrum.copy(
        name = first.name,
        preset = first.preset,
        x = first.x,
        y = first.y,
        scale = first.scale,
        rotation = first.rotation,
        inclination = first.inclination,
        count = first.count,
        size = first.size,
        barWidth = first.barWidth,
        barSpacing = first.barSpacing,
        blockGap = first.blockGap,
        blockRounding = first.blockRounding,
        blockHeight = first.blockHeight,
        mirror = first.mirror,
        minFrequency = first.minFrequency,
        maxFrequency = first.maxFrequency,
        sensitivity = first.sensitivity,
        maxHeight = first.maxHeight,
        riseSmoothing = first.riseSmoothing,
        fallSmoothing = first.fallSmoothing,
        responseSpeed = first.responseSpeed,
        opacity = first.opacity,
        color = first.color,
        gradient = baseSpectrum.gradient.copy(
            start = first.gradient.firstOrNull()?.color ?: baseSpectrum.gradient.start,
            end = first.gradient.lastOrNull()?.color ?: baseSpectrum.gradient.end,
            angle = first.gradientAngle
        ),
        useGradient = first.useGradient,
        shadow = first.shadow,
        blur = first.blur
    )
}
