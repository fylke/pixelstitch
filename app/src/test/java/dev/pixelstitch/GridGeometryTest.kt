package dev.pixelstitch

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GridGeometryTest {
    @Test
    fun mapsCellsAndRejectsTouchesOutsideCenteredGrid() {
        val size = IntSize(200, 300)
        assertEquals(0, stitchIndex(size, 4, 4, 1f, Offset.Zero, Offset(1f, 51f)))
        assertEquals(15, stitchIndex(size, 4, 4, 1f, Offset.Zero, Offset(199f, 249f)))
        assertNull(stitchIndex(size, 4, 4, 1f, Offset.Zero, Offset(20f, 49f)))
        assertNull(stitchIndex(size, 4, 4, 1f, Offset.Zero, Offset(200f, 100f)))
        assertNull(stitchIndex(IntSize.Zero, 4, 4, 1f, Offset.Zero, Offset.Zero))
    }

    @Test
    fun mapsTouchesAfterZoomAndPan() {
        val size = IntSize(200, 200)
        assertEquals(5, stitchIndex(size, 4, 4, 2f, Offset.Zero, Offset(20f, 50f)))
        assertEquals(4, stitchIndex(size, 4, 4, 2f, Offset(50f, 0f), Offset(20f, 50f)))
        assertEquals(Offset(100f, -100f), clampPan(size, 4, 4, 2f, Offset(200f, -200f)))
        val unzoomedPan = clampPan(size, 4, 4, 1f, Offset(20f, -20f))
        assertEquals(0f, unzoomedPan.x, 0f)
        assertEquals(0f, unzoomedPan.y, 0f)
    }
}
