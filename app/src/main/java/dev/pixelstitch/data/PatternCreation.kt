package dev.pixelstitch.data

internal const val MAX_PATTERN_DIMENSION = 1024
internal const val MAX_PALETTE_COLOR_ID = 0xffff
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
        palette = listOf(PaletteColor(0, threadName, blankColor, "A")),
        stitches = ShortArray(width * height),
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
    maxColors: Int?,
): Pattern {
    requireValidDimensions(width, height)
    require(pixels.size == width * height) { "Pixel count does not match pattern dimensions" }
    require(threads.isNotEmpty()) { "No thread colors are available" }
    require(maxColors == null || maxColors in 1..threads.size) { "Invalid color count" }
    require(
        threads.map { it.id }.distinct().size == threads.size &&
            threads.all { it.id in 0..MAX_PALETTE_COLOR_ID },
    ) {
        "Invalid thread IDs"
    }

    val matcher = ThreadMatcher(threads)
    val frequency = mutableMapOf<Int, Int>()
    val matchedIds = IntArray(pixels.size)
    pixels.forEachIndexed { index, pixel ->
        val threadId = matcher.closest(compositeOnWhite(pixel)).id
        matchedIds[index] = threadId
        frequency[threadId] = (frequency[threadId] ?: 0) + 1
    }
    val usedThreads = threads.filter { it.id in frequency }
    val chosen =
        if (maxColors == null || maxColors >= usedThreads.size) {
            usedThreads
        } else {
            usedThreads
                .sortedWith(compareByDescending<PaletteColor> { frequency.getValue(it.id) }.thenBy { it.id })
                .take(maxColors)
        }
    val chosenMatcher = if (chosen.size == usedThreads.size) null else ThreadMatcher(chosen)
    val stitches =
        ShortArray(pixels.size) { index ->
            val id = chosenMatcher?.closest(compositeOnWhite(pixels[index]))?.id ?: matchedIds[index]
            id.toShort()
        }
    return Pattern(width, height, chosen.sortedBy { it.id }, stitches, ByteArray(stitches.size))
}

private class ThreadMatcher(
    threads: List<PaletteColor>,
) {
    private val root = build(threads.map(::ColorPoint), 0)

    fun closest(pixel: Int): PaletteColor {
        val result = Match()
        search(
            root,
            (pixel shr RED_SHIFT) and CHANNEL_MASK,
            (pixel shr GREEN_SHIFT) and CHANNEL_MASK,
            pixel and CHANNEL_MASK,
            result,
        )
        return checkNotNull(result.color)
    }

    private fun build(
        points: List<ColorPoint>,
        depth: Int,
    ): Node? {
        if (points.isEmpty()) return null
        val axis = depth % 3
        val sorted = points.sortedBy { it.coordinate(axis) }
        val middle = sorted.size / 2
        return Node(
            sorted[middle],
            axis,
            build(sorted.subList(0, middle), depth + 1),
            build(sorted.subList(middle + 1, sorted.size), depth + 1),
        )
    }

    private fun search(
        node: Node?,
        red: Int,
        green: Int,
        blue: Int,
        best: Match,
    ) {
        if (node == null) return
        val point = node.point
        val redDelta = red - point.red
        val greenDelta = green - point.green
        val blueDelta = blue - point.blue
        val distance = redDelta * redDelta + greenDelta * greenDelta + blueDelta * blueDelta
        if (distance < best.distance || (distance == best.distance && point.thread.id < checkNotNull(best.color).id)) {
            best.color = point.thread
            best.distance = distance
        }
        val delta =
            when (node.axis) {
                0 -> redDelta
                1 -> greenDelta
                else -> blueDelta
            }
        val near = if (delta < 0) node.left else node.right
        val far = if (delta < 0) node.right else node.left
        search(near, red, green, blue, best)
        if (delta * delta <= best.distance) search(far, red, green, blue, best)
    }

    private data class ColorPoint(
        val thread: PaletteColor,
        val red: Int = (thread.argb shr RED_SHIFT) and CHANNEL_MASK,
        val green: Int = (thread.argb shr GREEN_SHIFT) and CHANNEL_MASK,
        val blue: Int = thread.argb and CHANNEL_MASK,
    ) {
        fun coordinate(axis: Int) =
            when (axis) {
                0 -> red
                1 -> green
                else -> blue
            }
    }

    private data class Node(
        val point: ColorPoint,
        val axis: Int,
        val left: Node?,
        val right: Node?,
    )

    private data class Match(
        var color: PaletteColor? = null,
        var distance: Int = Int.MAX_VALUE,
    )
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
