package dev.pixelstitch

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

internal data class GridGeometry(val cell: Float, val origin: Offset)

internal fun geometry(size: IntSize, width: Int, height: Int, zoom: Float, pan: Offset): GridGeometry {
    val cell = min(size.width.toFloat() / width, size.height.toFloat() / height) * zoom
    return GridGeometry(
        cell,
        Offset((size.width - width * cell) / 2f, (size.height - height * cell) / 2f) + pan,
    )
}

internal fun clampPan(size: IntSize, width: Int, height: Int, zoom: Float, pan: Offset): Offset {
    val cell = min(size.width.toFloat() / width, size.height.toFloat() / height) * zoom
    val maxX = max(0f, (width * cell - size.width) / 2f)
    val maxY = max(0f, (height * cell - size.height) / 2f)
    return Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
}

internal fun stitchIndex(
    size: IntSize,
    width: Int,
    height: Int,
    zoom: Float,
    pan: Offset,
    tap: Offset,
): Int? {
    if (size.width <= 0 || size.height <= 0) return null
    val grid = geometry(size, width, height, zoom, pan)
    val x = floor((tap.x - grid.origin.x) / grid.cell).toInt()
    val y = floor((tap.y - grid.origin.y) / grid.cell).toInt()
    return if (x in 0 until width && y in 0 until height) y * width + x else null
}
