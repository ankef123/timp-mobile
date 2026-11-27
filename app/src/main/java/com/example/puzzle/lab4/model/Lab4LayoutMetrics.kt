package com.example.puzzle.lab4.model

data class Lab4LayoutMetrics(
    val layoutEpoch: Long,
    val labelCount: Int,
    val padding: FramePadding,
    val selectedPaddingSide: PaddingSide,
    val frameContentWidthPx: Int,
    val maxFrameHeightDp: Int,
    val requiredCurrentHeightDp: Int,
    val requiredNextHeightDp: Int,
    val requiredAfterPaddingIncreaseDp: Int,
    val requiredAfterPaddingDecreaseDp: Int
)
