package dev.pixelstitch.integration

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.pixelstitch.PatternGrid
import dev.pixelstitch.data.PaletteColor
import dev.pixelstitch.data.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PatternGridTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tappingGridSelectsTheExpectedStitch() {
        var selected = -1
        val pattern = pattern(4)
        compose.setContent {
            PatternGrid(pattern, null, true, { selected = it }, Modifier.size(200.dp))
        }
        val grid = compose.onNodeWithContentDescription("Pattern grid. Use the controls below to select a stitch.")
        grid.performTouchInput {
            click(Offset(width * 0.125f, height * 0.125f))
        }
        compose.runOnIdle { assertEquals(0, selected) }
        grid.performTouchInput {
            click(Offset(width * 0.875f, height * 0.875f))
        }
        compose.runOnIdle { assertEquals(15, selected) }
    }

    @Test
    fun zoomAndPanKeepStitchSelectionAligned() {
        var selected = -1
        val pattern = pattern(4)
        compose.setContent {
            PatternGrid(pattern, null, true, { selected = it }, Modifier.size(200.dp))
        }
        val grid = compose.onNodeWithContentDescription("Pattern grid. Use the controls below to select a stitch.")
        grid.performTouchInput {
            down(0, Offset(width * 0.4f, height * 0.5f))
            down(1, Offset(width * 0.6f, height * 0.5f))
            moveTo(0, Offset(width * 0.3f, height * 0.5f))
            moveTo(1, Offset(width * 0.7f, height * 0.5f))
            up(0)
            up(1)
        }
        grid.performTouchInput { click(Offset(width * 0.1f, height * 0.25f)) }
        compose.runOnIdle { assertEquals(5, selected) }
        grid.performTouchInput {
            down(Offset(width * 0.3f, height * 0.5f))
            moveTo(Offset(width * 0.55f, height * 0.5f))
            up()
        }
        grid.performTouchInput { click(Offset(width * 0.1f, height * 0.25f)) }
        compose.runOnIdle { assertEquals(4, selected) }
    }

    @Test
    fun largePatternOverviewRendersItsColorsAndProgress() {
        val pattern = pattern(1000)
        pattern.stitches[0] = 1
        for (y in 490..510) {
            for (x in 490..510) pattern.completed[y * 1000 + x] = 1
        }
        compose.setContent {
            PatternGrid(pattern, null, true, {}, Modifier.size(200.dp))
        }
        val pixels =
            compose
                .onNodeWithContentDescription(
                    "Pattern grid. Use the controls below to select a stitch.",
                ).captureToImage()
                .toPixelMap()
        assertEquals(Color.Black, pixels[pixels.width / 2, pixels.height / 2])
        assertEquals(Color.Red, pixels[pixels.width / 4, pixels.height / 4])
    }

    @Test
    fun selectedColorIsHighlighted() {
        val pattern = pattern(4)
        pattern.stitches[0] = 1
        compose.setContent {
            PatternGrid(pattern, 1, true, {}, Modifier.size(200.dp))
        }
        val pixels =
            compose
                .onNodeWithContentDescription(
                    "Pattern grid. Use the controls below to select a stitch.",
                ).captureToImage()
                .toPixelMap()
        val highlighted = pixels[pixels.width / 8, pixels.height / 8]
        val faded = pixels[pixels.width * 3 / 8, pixels.height / 8]
        assertEquals(Color.Blue, highlighted)
        assertTrue(faded.red > 0.9f && faded.green > 0.6f && faded.blue > 0.6f)
    }

    private fun pattern(size: Int): Pattern =
        Pattern(
            size,
            size,
            listOf(PaletteColor(0, "Red", android.graphics.Color.RED), PaletteColor(1, "Blue", android.graphics.Color.BLUE)),
            ShortArray(size * size),
            ByteArray(size * size),
        )
}
