package com.example.puzzle.lab4.model

enum class PaddingSide(val label: String) {
    LEFT("left"),
    TOP("top"),
    RIGHT("right"),
    BOTTOM("bottom")
}

data class FramePadding(
    val leftDp: Int = 0,
    val topDp: Int = 0,
    val rightDp: Int = 0,
    val bottomDp: Int = 0
) {
    fun value(side: PaddingSide): Int = when (side) {
        PaddingSide.LEFT -> leftDp
        PaddingSide.TOP -> topDp
        PaddingSide.RIGHT -> rightDp
        PaddingSide.BOTTOM -> bottomDp
    }

    fun withValue(side: PaddingSide, valueDp: Int): FramePadding = when (side) {
        PaddingSide.LEFT -> copy(leftDp = valueDp)
        PaddingSide.TOP -> copy(topDp = valueDp)
        PaddingSide.RIGHT -> copy(rightDp = valueDp)
        PaddingSide.BOTTOM -> copy(bottomDp = valueDp)
    }
}

data class FrameSettings(
    val heightDp: Int = 64,
    val padding: FramePadding = FramePadding(),
    val hasShadow: Boolean = false,
    val cornerRadiusDp: Int = 0
) {
    companion object {
        val CORNER_RADIUS_OPTIONS = listOf(0, 10, 20, 30)
    }
}
