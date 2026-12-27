package dev.pixelstitch.data

internal const val MAX_PATTERN_DIMENSION = 256
internal const val MAX_CONVERSION_COLORS = 16
private const val CHANNEL_MASK = 0xff
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private val blankColor = 0xffeeeeee.toInt()

internal fun blankPattern(
    width: Int,
    height: Int,
    threadName: String,
): Pattern {
    requireValidDimensions(width, height)
    return Pattern(
        width = width,
        height = height,
        palette = listOf(PaletteColor(0, threadName, blankColor, 'A')),
        stitches = ByteArray(width * height),
        completed = ByteArray(width * height),
    )
}

internal fun requireValidDimensions(
    width: Int,
    height: Int,
) {
    require(width in 1..MAX_PATTERN_DIMENSION && height in 1..MAX_PATTERN_DIMENSION) {
        "Pattern dimensions out of range"
    }
}

internal fun convertPixels(
    width: Int,
    height: Int,
    pixels: IntArray,
    threads: List<PaletteColor>,
    maxColors: Int,
): Pattern {
    requireValidDimensions(width, height)
    require(pixels.size == width * height) { "Pixel count does not match pattern dimensions" }
    require(threads.isNotEmpty() && threads.size <= MAX_CONVERSION_COLORS) { "Invalid thread selection" }
    require(maxColors in 1..threads.size) { "Invalid color count" }
    require(threads.map { it.id }.distinct().size == threads.size && threads.all { it.id in 0..CHANNEL_MASK }) {
        "Invalid thread IDs"
    }

    val opaquePixels = IntArray(pixels.size) { compositeOnWhite(pixels[it]) }
    val frequency = IntArray(threads.size)
    opaquePixels.forEach { pixel -> frequency[nearestThread(pixel, threads)]++ }
    val chosen =
        threads.indices
            .filter { frequency[it] > 0 }
            .sortedWith(compareByDescending<Int> { frequency[it] }.thenBy { it })
            .take(maxColors)
            .map { threads[it] }
    val stitches =
        ByteArray(pixels.size) { index ->
            chosen[nearestThread(opaquePixels[index], chosen)].id.toByte()
        }
    return Pattern(width, height, chosen.sortedBy { it.id }, stitches, ByteArray(stitches.size))
}

private fun nearestThread(
    pixel: Int,
    threads: List<PaletteColor>,
): Int {
    var closest = 0
    var bestDistance = Int.MAX_VALUE
    threads.forEachIndexed { index, thread ->
        val red = ((pixel shr RED_SHIFT) and CHANNEL_MASK) - ((thread.argb shr RED_SHIFT) and CHANNEL_MASK)
        val green = ((pixel shr GREEN_SHIFT) and CHANNEL_MASK) - ((thread.argb shr GREEN_SHIFT) and CHANNEL_MASK)
        val blue = (pixel and CHANNEL_MASK) - (thread.argb and CHANNEL_MASK)
        val distance = red * red + green * green + blue * blue
        if (distance < bestDistance) {
            closest = index
            bestDistance = distance
        }
    }
    return closest
}

private fun compositeOnWhite(pixel: Int): Int {
    val alpha = pixel ushr ALPHA_SHIFT

    fun channel(shift: Int): Int =
        (
            ((pixel ushr shift) and CHANNEL_MASK) * alpha +
                CHANNEL_MASK * (CHANNEL_MASK - alpha) + CHANNEL_MASK / 2
        ) / CHANNEL_MASK
    return (CHANNEL_MASK shl ALPHA_SHIFT) or
        (channel(RED_SHIFT) shl RED_SHIFT) or (channel(GREEN_SHIFT) shl GREEN_SHIFT) or channel(0)
}
