package dev.pixelstitch.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PatternCreationTest {
    private val threads =
        listOf(
            PaletteColor(0, "White", 0xffffffff.toInt(), 'A'),
            PaletteColor(1, "Black", 0xff000000.toInt(), 'B'),
            PaletteColor(2, "Red", 0xffff0000.toInt(), 'C'),
        )

    @Test
    fun blankPatternUsesRequestedDimensionsAndDefaultStitches() {
        val pattern = blankPattern(3, 2, "Blank")
        assertEquals(3, pattern.width)
        assertEquals(2, pattern.height)
        assertEquals("Blank", pattern.palette.single().name)
        assertArrayEquals(ByteArray(6), pattern.stitches)
        assertArrayEquals(ByteArray(6), pattern.completed)
    }

    @Test
    fun rejectsInvalidDimensionsAndColorCounts() {
        assertThrows(IllegalArgumentException::class.java) { blankPattern(0, 3, "Blank") }
        assertThrows(IllegalArgumentException::class.java) { blankPattern(257, 3, "Blank") }
        assertThrows(IllegalArgumentException::class.java) {
            convertPixels(1, 1, intArrayOf(-1), threads, 4)
        }
        assertThrows(IllegalArgumentException::class.java) {
            convertPixels(2, 1, intArrayOf(-1), threads, 1)
        }
    }

    @Test
    fun conversionUsesOnlySelectedThreadsAndPreservesDimensions() {
        val pixels = intArrayOf(0xffff0000.toInt(), 0xff000000.toInt(), 0xffffffff.toInt(), 0xffff0000.toInt())
        val pattern = convertPixels(2, 2, pixels, threads, 3)
        assertEquals(2, pattern.width)
        assertEquals(2, pattern.height)
        assertArrayEquals(byteArrayOf(2, 1, 0, 2), pattern.stitches)
        assertEquals(listOf(0, 1, 2), pattern.palette.map { it.id })
        assertArrayEquals(ByteArray(4), pattern.completed)

        val limited = convertPixels(2, 2, pixels, threads.filter { it.id != 2 }, 2)
        assertEquals(setOf(0, 1), limited.palette.map { it.id }.toSet())
        assertEquals(1, limited.stitches[0].toInt())
    }

    @Test
    fun conversionReducesColorsAndCompositesTransparencyOnWhite() {
        val pixels = intArrayOf(0x00000000, 0xffffffff.toInt(), 0xffff0000.toInt())
        val pattern = convertPixels(3, 1, pixels, threads, 1)
        assertEquals(listOf(0), pattern.palette.map { it.id })
        assertArrayEquals(byteArrayOf(0, 0, 0), pattern.stitches)

        val transparent = convertPixels(1, 1, intArrayOf(0x00000000), threads, 3)
        assertEquals(0, transparent.stitches.single().toInt())
    }
}
