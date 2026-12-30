package com.mynotes.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Exact visual palette preserved and refined from the original notes.html.
 */
data class AppPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val danger: Color,
    val card: Color,
    val cardLine: Color,
    val glow: Color,
    val noteColors: Map<String, Color>
)

val DarkGrayPalette = AppPalette(
    isDark = true,
    bg = Color(0xFF13161A),
    surface = Color(0xFF1A1E23),
    surface2 = Color(0xFF20252B),
    line = Color(0xFF2A2F35),
    ink = Color(0xFFECEFF1),
    muted = Color(0xFF9AA2A9),
    accent = Color(0xFF45BFC0),
    danger = Color(0xFFFF7B7B),
    card = Color(0xFF1E2227),
    cardLine = Color(0xFF2B3036),
    glow = Color(0x422EAAB4),
    noteColors = mapOf(
        "1" to Color(0xFF5C2B29),
        "2" to Color(0xFF5B3A1C),
        "3" to Color(0xFF544A1B),
        "4" to Color(0xFF24472C),
        "5" to Color(0xFF1C4A49),
        "6" to Color(0xFF243C5E),
        "7" to Color(0xFF43285D),
        "8" to Color(0xFF5C2A45)
    )
)

val DarkBlackPalette = DarkGrayPalette.copy(
    bg = Color(0xFF000000),
    surface = Color(0xFF0C0D0F),
    surface2 = Color(0xFF121417),
    line = Color(0xFF1F2328),
    card = Color(0xFF111315),
    cardLine = Color(0xFF23272C),
    glow = Color(0x1F2EAAB4)
)

val LightPaperPalette = AppPalette(
    isDark = false,
    bg = Color(0xFFF6F4EE),
    surface = Color(0xFFFFFDF9),
    surface2 = Color(0xFFFFFFFF),
    line = Color(0xFFE0DCD2),
    ink = Color(0xFF1D2024),
    muted = Color(0xFF666C73),
    accent = Color(0xFF15868C),
    danger = Color(0xFFD63A3A),
    card = Color(0xFFECE9E1),
    cardLine = Color(0xFFDCD8CD),
    glow = Color(0x1A15868C),
    noteColors = mapOf(
        "1" to Color(0xFFF5CFCB),
        "2" to Color(0xFFF8DCBF),
        "3" to Color(0xFFF5EAB4),
        "4" to Color(0xFFD2EBCF),
        "5" to Color(0xFFC5EAE7),
        "6" to Color(0xFFCDDFF7),
        "7" to Color(0xFFE2D2F3),
        "8" to Color(0xFFF5CFE2)
    )
)

val LightWhitePalette = LightPaperPalette.copy(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F6F7),
    surface2 = Color(0xFFFFFFFF),
    line = Color(0xFFE3E6E8),
    card = Color(0xFFF1F3F4),
    cardLine = Color(0xFFE1E4E6),
    glow = Color(0x0F15868C)
)

data class EditorBackgroundPreset(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val isDark: Boolean,
    val colors: List<Color>,
    val pattern: String = "none" // none | stars | dots | waves | paper | grid
)

val EDITOR_BACKGROUNDS = listOf(
    EditorBackgroundPreset("night", "ليل", "Night", true, listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))),
    EditorBackgroundPreset("dusk", "غروب", "Dusk", true, listOf(Color(0xFF1A1033), Color(0xFF4A1D5C), Color(0xFFB34A6A))),
    EditorBackgroundPreset("sea", "بحر", "Sea", true, listOf(Color(0xFF052A35), Color(0xFF0A5F6B), Color(0xFF12877F))),
    EditorBackgroundPreset("forest", "غابة", "Forest", true, listOf(Color(0xFF0B2B1E), Color(0xFF1B5236), Color(0xFF2F7048))),
    EditorBackgroundPreset("stars", "نجوم", "Stars", true, listOf(Color(0xFF070B1A), Color(0xFF12183A)), pattern = "stars"),
    EditorBackgroundPreset("dots", "نقاط", "Dots", true, listOf(Color(0xFF14181D), Color(0xFF14181D)), pattern = "dots"),
    EditorBackgroundPreset("waves", "أمواج", "Waves", true, listOf(Color(0xFF0C3A46), Color(0xFF0C3A46)), pattern = "waves"),
    EditorBackgroundPreset("dawn", "فجر", "Dawn", false, listOf(Color(0xFFFFF1D6), Color(0xFFFFD6A5), Color(0xFFFFB4A2))),
    EditorBackgroundPreset("sky", "سماء", "Sky", false, listOf(Color(0xFFE0F2FF), Color(0xFFB6DCFF), Color(0xFFA5C8FF))),
    EditorBackgroundPreset("mint", "نعناع", "Mint", false, listOf(Color(0xFFE8FFF3), Color(0xFFBFEED6))),
    EditorBackgroundPreset("rose", "ورد", "Rose", false, listOf(Color(0xFFFFF0F5), Color(0xFFFFCFE0))),
    EditorBackgroundPreset("paper", "ورق", "Paper", false, listOf(Color(0xFFFFFAF0), Color(0xFFF6EFDC)), pattern = "paper"),
    EditorBackgroundPreset("grid", "شبكة", "Grid", false, listOf(Color(0xFFF6F8FA), Color(0xFFF6F8FA)), pattern = "grid")
)

fun editorBgById(id: String): EditorBackgroundPreset? = EDITOR_BACKGROUNDS.find { it.id == id }

fun EditorBackgroundPreset.toBrush(): Brush = Brush.linearGradient(colors)
