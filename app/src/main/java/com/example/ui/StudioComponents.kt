package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.GradientStop
import com.example.render.GradientHelper
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderBright
import com.example.ui.theme.StudioControl
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletPrimary
import kotlin.math.roundToInt

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)) {
        HorizontalDivider(color = StudioBorder)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary
        )
    }
}

@Composable
fun StudioTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VioletAccent,
                unfocusedBorderColor = StudioBorderBright,
                focusedContainerColor = StudioElevated,
                unfocusedContainerColor = StudioElevated,
                cursorColor = VioletAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@Composable
fun StudioNumberField(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float = 1f,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    var text by remember(value) {
        mutableStateOf(
            if (step >= 1f && value % 1f == 0f) value.toInt().toString()
            else "%.2f".format(value)
        )
    }
    LaunchedEffect(value) {
        val parsed = text.toFloatOrNull()
        if (parsed == null || kotlin.math.abs(parsed - value) > 0.005f) {
            text = if (step >= 1f && value % 1f == 0f) value.toInt().toString() else "%.2f".format(value)
        }
    }

    Column(modifier = modifier.padding(bottom = 10.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = text,
            onValueChange = { incoming ->
                text = incoming
                incoming.toFloatOrNull()?.let { parsed ->
                    onValueChange(parsed.coerceIn(min, max))
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VioletAccent,
                unfocusedBorderColor = StudioBorderBright,
                focusedContainerColor = StudioElevated,
                unfocusedContainerColor = StudioElevated,
                cursorColor = VioletAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@Composable
fun StudioSliderField(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueLabel: String = "%.2f".format(value)
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            Text(text = valueLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = onValueChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = VioletAccent,
                activeTrackColor = VioletPrimary,
                inactiveTrackColor = StudioControl
            )
        )
    }
}

@Composable
fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = VioletPrimary,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = StudioControl
            )
        )
    }
}

@Composable
fun <T> StudioDropdownField(
    label: String,
    selected: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.padding(bottom = 10.dp)) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, StudioBorderBright),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = StudioElevated,
                    contentColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Text(
                    text = optionLabel(selected),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = label)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(StudioControl)
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(opt), color = TextPrimary) },
                        onClick = {
                            onSelect(opt)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StudioColorRow(
    label: String,
    hexColor: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val parsedColor = remember(hexColor) {
        Color(GradientHelper.parseHexColor(hexColor, android.graphics.Color.WHITE))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable { showPicker = true }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = hexColor.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(parsedColor)
                    .border(1.dp, StudioBorderBright, RoundedCornerShape(6.dp))
            )
        }
    }

    if (showPicker) {
        ColorPickerDialog(
            initialHex = hexColor,
            onDismiss = { showPicker = false },
            onConfirm = { newHex ->
                onColorSelected(newHex)
                showPicker = false
            }
        )
    }
}

@Composable
fun GradientEditor(
    stops: List<GradientStop>,
    onUpdateStops: (List<GradientStop>) -> Unit
) {
    val normalized = GradientHelper.normalizeGradientStops(stops)
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Paradas del degradado", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            IconButton(
                onClick = {
                    val lastColor = normalized.lastOrNull()?.color ?: "#ffffff"
                    onUpdateStops(normalized + GradientStop(lastColor))
                },
                modifier = Modifier.testTag("add_gradient_stop_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir parada", tint = VioletAccent)
            }
        }

        normalized.forEachIndexed { index, stop ->
            val color = Color(GradientHelper.parseHexColor(stop.color, android.graphics.Color.WHITE))
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(color)
                        .border(1.dp, StudioBorderBright, RoundedCornerShape(6.dp))
                        .clickable { editingIndex = index }
                )
                Text(
                    text = "#${index + 1} ${stop.color.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onUpdateStops(GradientHelper.moveGradientStop(normalized, index, -1)) },
                    enabled = index > 0
                ) {
                    Icon(
                        Icons.Default.ArrowUpward,
                        contentDescription = "Mover parada ${index + 1} arriba",
                        tint = if (index > 0) TextSecondary else TextMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { onUpdateStops(GradientHelper.moveGradientStop(normalized, index, 1)) },
                    enabled = index < normalized.lastIndex
                ) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        contentDescription = "Mover parada ${index + 1} abajo",
                        tint = if (index < normalized.lastIndex) TextSecondary else TextMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = { onUpdateStops(GradientHelper.removeGradientStop(normalized, index)) },
                    enabled = normalized.size > 2
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Eliminar parada ${index + 1}",
                        tint = if (normalized.size > 2) TextSecondary else TextMuted.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }

    editingIndex?.let { idx ->
        if (idx in normalized.indices) {
            ColorPickerDialog(
                initialHex = normalized[idx].color,
                onDismiss = { editingIndex = null },
                onConfirm = { newHex ->
                    val updated = normalized.mapIndexed { i, item ->
                        if (i == idx) GradientStop(newHex) else item
                    }
                    onUpdateStops(updated)
                    editingIndex = null
                }
            )
        }
    }
}

@Composable
fun ColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialInt = remember(initialHex) { GradientHelper.parseHexColor(initialHex, android.graphics.Color.WHITE) }
    var red by remember { mutableFloatStateOf(android.graphics.Color.red(initialInt) / 255f) }
    var green by remember { mutableFloatStateOf(android.graphics.Color.green(initialInt) / 255f) }
    var blue by remember { mutableFloatStateOf(android.graphics.Color.blue(initialInt) / 255f) }

    val hexOut = String.format(
        "#%02x%02x%02x",
        (red * 255).roundToInt().coerceIn(0, 255),
        (green * 255).roundToInt().coerceIn(0, 255),
        (blue * 255).roundToInt().coerceIn(0, 255)
    )

    val swatches = listOf(
        "#7dd3fc", "#c084fc", "#745ce2", "#ffffff",
        "#f472b6", "#34d399", "#fbbf24", "#f87171",
        "#38bdf8", "#a78bfa", "#fb923c", "#090b12"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Seleccionar color", color = TextPrimary, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(red, green, blue))
                            .border(1.dp, StudioBorderBright, RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = hexOut.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatches.take(6).forEach { sw ->
                        val c = Color(GradientHelper.parseHexColor(sw))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, StudioBorderBright, CircleShape)
                                .clickable {
                                    val ci = GradientHelper.parseHexColor(sw)
                                    red = android.graphics.Color.red(ci) / 255f
                                    green = android.graphics.Color.green(ci) / 255f
                                    blue = android.graphics.Color.blue(ci) / 255f
                                }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatches.drop(6).forEach { sw ->
                        val c = Color(GradientHelper.parseHexColor(sw))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, StudioBorderBright, CircleShape)
                                .clickable {
                                    val ci = GradientHelper.parseHexColor(sw)
                                    red = android.graphics.Color.red(ci) / 255f
                                    green = android.graphics.Color.green(ci) / 255f
                                    blue = android.graphics.Color.blue(ci) / 255f
                                }
                        )
                    }
                }

                StudioSliderField("Rojo", red, 0f, 1f, { red = it }, valueLabel = "${(red * 255).roundToInt()}")
                StudioSliderField("Verde", green, 0f, 1f, { green = it }, valueLabel = "${(green * 255).roundToInt()}")
                StudioSliderField("Azul", blue, 0f, 1f, { blue = it }, valueLabel = "${(blue * 255).roundToInt()}")
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hexOut) },
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text(title, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VioletAccent,
                    unfocusedBorderColor = StudioBorderBright,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
