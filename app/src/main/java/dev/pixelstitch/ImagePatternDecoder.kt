package dev.pixelstitch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dev.pixelstitch.data.PaletteColor
import dev.pixelstitch.data.Pattern
import dev.pixelstitch.data.convertPixels
import dev.pixelstitch.data.requireValidDimensions
import java.io.IOException
import java.io.InputStream

private const val MAX_DECODED_DIMENSION = 1024
private const val HALF_TURN = 180f
private const val QUARTER_TURN = 90f

internal data class ImageConversionRequest(
    val width: Int,
    val height: Int,
    val threads: List<PaletteColor>,
    val maxColors: Int?,
)

internal fun createImagePattern(
    context: Context,
    uri: Uri,
    request: ImageConversionRequest,
): Pattern {
    requireValidDimensions(request.width, request.height)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openImage(context, uri).use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Unsupported or corrupt image")

    val options = BitmapFactory.Options().apply { inSampleSize = 1 }
    while (maxOf(bounds.outWidth / options.inSampleSize, bounds.outHeight / options.inSampleSize) >
        MAX_DECODED_DIMENSION
    ) {
        options.inSampleSize *= 2
    }
    val bitmap =
        openImage(context, uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Unsupported or corrupt image")
    try {
        val oriented = orientImage(context, uri, bounds.outMimeType, bitmap)
        try {
            return convertBitmap(oriented, request)
        } finally {
            if (oriented !== bitmap) oriented.recycle()
        }
    } finally {
        bitmap.recycle()
    }
}

private fun convertBitmap(
    bitmap: Bitmap,
    request: ImageConversionRequest,
): Pattern {
    val scaled = Bitmap.createScaledBitmap(bitmap, request.width, request.height, true)
    try {
        val pixels = IntArray(request.width * request.height)
        scaled.getPixels(pixels, 0, request.width, 0, 0, request.width, request.height)
        return convertPixels(request.width, request.height, pixels, request.threads, request.maxColors)
    } finally {
        if (scaled !== bitmap) scaled.recycle()
    }
}

private fun orientImage(
    context: Context,
    uri: Uri,
    mimeType: String?,
    bitmap: Bitmap,
): Bitmap {
    val orientation =
        if (mimeType == "image/jpeg") {
            openImage(context, uri).use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } else {
            ExifInterface.ORIENTATION_NORMAL
        }
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(HALF_TURN)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
            matrix.setRotate(HALF_TURN)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(QUARTER_TURN)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(QUARTER_TURN)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-QUARTER_TURN)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-QUARTER_TURN)
        else -> Unit
    }
    return if (matrix.isIdentity) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

private fun openImage(
    context: Context,
    uri: Uri,
): InputStream = context.contentResolver.openInputStream(uri) ?: throw IOException("Image is unavailable")
