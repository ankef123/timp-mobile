package com.example.battleship.ui.theme

import androidx.compose.ui.graphics.Color

data class BattleColors(
    val primary: Color,
    val water: Color,
    val grid: Color,
    val ship: Color,
    val miss: Color,
    val hit: Color,
    val sunk: Color,
    val victory: Color,
    val record: Color
)

val DarkBattleColors = BattleColors(
    primary = Color(0xFF20D9CF),
    water = Color(0xFF123B50),
    grid = Color(0xFF28546A),
    ship = Color(0xFFA2B8C6),
    miss = Color(0xFF69A9C6),
    hit = Color(0xFFFFAD42),
    sunk = Color(0xFFEF5350),
    victory = Color(0xFF4ADE80),
    record = Color(0xFFF5C96B)
)

val LightBattleColors = BattleColors(
    primary = Color(0xFF007F86),
    water = Color(0xFFCDE3EC),
    grid = Color(0xFF87ABB9),
    ship = Color(0xFF526D80),
    miss = Color(0xFF526C7B),
    hit = Color(0xFFD97706),
    sunk = Color(0xFFC62828),
    victory = Color(0xFF16803C),
    record = Color(0xFF9A6A12)
)
