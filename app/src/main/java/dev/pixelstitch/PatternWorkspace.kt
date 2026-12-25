package dev.pixelstitch

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.pixelstitch.data.Pattern
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

@Composable
fun PatternWorkspace(state: ProjectUiState, model: ProjectViewModel, modifier: Modifier = Modifier) {
    val project = state.selectedProject ?: return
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
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = model::undo, enabled = state.canUndo && !state.saving) {
                        Text(stringResource(R.string.undo))
                    }
                    TextButton(onClick = model::redo, enabled = state.canRedo && !state.saving) {
                        Text(stringResource(R.string.redo))
                    }
                }
                StitchCoordinates(pattern, !state.saving, model::toggleStitch)
            }
        }
    }
}

@Composable
private fun StitchCoordinates(pattern: Pattern, enabled: Boolean, onStitchClick: (Int) -> Unit) {
    var column by rememberSaveable { mutableStateOf("") }
    var row by rememberSaveable { mutableStateOf("") }
    var invalid by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = column,
            onValueChange = { column = it; invalid = false },
            label = { Text(stringResource(R.string.stitch_column)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            isError = invalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            value = row,
            onValueChange = { row = it; invalid = false },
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
                    onStitchClick((y - 1) * pattern.width + x - 1)
                }
            },
        ) { Text(stringResource(R.string.mark_stitch)) }
    }
    if (invalid) Text(stringResource(R.string.invalid_coordinates), color = MaterialTheme.colorScheme.error)
}

private data class GridGeometry(val cell: Float, val origin: Offset)

private fun geometry(size: IntSize, width: Int, height: Int, zoom: Float, pan: Offset): GridGeometry {
    val cell = min(size.width.toFloat() / width, size.height.toFloat() / height) * zoom
    return GridGeometry(
        cell,
        Offset((size.width - width * cell) / 2f, (size.height - height * cell) / 2f) + pan,
    )
}

private fun clampPan(size: IntSize, width: Int, height: Int, zoom: Float, pan: Offset): Offset {
    val cell = min(size.width.toFloat() / width, size.height.toFloat() / height) * zoom
    val maxX = max(0f, (width * cell - size.width) / 2f)
    val maxY = max(0f, (height * cell - size.height) / 2f)
    return Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
}

@Composable
internal fun PatternGrid(
    pattern: Pattern,
    selectedColor: Int?,
    enabled: Boolean,
    onStitchClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoom by rememberSaveable(pattern.width, pattern.height) { mutableFloatStateOf(1f) }
    var panX by rememberSaveable(pattern.width, pattern.height) { mutableFloatStateOf(0f) }
    var panY by rememberSaveable(pattern.width, pattern.height) { mutableFloatStateOf(0f) }
    val description = stringResource(R.string.pattern_canvas)
    val colors = remember(pattern.palette) { pattern.palette.associate { it.id to Color(it.argb) } }
    val overview = remember(pattern.stitches, pattern.completed, pattern.palette, selectedColor) {
        val overviewColors = pattern.palette.associate { color ->
            val base = Color(color.argb)
            val faded = Color(
                red = base.red * 0.3f + 0.7f,
                green = base.green * 0.3f + 0.7f,
                blue = base.blue * 0.3f + 0.7f,
            )
            color.id to if (selectedColor != null && color.id != selectedColor) {
                android.graphics.Color.rgb(
                    (faded.red * 255).toInt(), (faded.green * 255).toInt(), (faded.blue * 255).toInt(),
                )
            } else {
                color.argb
            }
        }
        val pixels = IntArray(pattern.stitches.size) { index ->
            val id = pattern.stitches[index].toInt() and 0xff
            if (pattern.completed[index] != 0.toByte()) android.graphics.Color.BLACK
            else overviewColors.getValue(id)
        }
        Bitmap.createBitmap(pixels, pattern.width, pattern.height, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    Canvas(
        modifier.clipToBounds().semantics { contentDescription = description }
            .pointerInput(pattern.width, pattern.height) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    zoom = (zoom * gestureZoom).coerceIn(1f, 20f)
                    val clamped = clampPan(size, pattern.width, pattern.height, zoom, Offset(panX, panY) + pan)
                    panX = clamped.x
                    panY = clamped.y
                }
            }
            .pointerInput(pattern.width, pattern.height, enabled) {
                detectTapGestures { tap ->
                    if (enabled && size.width > 0 && size.height > 0) {
                        val grid = geometry(size, pattern.width, pattern.height, zoom, Offset(panX, panY))
                        val x = floor((tap.x - grid.origin.x) / grid.cell).toInt()
                        val y = floor((tap.y - grid.origin.y) / grid.cell).toInt()
                        if (x in 0 until pattern.width && y in 0 until pattern.height) {
                            onStitchClick(y * pattern.width + x)
                        }
                    }
                }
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
                    dstSize = IntSize(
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
                    val colorId = pattern.stitches[index].toInt() and 0xff
                    val topLeft = grid.origin + Offset(x * grid.cell, y * grid.cell)
                    drawRect(colors.getValue(colorId), topLeft, Size(grid.cell, grid.cell))
                    if (selectedColor != null && selectedColor != colorId) {
                        drawRect(Color.White.copy(alpha = 0.7f), topLeft, Size(grid.cell, grid.cell))
                    }
                    if (pattern.completed[index] != 0.toByte()) {
                        drawLine(Color.Black, topLeft + Offset(grid.cell * 0.2f, grid.cell * 0.2f),
                            topLeft + Offset(grid.cell * 0.8f, grid.cell * 0.8f), max(1f, grid.cell * 0.08f))
                        drawLine(Color.Black, topLeft + Offset(grid.cell * 0.8f, grid.cell * 0.2f),
                            topLeft + Offset(grid.cell * 0.2f, grid.cell * 0.8f), max(1f, grid.cell * 0.08f))
                    }
                    drawRect(Color.DarkGray, topLeft, Size(grid.cell, grid.cell),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f))
                }
            }
        }
    }
}
