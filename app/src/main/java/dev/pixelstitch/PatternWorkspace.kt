package dev.pixelstitch

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.pixelstitch.data.PaletteColor
import dev.pixelstitch.data.Pattern
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

@Composable
@Suppress("ktlint:standard:function-naming")
fun PatternWorkspace(
    state: ProjectUiState,
    model: ProjectViewModel,
    modifier: Modifier = Modifier,
) {
    val project = state.selectedProject ?: return
    var showPaletteEditor by rememberSaveable { mutableStateOf(false) }
    var paletteEditorId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showFabricCalculator by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = model::closeProject, enabled = !state.saving) {
                Text(stringResource(R.string.back))
            }
            Text(project.name, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
        when {
            state.patternLoading -> CircularProgressIndicator()
            state.patternError != null -> {
                Text(stringResource(state.patternError), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { model.openProject(project) }) {
                    Text(stringResource(R.string.retry))
                }
            }
            state.pattern != null -> {
                val pattern = state.pattern
                Text(stringResource(R.string.pattern_help), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !state.editMode,
                        onClick = { model.setEditMode(false) },
                        label = { Text(stringResource(R.string.progress_mode)) },
                    )
                    FilterChip(
                        selected = state.editMode,
                        onClick = { model.setEditMode(true) },
                        label = { Text(stringResource(R.string.edit_mode)) },
                    )
                }
                if (state.editMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        pattern.palette.forEach { color ->
                            FilterChip(
                                selected = state.editColor == color.id,
                                onClick = { model.selectEditColor(color.id) },
                                leadingIcon = {
                                    Canvas(Modifier.size(16.dp)) {
                                        drawCircle(Color(color.argb))
                                    }
                                },
                                label = { Text("${color.symbol} ${color.name}") },
                                shape = CircleShape,
                            )
                        }
                    }
                    state.editError?.let {
                        Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                    }
                }
                Text(
                    pluralStringResource(
                        R.plurals.stitch_progress,
                        pattern.completed.size,
                        pattern.completed.count { it != 0.toByte() },
                        pattern.completed.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                PatternGrid(
                    pattern = pattern,
                    selectedColor = state.selectedColor,
                    enabled = !state.saving,
                    onStitchClick = model::toggleStitch,
                    editMode = state.editMode,
                    onStitchPaint = model::editStitches,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
                state.progressError?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.palette))
                    FilterChip(
                        selected = state.selectedColor == null,
                        onClick = { model.selectColor(null) },
                        label = { Text(stringResource(R.string.all_colors)) },
                    )
                    pattern.palette.forEach { color ->
                        FilterChip(
                            selected = state.selectedColor == color.id,
                            onClick = { model.selectColor(color.id) },
                            leadingIcon = {
                                Canvas(Modifier.size(16.dp)) {
                                    drawCircle(Color(color.argb))
                                }
                            },
                            label = { Text(color.name) },
                            shape = CircleShape,
                        )
                    }
                    TextButton(onClick = {
                        paletteEditorId = null
                        showPaletteEditor = true
                    }) {
                        Text(stringResource(R.string.add_palette_color))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.edit_palette))
                    pattern.palette.forEach { color ->
                        TextButton(onClick = {
                            paletteEditorId = color.id
                            showPaletteEditor = true
                        }) {
                            Text("${color.symbol} ${color.name}")
                        }
                    }
                }
                state.paletteError?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = model::undo, enabled = state.canUndo && !state.saving) {
                        Text(stringResource(R.string.undo))
                    }
                    TextButton(onClick = model::redo, enabled = state.canRedo && !state.saving) {
                        Text(stringResource(R.string.redo))
                    }
                    TextButton(onClick = { showFabricCalculator = true }) {
                        Text(stringResource(R.string.fabric_calculator))
                    }
                    TextButton(onClick = model::exportImage) {
                        Text(stringResource(R.string.export_image))
                    }
                    TextButton(onClick = model::exportPdf) {
                        Text(stringResource(R.string.export_pdf))
                    }
                }
                state.exportError?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
                if (showFabricCalculator) {
                    FabricCalculatorDialog(pattern, onDismiss = { showFabricCalculator = false })
                }
                StitchCoordinates(
                    pattern,
                    !state.saving,
                    state.editMode,
                    model::toggleStitch,
                    model::editStitches,
                )
                if (showPaletteEditor) {
                    PaletteEditorDialog(
                        color = pattern.palette.firstOrNull { it.id == paletteEditorId },
                        paletteSize = pattern.palette.size,
                        onDismiss = { showPaletteEditor = false },
                        onSave = { name, argb, symbol ->
                            if (paletteEditorId == null) {
                                model.addPaletteColor(name, argb, symbol)
                            } else {
                                model.updatePaletteColor(paletteEditorId!!, name, argb, symbol)
                            }
                            showPaletteEditor = false
                        },
                        onMove = { offset ->
                            paletteEditorId?.let { model.movePaletteColor(it, offset) }
                        },
                        onRemove = {
                            paletteEditorId?.let { model.removePaletteColor(it) }
                            showPaletteEditor = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming")
private fun FabricCalculatorDialog(
    pattern: Pattern,
    onDismiss: () -> Unit,
) {
    var count by rememberSaveable { mutableStateOf("") }
    var seam by rememberSaveable { mutableStateOf("1") }
    var unit by rememberSaveable { mutableStateOf(FabricUnit.INCHES.name) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    var result by remember { mutableStateOf<FabricMeasurement?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fabric_calculator)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.fabric_calculator_dimensions, pattern.width, pattern.height))
                OutlinedTextField(
                    value = count,
                    onValueChange = {
                        count = it
                        invalid = false
                        result = null
                    },
                    label = { Text(stringResource(R.string.fabric_count)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    value = seam,
                    onValueChange = {
                        seam = it
                        invalid = false
                        result = null
                    },
                    label = { Text(stringResource(R.string.seam_allowance)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = unit == FabricUnit.INCHES.name,
                        onClick = {
                            unit = FabricUnit.INCHES.name
                            result = null
                        },
                        label = { Text(stringResource(R.string.inches)) },
                    )
                    FilterChip(
                        selected = unit == FabricUnit.CENTIMETERS.name,
                        onClick = {
                            unit = FabricUnit.CENTIMETERS.name
                            result = null
                        },
                        label = { Text(stringResource(R.string.centimeters)) },
                    )
                }
                result?.let {
                    val width = "%.2f".format(it.width)
                    val height = "%.2f".format(it.height)
                    val unitName =
                        if (it.unit == FabricUnit.INCHES) {
                            stringResource(R.string.inches)
                        } else {
                            stringResource(R.string.centimeters)
                        }
                    Text(stringResource(R.string.fabric_result, width, height, unitName))
                }
                if (invalid) {
                    Text(stringResource(R.string.invalid_fabric_settings), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val fabricCount = count.toDoubleOrNull()
                val allowance = seam.toDoubleOrNull()
                if (fabricCount == null || allowance == null) {
                    invalid = true
                } else {
                    try {
                        result =
                            calculateFabricSize(
                                pattern.width,
                                pattern.height,
                                fabricCount,
                                allowance,
                                FabricUnit.valueOf(unit),
                            )
                        invalid = false
                    } catch (_: IllegalArgumentException) {
                        invalid = true
                    }
                }
            }) { Text(stringResource(R.string.calculate)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
@Suppress("ktlint:standard:function-naming")
private fun StitchCoordinates(
    pattern: Pattern,
    enabled: Boolean,
    editMode: Boolean,
    onStitchClick: (Int) -> Unit,
    onStitchEdit: (List<Int>) -> Unit,
) {
    var column by rememberSaveable { mutableStateOf("") }
    var row by rememberSaveable { mutableStateOf("") }
    var invalid by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = column,
            onValueChange = {
                column = it
                invalid = false
            },
            label = { Text(stringResource(R.string.stitch_column)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            isError = invalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            value = row,
            onValueChange = {
                row = it
                invalid = false
            },
            label = { Text(stringResource(R.string.stitch_row)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            isError = invalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Button(
            enabled = enabled,
            onClick = {
                val x = column.toIntOrNull()
                val y = row.toIntOrNull()
                if (x == null || y == null || x !in 1..pattern.width || y !in 1..pattern.height) {
                    invalid = true
                } else {
                    val index = (y - 1) * pattern.width + x - 1
                    if (editMode) onStitchEdit(listOf(index)) else onStitchClick(index)
                }
            },
        ) {
            Text(stringResource(if (editMode) R.string.edit_stitch else R.string.mark_stitch))
        }
    }
    if (invalid) Text(stringResource(R.string.invalid_coordinates), color = MaterialTheme.colorScheme.error)
}

@Composable
@Suppress("ktlint:standard:function-naming")
private fun PaletteEditorDialog(
    color: PaletteColor?,
    paletteSize: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, String) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var name by rememberSaveable(color?.id) { mutableStateOf(color?.name ?: "") }
    var hex by rememberSaveable(color?.id) {
        mutableStateOf(color?.let { String.format("#%06X", it.argb and 0xffffff) } ?: "#000000")
    }
    var symbol by rememberSaveable(color?.id) { mutableStateOf(color?.symbol ?: "") }
    var invalid by rememberSaveable(color?.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (color == null) R.string.add_palette_color else R.string.edit_palette_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        invalid = false
                    },
                    label = { Text(stringResource(R.string.palette_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = hex,
                    onValueChange = {
                        hex = it
                        invalid = false
                    },
                    label = { Text(stringResource(R.string.palette_color)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = symbol,
                    onValueChange = {
                        if (it.length <= 6) {
                            symbol = it
                            invalid = false
                        }
                    },
                    label = { Text(stringResource(R.string.palette_symbol)) },
                    singleLine = true,
                )
                if (color != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onMove(-1) }) { Text(stringResource(R.string.move_palette_up)) }
                        TextButton(onClick = { onMove(1) }) { Text(stringResource(R.string.move_palette_down)) }
                        TextButton(
                            onClick = onRemove,
                            enabled = paletteSize > 1,
                        ) { Text(stringResource(R.string.remove_palette_color)) }
                    }
                }
                if (invalid) {
                    Text(stringResource(R.string.invalid_palette), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val argb =
                    try {
                        android.graphics.Color.parseColor(hex.trim())
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                val symbolValue = symbol.trim()
                if (name.isBlank() || argb == null || symbolValue.isBlank()) {
                    invalid = true
                } else {
                    onSave(name.trim(), argb, symbolValue)
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
@Suppress("ktlint:standard:function-naming")
internal fun PatternGrid(
    pattern: Pattern,
    selectedColor: Int?,
    enabled: Boolean,
    onStitchClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    onStitchPaint: (List<Int>) -> Unit = {},
) {
    var zoom by rememberSaveable(pattern.width, pattern.height) { mutableFloatStateOf(1f) }
    var panX by rememberSaveable(pattern.width, pattern.height) { mutableFloatStateOf(0f) }
    var panY by rememberSaveable(pattern.width, pattern.height) { mutableFloatStateOf(0f) }
    val description = stringResource(R.string.pattern_canvas)
    val colors = remember(pattern.palette) { pattern.palette.associate { it.id to Color(it.argb) } }
    val overview =
        remember(pattern.stitches, pattern.completed, pattern.palette, selectedColor) {
            val overviewColors =
                pattern.palette.associate { color ->
                    val base = Color(color.argb)
                    val faded =
                        Color(
                            red = base.red * 0.3f + 0.7f,
                            green = base.green * 0.3f + 0.7f,
                            blue = base.blue * 0.3f + 0.7f,
                        )
                    color.id to
                        if (selectedColor != null && color.id != selectedColor) {
                            android.graphics.Color.rgb(
                                (faded.red * 255).toInt(),
                                (faded.green * 255).toInt(),
                                (faded.blue * 255).toInt(),
                            )
                        } else {
                            color.argb
                        }
                }
            val pixels =
                IntArray(pattern.stitches.size) { index ->
                    val id = pattern.stitches[index].toInt() and 0xffff
                    if (pattern.completed[index] != 0.toByte()) {
                        android.graphics.Color.BLACK
                    } else {
                        overviewColors.getValue(id)
                    }
                }
            Bitmap.createBitmap(pixels, pattern.width, pattern.height, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    Canvas(
        modifier
            .clipToBounds()
            .semantics { contentDescription = description }
            .pointerInput(pattern.width, pattern.height) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    zoom = (zoom * gestureZoom).coerceIn(1f, 20f)
                    val clamped = clampPan(size, pattern.width, pattern.height, zoom, Offset(panX, panY) + pan)
                    panX = clamped.x
                    panY = clamped.y
                }
            }.pointerInput(pattern.width, pattern.height, enabled, editMode) {
                detectTapGestures { tap ->
                    if (enabled) {
                        val index = stitchIndex(size, pattern.width, pattern.height, zoom, Offset(panX, panY), tap)
                        index?.let {
                            if (editMode) onStitchPaint(listOf(it)) else onStitchClick(it)
                        }
                    }
                }
            }.pointerInput(pattern.width, pattern.height, enabled, editMode) {
                if (!editMode) return@pointerInput
                val visited = mutableSetOf<Int>()
                detectDragGestures(
                    onDragStart = { position ->
                        if (enabled) {
                            visited.clear()
                            stitchIndex(size, pattern.width, pattern.height, zoom, Offset(panX, panY), position)
                                ?.let(visited::add)
                        }
                    },
                    onDrag = { change, _ ->
                        if (enabled) {
                            change.consume()
                            stitchIndex(size, pattern.width, pattern.height, zoom, Offset(panX, panY), change.position)
                                ?.let(visited::add)
                        }
                    },
                    onDragEnd = {
                        if (enabled && visited.isNotEmpty()) onStitchPaint(visited.toList())
                    },
                    onDragCancel = {
                        if (enabled && visited.isNotEmpty()) onStitchPaint(visited.toList())
                    },
                )
            },
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val grid = geometry(IntSize(size.width.toInt(), size.height.toInt()), pattern.width, pattern.height, zoom, Offset(panX, panY))
        val startX = floor(-grid.origin.x / grid.cell).toInt().coerceIn(0, pattern.width)
        val endX = ceil((size.width - grid.origin.x) / grid.cell).toInt().coerceIn(0, pattern.width)
        val startY = floor(-grid.origin.y / grid.cell).toInt().coerceIn(0, pattern.height)
        val endY = ceil((size.height - grid.origin.y) / grid.cell).toInt().coerceIn(0, pattern.height)
        clipRect {
            if (grid.cell < 3f) {
                drawImage(
                    overview,
                    dstOffset = IntOffset(grid.origin.x.toInt(), grid.origin.y.toInt()),
                    dstSize =
                        IntSize(
                            max(1, (grid.cell * pattern.width).toInt()),
                            max(1, (grid.cell * pattern.height).toInt()),
                        ),
                    filterQuality = FilterQuality.None,
                )
                return@clipRect
            }
            for (y in startY until endY) {
                for (x in startX until endX) {
                    val index = y * pattern.width + x
                    val colorId = pattern.stitches[index].toInt() and 0xffff
                    val topLeft = grid.origin + Offset(x * grid.cell, y * grid.cell)
                    drawRect(colors.getValue(colorId), topLeft, Size(grid.cell, grid.cell))
                    if (selectedColor != null && selectedColor != colorId) {
                        drawRect(Color.White.copy(alpha = 0.7f), topLeft, Size(grid.cell, grid.cell))
                    }
                    if (pattern.completed[index] != 0.toByte()) {
                        drawLine(
                            Color.Black,
                            topLeft + Offset(grid.cell * 0.2f, grid.cell * 0.2f),
                            topLeft + Offset(grid.cell * 0.8f, grid.cell * 0.8f),
                            max(1f, grid.cell * 0.08f),
                        )
                        drawLine(
                            Color.Black,
                            topLeft + Offset(grid.cell * 0.8f, grid.cell * 0.2f),
                            topLeft + Offset(grid.cell * 0.2f, grid.cell * 0.8f),
                            max(1f, grid.cell * 0.08f),
                        )
                    }
                    drawRect(
                        Color.DarkGray,
                        topLeft,
                        Size(grid.cell, grid.cell),
                        style =
                            androidx.compose.ui.graphics.drawscope
                                .Stroke(width = 1f),
                    )
                }
            }
        }
    }
}
