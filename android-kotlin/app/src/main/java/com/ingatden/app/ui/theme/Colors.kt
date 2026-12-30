package com.ingatden.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Colour tokens copied from Dompet DEN. Habit colours are in data/Model.kt. */
data class AppColors(
    val ink: Color,
    val muted: Color,
    val actionInk: Color,
    val green: Color,
    val greenDark: Color,
    val greenPale: Color,
    val line: Color,
    val surface: Color,
    val red: Color,
    val body: Color,
    val surface2: Color,
    val surface3: Color,
    val surfaceRaised: Color,
    val lineSoft: Color,
    val field: Color,
    val fieldLine: Color,
    val text2: Color,
    val text3: Color,
    val tintTrack: Color,
)

val LightColors = AppColors(
    ink = Color(0xFF202B25),
    muted = Color(0xFF68716A),
    actionInk = Color(0xFFFFFFFF),
    green = Color(0xFF277451),
    greenDark = Color(0xFF1D5E41),
    greenPale = Color(0xFFE8F2EB),
    line = Color(0xFFE9ECE7),
    surface = Color(0xFFFFFFFF),
    red = Color(0xFFA8443D),
    body = Color(0xFFF6F7F4),
    surface2 = Color(0xFFF6F8F5),
    surface3 = Color(0xFFF1F4F1),
    surfaceRaised = Color(0xFFF4F4F2),
    lineSoft = Color(0xFFF0F1EF),
    field = Color(0xFFFFFFFF),
    // 3:1 on white and on the page: the edge is what shows where a field is.
    fieldLine = Color(0xFF868F88),
    text2 = Color(0xFF59645D),
    text3 = Color(0xFF68716A),
    tintTrack = Color(0xFFF0F2EF),
)

val DarkColors = AppColors(
    ink = Color(0xFFE7ECE8),
    muted = Color(0xFFA3AEA6),
    actionInk = Color(0xFF10261A),
    green = Color(0xFF63C08D),
    greenDark = Color(0xFF7ED0A2),
    greenPale = Color(0xFF1B3A29),
    line = Color(0xFF2A352E),
    surface = Color(0xFF1A221D),
    red = Color(0xFFE8918A),
    body = Color(0xFF121914),
    surface2 = Color(0xFF1E2721),
    surface3 = Color(0xFF222C25),
    surfaceRaised = Color(0xFF222C25),
    lineSoft = Color(0xFF263029),
    field = Color(0xFF1E2721),
    fieldLine = Color(0xFF6B7871),
    text2 = Color(0xFFB3BDB5),
    text3 = Color(0xFFA3AEA6),
    tintTrack = Color(0xFF232D26),
)
