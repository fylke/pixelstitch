package dev.pixelstitch

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import dev.pixelstitch.data.Pattern
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

enum class FabricUnit(
    val inchesPerUnit: Double,
) {
    INCHES(1.0),
    CENTIMETERS(1.0 / 2.54),
}

data class FabricMeasurement(
    val width: Double,
    val height: Double,
    val unit: FabricUnit,
)

fun calculateFabricSize(
    stitchWidth: Int,
    stitchHeight: Int,
    fabricCount: Double,
    seamAllowance: Double,
    unit: FabricUnit,
): FabricMeasurement {
    require(stitchWidth > 0 && stitchHeight > 0) { "Pattern dimensions must be positive" }
    require(fabricCount > 0.0) { "Fabric count must be positive" }
    require(seamAllowance >= 0.0) { "Seam allowance cannot be negative" }

    val widthInInches = stitchWidth / fabricCount + seamAllowance * 2.0
    val heightInInches = stitchHeight / fabricCount + seamAllowance * 2.0
    val factor = if (unit == FabricUnit.CENTIMETERS) 2.54 else 1.0
    return FabricMeasurement(widthInInches * factor, heightInInches * factor, unit)
}

object PatternExporter {
    fun shareImage(
        context: Context,
        projectName: String,
        pattern: Pattern,
    ) {
        val safeName = projectName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "pattern" }
        val cellSize = minOf(12, maxOf(1, 2048 / max(pattern.width, pattern.height)))
        val bitmap =
            Bitmap.createBitmap(
                max(1, pattern.width * cellSize),
                max(1, pattern.height * cellSize),
                Bitmap.Config.ARGB_8888,
            )
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val colors = pattern.palette.associate { it.id to it.argb }
        for (y in 0 until pattern.height) {
            for (x in 0 until pattern.width) {
                val index = y * pattern.width + x
                val colorId = pattern.stitches[index].toInt() and 0xffff
                paint.color = colors.getValue(colorId)
                canvas.drawRect(
                    (x * cellSize).toFloat(),
                    (y * cellSize).toFloat(),
                    ((x + 1) * cellSize).toFloat(),
                    ((y + 1) * cellSize).toFloat(),
                    paint,
                )
                if (cellSize >= 4) {
                    paint.style = Paint.Style.STROKE
                    paint.color = Color.LTGRAY
                    paint.strokeWidth = 1f
                    canvas.drawRect(
                        (x * cellSize).toFloat(),
                        (y * cellSize).toFloat(),
                        ((x + 1) * cellSize).toFloat(),
                        ((y + 1) * cellSize).toFloat(),
                        paint,
                    )
                    paint.style = Paint.Style.FILL
                }
                if (cellSize >= 6 && pattern.completed[index] != 0.toByte()) {
                    paint.color = Color.BLACK
                    val left = x * cellSize.toFloat()
                    val top = y * cellSize.toFloat()
                    canvas.drawLine(left + 3f, top + 3f, left + cellSize - 3f, top + cellSize - 3f, paint)
                    canvas.drawLine(left + cellSize - 3f, top + 3f, left + 3f, top + cellSize - 3f, paint)
                }
            }
        }

        val file = File(context.cacheDir, "$safeName.png")
        FileOutputStream(file).use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
        shareFile(context, file, "image/png", "$safeName.png")
    }

    fun sharePdf(
        context: Context,
        projectName: String,
        pattern: Pattern,
    ) {
        val safeName = projectName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "pattern" }
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.BLACK
        paint.textSize = 18f
        page.canvas.drawText(projectName, 36f, 36f, paint)

        val gridLeft = 36f
        val gridTop = 54f
        val availableWidth = 523f
        val availableHeight = 742f
        val cell = minOf(availableWidth / pattern.width, availableHeight / pattern.height)
        val colors = pattern.palette.associate { it.id to it.argb }
        paint.strokeWidth = 1f
        for (y in 0 until pattern.height) {
            for (x in 0 until pattern.width) {
                val index = y * pattern.width + x
                val colorId = pattern.stitches[index].toInt() and 0xffff
                paint.style = Paint.Style.FILL
                paint.color = colors.getValue(colorId)
                val left = gridLeft + x * cell
                val top = gridTop + y * cell
                page.canvas.drawRect(left, top, left + cell, top + cell, paint)
                if (cell >= 4f) {
                    paint.style = Paint.Style.STROKE
                    paint.color = Color.LTGRAY
                    page.canvas.drawRect(left, top, left + cell, top + cell, paint)
                }
            }
        }
        document.finishPage(page)
        val file = File(context.cacheDir, "$safeName.pdf")
        FileOutputStream(file).use(document::writeTo)
        document.close()
        shareFile(context, file, "application/pdf", "$safeName.pdf")
    }

    private fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        name: String,
    ) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
