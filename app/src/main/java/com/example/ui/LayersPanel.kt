package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.KaleidoscopeVisualizerLayer
import com.example.model.LayerSelection
import com.example.model.OscillatorVisualizerLayer
import com.example.model.ProjectState
import com.example.model.SpectrumVisualizerLayer
import com.example.model.VisualizerType
import com.example.ui.theme.StudioControl
import com.example.ui.theme.StudioHover
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent

@Composable
fun LayersPanel(
    project: ProjectState,
    selectedLayer: LayerSelection,
    onSelectLayer: (LayerSelection) -> Unit,
    onAddVisualizer: (VisualizerType) -> Unit,
    onAddText: () -> Unit,
    onRenameLayer: (LayerSelection, String) -> Unit,
    onRemoveVisualizer: (String) -> Unit,
    onRemoveText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var addVisualizerExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Pair<LayerSelection, String>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioPanel)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Capas",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(
                        onClick = { addVisualizerExpanded = true },
                        modifier = Modifier.testTag("add_visualizer_button")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Añadir visualizador",
                            tint = VioletAccent
                        )
                    }
                    DropdownMenu(
                        expanded = addVisualizerExpanded,
                        onDismissRequest = { addVisualizerExpanded = false },
                        modifier = Modifier.background(StudioControl)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Espectro", color = TextPrimary) },
                            onClick = {
                                onAddVisualizer(VisualizerType.SPECTRUM)
                                addVisualizerExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Oscilador", color = TextPrimary) },
                            onClick = {
                                onAddVisualizer(VisualizerType.OSCILLATOR)
                                addVisualizerExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Kaleidoscopio", color = TextPrimary) },
                            onClick = {
                                onAddVisualizer(VisualizerType.KALEIDOSCOPE)
                                addVisualizerExpanded = false
                            }
                        )
                    }
                }
                IconButton(
                    onClick = onAddText,
                    modifier = Modifier.testTag("add_text_button")
                ) {
                    Icon(
                        Icons.Default.Title,
                        contentDescription = "Añadir texto",
                        tint = VioletAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item(key = "audio") {
                LayerRowItem(
                    icon = Icons.Default.AudioFile,
                    name = project.audio.name,
                    subtitle = project.audio.fileName ?: "Sin audio",
                    active = selectedLayer == LayerSelection.Audio,
                    canRemove = false,
                    onSelect = { onSelectLayer(LayerSelection.Audio) },
                    onRename = { renameTarget = LayerSelection.Audio to project.audio.name },
                    onRemove = {}
                )
            }

            item(key = "background") {
                LayerRowItem(
                    icon = Icons.Default.Image,
                    name = project.background.name,
                    subtitle = project.background.fileName ?: "Vacío",
                    active = selectedLayer == LayerSelection.Background,
                    canRemove = false,
                    onSelect = { onSelectLayer(LayerSelection.Background) },
                    onRename = { renameTarget = LayerSelection.Background to project.background.name },
                    onRemove = {}
                )
            }

            items(project.visualizers, key = { "vis:${it.id}" }) { vis ->
                val selection = LayerSelection.Visualizer(vis.id)
                val icon = when (vis) {
                    is SpectrumVisualizerLayer -> Icons.Default.GraphicEq
                    is OscillatorVisualizerLayer -> Icons.Default.ShowChart
                    is KaleidoscopeVisualizerLayer -> Icons.Default.AutoAwesome
                }
                val displayName = when (vis) {
                    is SpectrumVisualizerLayer -> "${vis.name} · ${vis.preset.label}"
                    else -> vis.name
                }
                LayerRowItem(
                    icon = icon,
                    name = displayName,
                    subtitle = null,
                    active = selectedLayer == selection,
                    canRemove = project.visualizers.size > 1,
                    onSelect = { onSelectLayer(selection) },
                    onRename = { renameTarget = selection to vis.name },
                    onRemove = { onRemoveVisualizer(vis.id) }
                )
            }

            items(project.texts, key = { "txt:${it.id}" }) { txt ->
                val selection = LayerSelection.Text(txt.id)
                LayerRowItem(
                    icon = Icons.Default.Title,
                    name = txt.name.ifBlank { txt.text },
                    subtitle = txt.text,
                    active = selectedLayer == selection,
                    canRemove = true,
                    onSelect = { onSelectLayer(selection) },
                    onRename = { renameTarget = selection to txt.name },
                    onRemove = { onRemoveText(txt.id) }
                )
            }

            item {
                Text(
                    text = "Importa un audio y personaliza visualizadores, fondo y textos desde Propiedades.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextDim,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp)
                )
            }
        }
    }

    renameTarget?.let { (selection, currentName) ->
        TextInputDialog(
            title = "Renombrar capa",
            initialValue = currentName,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameLayer(selection, newName)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun LayerRowItem(
    icon: ImageVector,
    name: String,
    subtitle: String?,
    active: Boolean,
    canRemove: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) StudioHover else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) VioletAccent else TextMuted
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (active) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Abrir menú de capa",
                    tint = TextMuted
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.background(StudioControl)
            ) {
                DropdownMenuItem(
                    text = { Text("Seleccionar", color = TextPrimary) },
                    onClick = {
                        onSelect()
                        menuOpen = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Renombrar", color = TextPrimary) },
                    onClick = {
                        onRename()
                        menuOpen = false
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            "Eliminar",
                            color = if (canRemove) TextPrimary else TextMuted.copy(alpha = 0.4f)
                        )
                    },
                    enabled = canRemove,
                    onClick = {
                        onRemove()
                        menuOpen = false
                    }
                )
            }
        }
    }
}
