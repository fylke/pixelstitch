package dev.pixelstitch.integration

import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.pixelstitch.ImageConversionRequest
import dev.pixelstitch.createImagePattern
import dev.pixelstitch.data.PaletteColor
import dev.pixelstitch.data.ProjectRepository
import dev.pixelstitch.data.loadDmcThreads
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PatternCreationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "creation-${UUID.randomUUID()}.db"
    private val threads =
        listOf(
            PaletteColor(0, "White", 0xffffffff.toInt(), "A"),
            PaletteColor(1, "Black", 0xff000000.toInt(), "B"),
            PaletteColor(2, "Red", 0xffff0000.toInt(), "C"),
        )

    @After
    fun cleanUp() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun dmcCatalogContainsUniqueCodesAcrossTheCompletePalette() {
        val catalog = loadDmcThreads(context)
        assertEquals(489, catalog.size)
        assertEquals(489, catalog.map { it.symbol }.distinct().size)
    }

    @Test
    fun pngConversionPersistsThePreviewExactly() {
        withImage(Bitmap.CompressFormat.PNG, intArrayOf(0xffff0000.toInt(), 0xff000000.toInt())) { uri ->
            val preview = createImagePattern(context, uri, ImageConversionRequest(2, 1, threads, 2))
            assertArrayEquals(shortArrayOf(2, 1), preview.stitches)
            val project =
                ProjectRepository(context, databaseName).use { repository ->
                    repository.create("Image pattern", preview)
                }
            ProjectRepository(context, databaseName).use { repository ->
                val saved = repository.loadPattern(project.id)
                assertEquals(preview.width, saved.width)
                assertEquals(preview.height, saved.height)
                assertEquals(preview.palette, saved.palette)
                assertArrayEquals(preview.stitches, saved.stitches)
                assertArrayEquals(preview.completed, saved.completed)
            }
        }
    }

    @Test
    fun jpegIsResizedAndConvertedToSelectedThreads() {
        withImage(Bitmap.CompressFormat.JPEG, intArrayOf(0xffff0000.toInt(), 0xffff0000.toInt())) { uri ->
            val preview = createImagePattern(context, uri, ImageConversionRequest(4, 3, threads, 1))
            assertEquals(4, preview.width)
            assertEquals(3, preview.height)
            assertEquals(listOf(2), preview.palette.map { it.id })
            assertTrue(preview.stitches.all { it.toInt() == 2 })
        }
    }

    @Test
    fun converts320By200BitmapToSamePatternDimensions() {
        val file = File.createTempFile("large-creation-image-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(320, 200, Bitmap.Config.ARGB_8888)
        try {
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    bitmap.setPixel(x, y, if (x < 160) 0xffff0000.toInt() else 0xff000000.toInt())
                }
            }
            file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            val pattern =
                createImagePattern(
                    context,
                    Uri.fromFile(file),
                    ImageConversionRequest(320, 200, threads, null),
                )
            assertEquals(320, pattern.width)
            assertEquals(200, pattern.height)
            assertEquals(64_000, pattern.stitches.size)
        } finally {
            bitmap.recycle()
            file.delete()
        }
    }

    @Test
    fun jpegOrientationIsAppliedBeforeConversion() {
        val file = File.createTempFile("oriented-image-", ".jpg", context.cacheDir)
        val bitmap =
            Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).apply {
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        setPixel(x, y, if (x < width / 2) 0xffff0000.toInt() else 0xff000000.toInt())
                    }
                }
            }
        try {
            file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)) }
            ExifInterface(file.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            val preview = createImagePattern(context, Uri.fromFile(file), ImageConversionRequest(1, 2, threads, 2))
            assertArrayEquals(shortArrayOf(2, 1), preview.stitches)
        } finally {
            bitmap.recycle()
            file.delete()
        }
    }

    @Test
    fun corruptImagesAreRejected() {
        val file = File.createTempFile("invalid-image-", ".png", context.cacheDir)
        try {
            file.writeText("not an image")
            assertThrows(IOException::class.java) {
                createImagePattern(context, Uri.fromFile(file), ImageConversionRequest(2, 2, threads, 2))
            }
        } finally {
            file.delete()
        }
    }

    private fun withImage(
        format: Bitmap.CompressFormat,
        pixels: IntArray,
        block: (Uri) -> Unit,
    ) {
        val file = File.createTempFile("creation-image-", ".image", context.cacheDir)
        val bitmap = Bitmap.createBitmap(pixels, 2, 1, Bitmap.Config.ARGB_8888)
        try {
            file.outputStream().use { assertTrue(bitmap.compress(format, 100, it)) }
            block(Uri.fromFile(file))
        } finally {
            bitmap.recycle()
            file.delete()
        }
    }
}
