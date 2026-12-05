package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FullscreenPreviewOverlay
import com.example.ui.LayersPanel
import com.example.ui.PreviewStage
import com.example.ui.PropertiesPanel
import com.example.ui.StudioViewModel
import com.example.ui.TextInputDialog
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderBright
import com.example.ui.theme.StudioControl
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.VisualizerAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VisualizerAppTheme {
                VisualizerStudioScreen()
            }
        }
    }
}

@Composable
fun VisualizerStudioScreen(vm: StudioViewModel = viewModel()) {
    val project by vm.project.collectAsStateWithLifecycle()
    val past by vm.pastHistory.collectAsStateWithLifecycle()
    val future by vm.futureHistory.collectAsStateWithLifecycle()
    val selectedLayer by vm.selectedLayer.collectAsStateWithLifecycle()
    val previewQuality by vm.previewQuality.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val currentTimeSec by vm.currentTimeSec.collectAsStateWithLifecycle()
    val rangeError by vm.rangeError.collectAsStateWithLifecycle()
    val exportProgress by vm.exportProgress.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val isFullscreen by vm.isFullscreen.collectAsStateWithLifecycle()
    val animTickMs by vm.animTickMs.collectAsStateWithLifecycle()

    var showProjectNameDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { vm.importAudio(it) }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { vm.importBackground(it) }
    }

    val openProjectPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { vm.openProject(it) }
    }

    val saveProjectPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        uri?.let { vm.saveProject(it, asTemplate = false) }
    }

    val saveTemplatePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        uri?.let { vm.saveProject(it, asTemplate = true) }
    }

    val exportMp4Picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri: Uri? ->
        uri?.let { vm.exportVideoToUri(it) }
    }

    val launchAudioPicker = {
        audioPicker.launch(arrayOf("audio/*"))
    }
    val launchImagePicker = {
        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val launchOpenProject = {
        openProjectPicker.launch(arrayOf("*/*"))
    }
    val launchSaveProject = {
        val safe = project.name.ifBlank { "visualizer-project" }
        saveProjectPicker.launch("$safe.vproj")
    }
    val launchSaveTemplate = {
        val safe = project.name.ifBlank { "visualizer-template" }
        saveTemplatePicker.launch("$safe-template.vproj")
    }
    val launchExportMp4 = {
        val safe = project.name.ifBlank { "visualizer-export" }
        exportMp4Picker.launch("$safe.mp4")
    }

    if (isFullscreen) {
        BackHandler { vm.setFullscreen(false) }
        FullscreenPreviewOverlay(
            project = project,
            previewQuality = previewQuality,
            animTickMs = animTickMs,
            isPlaying = isPlaying,
            currentTimeSec = currentTimeSec,
            renderer = vm.renderer,
            analysisFrameProvider = vm::currentAnalysisFrame,
            onPlayPause = vm::togglePlayPause,
            onStop = vm::stopPlayback,
            onSeek = vm::seekTo,
            onExitFullscreen = { vm.setFullscreen(false) }
        )
        return
    }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(StudioElevated, StudioObsidian)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                StudioTopBar(
                    projectName = project.name,
                    canUndo = past.isNotEmpty(),
                    canRedo = future.isNotEmpty(),
                    isExporting = exportProgress != null,
                    onEditProjectName = { showProjectNameDialog = true },
                    onNewProject = vm::newProject,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onSaveProject = launchSaveProject,
                    onOpenProject = launchOpenProject,
                    onSaveTemplate = launchSaveTemplate,
                    onExportVideo = launchExportMp4
                )

                HorizontalDivider(color = StudioBorder)

                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 840.dp
                    if (isWide) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            LayersPanel(
                                project = project,
                                selectedLayer = selectedLayer,
                                onSelectLayer = vm::selectLayer,
                                onAddVisualizer = vm::addVisualizer,
                                onAddText = vm::addTextLayer,
                                onRenameLayer = vm::renameLayer,
                                onRemoveVisualizer = vm::removeVisualizer,
                                onRemoveText = vm::removeTextLayer,
                                modifier = Modifier.width(230.dp).fillMaxHeight()
                            )
                            VerticalDivider(color = StudioBorder)
                            PreviewStage(
                                project = project,
                                previewQuality = previewQuality,
                                animTickMs = animTickMs,
                                isPlaying = isPlaying,
                                currentTimeSec = currentTimeSec,
                                rangeError = rangeError,
                                renderer = vm.renderer,
                                analysisFrameProvider = vm::currentAnalysisFrame,
                                onAspectRatioChange = { ar -> vm.updateProject { it.copy(aspectRatio = ar) } },
                                onPreviewQualityChange = vm::setPreviewQuality,
                                onImportAudio = launchAudioPicker,
                                onImportBackground = launchImagePicker,
                                onPlayPause = vm::togglePlayPause,
                                onStop = vm::stopPlayback,
                                onSeek = vm::seekTo,
                                onToggleFullscreen = { vm.setFullscreen(true) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            VerticalDivider(color = StudioBorder)
                            PropertiesPanel(
                                project = project,
                                selectedLayer = selectedLayer,
                                onImportAudio = launchAudioPicker,
                                onImportBackground = launchImagePicker,
                                onClearBackground = vm::clearBackgroundImage,
                                onPreviewInitialAudio = vm::previewInitialRange,
                                onPreviewFinalAudio = vm::previewFinalRange,
                                onUpdateAudio = vm::updateAudio,
                                onUpdateBackground = vm::updateBackground,
                                onUpdateVisualizer = vm::updateVisualizer,
                                onUpdateText = vm::updateTextLayer,
                                onUpdateFps = { fps -> vm.updateProject { it.copy(fps = fps) } },
                                onUpdateQuality = { q -> vm.updateProject { it.copy(quality = q) } },
                                modifier = Modifier.width(300.dp).fillMaxHeight()
                            )
                        }
                    } else {
                        var activeTab by remember { mutableIntStateOf(1) }
                        Column(modifier = Modifier.fillMaxSize()) {
                            PreviewStage(
                                project = project,
                                previewQuality = previewQuality,
                                animTickMs = animTickMs,
                                isPlaying = isPlaying,
                                currentTimeSec = currentTimeSec,
                                rangeError = rangeError,
                                renderer = vm.renderer,
                                analysisFrameProvider = vm::currentAnalysisFrame,
                                onAspectRatioChange = { ar -> vm.updateProject { it.copy(aspectRatio = ar) } },
                                onPreviewQualityChange = vm::setPreviewQuality,
                                onImportAudio = launchAudioPicker,
                                onImportBackground = launchImagePicker,
                                onPlayPause = vm::togglePlayPause,
                                onStop = vm::stopPlayback,
                                onSeek = vm::seekTo,
                                onToggleFullscreen = { vm.setFullscreen(true) },
                                compactMode = true,
                                modifier = Modifier.weight(0.44f).fillMaxWidth()
                            )

                            TabRow(
                                selectedTabIndex = activeTab,
                                containerColor = StudioPanel,
                                contentColor = VioletAccent,
                                indicator = { tabPositions ->
                                    if (activeTab < tabPositions.size) {
                                        TabRowDefaults.SecondaryIndicator(
                                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                                            color = VioletAccent
                                        )
                                    }
                                },
                                divider = { HorizontalDivider(color = StudioBorder) }
                            ) {
                                Tab(
                                    selected = activeTab == 0,
                                    onClick = { activeTab = 0 },
                                    text = { Text("Capas (${2 + project.visualizers.size + project.texts.size})") },
                                    modifier = Modifier.testTag("layers_tab")
                                )
                                Tab(
                                    selected = activeTab == 1,
                                    onClick = { activeTab = 1 },
                                    text = { Text("Propiedades") },
                                    modifier = Modifier.testTag("properties_tab")
                                )
                            }

                            Box(modifier = Modifier.weight(0.56f).fillMaxWidth()) {
                                if (activeTab == 0) {
                                    LayersPanel(
                                        project = project,
                                        selectedLayer = selectedLayer,
                                        onSelectLayer = { sel ->
                                            vm.selectLayer(sel)
                                            activeTab = 1
                                        },
                                        onAddVisualizer = { type ->
                                            vm.addVisualizer(type)
                                            activeTab = 1
                                        },
                                        onAddText = {
                                            vm.addTextLayer()
                                            activeTab = 1
                                        },
                                        onRenameLayer = vm::renameLayer,
                                        onRemoveVisualizer = vm::removeVisualizer,
                                        onRemoveText = vm::removeTextLayer
                                    )
                                } else {
                                    PropertiesPanel(
                                        project = project,
                                        selectedLayer = selectedLayer,
                                        onImportAudio = launchAudioPicker,
                                        onImportBackground = launchImagePicker,
                                        onClearBackground = vm::clearBackgroundImage,
                                        onPreviewInitialAudio = vm::previewInitialRange,
                                        onPreviewFinalAudio = vm::previewFinalRange,
                                        onUpdateAudio = vm::updateAudio,
                                        onUpdateBackground = vm::updateBackground,
                                        onUpdateVisualizer = vm::updateVisualizer,
                                        onUpdateText = vm::updateTextLayer,
                                        onUpdateFps = { fps -> vm.updateProject { it.copy(fps = fps) } },
                                        onUpdateQuality = { q -> vm.updateProject { it.copy(quality = q) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (statusMessage != null || exportProgress != null) {
                ExportAndStatusBanner(
                    message = statusMessage ?: "",
                    exportProgress = exportProgress,
                    onCancelExport = vm::cancelExport,
                    onDismiss = vm::dismissStatus,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }
        }
    }

    if (showProjectNameDialog) {
        TextInputDialog(
            title = "Nombre del proyecto",
            initialValue = project.name,
            onDismiss = { showProjectNameDialog = false },
            onConfirm = { newName ->
                val clean = newName.trim()
                if (clean.isNotEmpty()) {
                    vm.updateProject { it.copy(name = clean) }
                }
                showProjectNameDialog = false
            }
        )
    }
}

@Composable
private fun StudioTopBar(
    projectName: String,
    canUndo: Boolean,
    canRedo: Boolean,
    isExporting: Boolean,
    onEditProjectName: () -> Unit,
    onNewProject: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveProject: () -> Unit,
    onOpenProject: () -> Unit,
    onSaveTemplate: () -> Unit,
    onExportVideo: () -> Unit
) {
    var projectMenuOpen by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioPanel)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val compact = maxWidth < 840.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(VioletDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Text("◈", color = VioletAccent, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.clickable(onClick = onEditProjectName)) {
                    Text(
                        text = "Visualizer App",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = projectName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Deshacer",
                        tint = if (canUndo) TextSecondary else TextMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.testTag("redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Rehacer",
                        tint = if (canRedo) TextSecondary else TextMuted.copy(alpha = 0.35f)
                    )
                }

                if (compact) {
                    Box {
                        OutlinedButton(
                            onClick = { projectMenuOpen = true },
                            border = BorderStroke(1.dp, StudioBorderBright),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("project_menu_button")
                        ) {
                            Text("Archivo", style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(
                            expanded = projectMenuOpen,
                            onDismissRequest = { projectMenuOpen = false },
                            modifier = Modifier.background(StudioControl)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Nuevo proyecto", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.AddCircleOutline, null, tint = VioletAccent) },
                                onClick = { onNewProject(); projectMenuOpen = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Abrir proyecto", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.FileOpen, null, tint = VioletAccent) },
                                onClick = { onOpenProject(); projectMenuOpen = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Guardar", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Save, null, tint = VioletAccent) },
                                onClick = { onSaveProject(); projectMenuOpen = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Guardar plantilla", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, tint = VioletAccent) },
                                onClick = { onSaveTemplate(); projectMenuOpen = false }
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onNewProject,
                        border = BorderStroke(1.dp, StudioBorderBright),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Nuevo proyecto", style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(
                        onClick = onSaveProject,
                        border = BorderStroke(1.dp, StudioBorderBright),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Guardar", style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(
                        onClick = onOpenProject,
                        border = BorderStroke(1.dp, StudioBorderBright),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Abrir proyecto", style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(
                        onClick = onSaveTemplate,
                        border = BorderStroke(1.dp, StudioBorderBright),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = StudioControl, contentColor = TextSecondary),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Guardar plantilla", style = MaterialTheme.typography.labelMedium) }
                }

                Button(
                    onClick = onExportVideo,
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletPrimary,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("export_video_button")
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (compact) "Exportar" else "Exportar video",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportAndStatusBanner(
    message: String,
    exportProgress: Float?,
    onCancelExport: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(0.95f),
        shape = RoundedCornerShape(12.dp),
        color = StudioControl,
        border = BorderStroke(1.dp, StudioBorderBright),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                if (exportProgress != null) {
                    TextButton(
                        onClick = onCancelExport,
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = CoralErrorBg,
                            contentColor = CoralError
                        ),
                        modifier = Modifier.testTag("cancel_export_button")
                    ) {
                        Text("Cancelar", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar aviso", tint = TextMuted)
                    }
                }
            }
            if (exportProgress != null) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { exportProgress.coerceIn(0f, 1f) },
                    color = VioletAccent,
                    trackColor = StudioElevated,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
