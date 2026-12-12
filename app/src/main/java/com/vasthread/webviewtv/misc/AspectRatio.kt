package com.vasthread.webviewtv.misc

/**
 * Immutable video aspect ratio that replaces Apache Commons `Fraction`
 * and safely handles zero-sized containers before layout completes.
 */
data class AspectRatio(val width: Int, val height: Int) {

    init {
        require(width > 0 && height > 0) { "AspectRatio dimensions must be positive: $width x $height" }
    }

    /**
     * Computes the largest `(width, height)` that fits inside [containerWidth] x [containerHeight]
     * while preserving this aspect ratio. Returns `(containerWidth, containerHeight)` when either
     * container dimension is non-positive.
     */
    fun fitWithin(containerWidth: Int, containerHeight: Int): Pair<Int, Int> {
        if (containerWidth <= 0 || containerHeight <= 0) {
            return containerWidth to containerHeight
        }
        val lhs = containerWidth.toLong() * height.toLong()
        val rhs = containerHeight.toLong() * width.toLong()
        return when {
            lhs == rhs -> containerWidth to containerHeight
            lhs > rhs -> ((containerHeight.toLong() * width) / height).toInt() to containerHeight
            else -> containerWidth to ((containerWidth.toLong() * height) / width).toInt()
        }
    }

    companion object {
        val RATIO_16_9 = AspectRatio(16, 9)
        val RATIO_4_3 = AspectRatio(4, 3)
    }
}
