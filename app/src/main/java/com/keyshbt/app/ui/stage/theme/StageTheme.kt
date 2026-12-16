package com.keyshbt.app.ui.stage.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class StagePalette(
    val id: String,
    val label: String,
    val category: String,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val accent: Color,
    val accentSecondary: Color,
    val glow: Color,
    val isLegoStyle: Boolean = false,
    val isCrystalGemStyle: Boolean = false,
    val muteColor: Color = Color(0xFFFF1744),
    val soloColor: Color = Color(0xFFFFEA00),
    val armColor: Color = Color(0xFF00E676),
    val textPrimary: Color = Color.White,
    val textSecondary: Color = Color(0xFFCFD8DC)
)

object StageThemes {
    val presets: List<StagePalette> = listOf(
        StagePalette(
            id = "montage_motion",
            label = "Montage Motion",
            category = "Teclado / Workstation",
            background = Color(0xFF090D16),
            surface = Color(0xFF111827),
            surfaceAlt = Color(0xFF1B2436),
            accent = Color(0xFF00E5FF),
            accentSecondary = Color(0xFF2979FF),
            glow = Color(0xFF00E5FF)
        ),
        StagePalette(
            id = "nord_crimson",
            label = "Nord Stage Crimson",
            category = "Teclado de Palco",
            background = Color(0xFF120A0C),
            surface = Color(0xFF1D1014),
            surfaceAlt = Color(0xFF2B171D),
            accent = Color(0xFFFF2A55),
            accentSecondary = Color(0xFFFF8A65),
            glow = Color(0xFFFF2A55)
        ),
        StagePalette(
            id = "console_ssl",
            label = "Console SSL Studio",
            category = "Mesa de Som",
            background = Color(0xFF0B0E12),
            surface = Color(0xFF141920),
            surfaceAlt = Color(0xFF1F2733),
            accent = Color(0xFF4FC3F7),
            accentSecondary = Color(0xFF66BB6A),
            glow = Color(0xFF4FC3F7)
        ),
        StagePalette(
            id = "rack_gold",
            label = "Rack Module Gold",
            category = "Módulo de Som",
            background = Color(0xFF110E09),
            surface = Color(0xFF1B160F),
            surfaceAlt = Color(0xFF292116),
            accent = Color(0xFFFFC107),
            accentSecondary = Color(0xFFFF7043),
            glow = Color(0xFFFFC107)
        ),
        StagePalette(
            id = "steven_crystal_gem",
            label = "Steven Crystal Gem",
            category = "Cristal Gem • Beach City",
            background = Color(0xFF140A24),
            surface = Color(0xFF22113B),
            surfaceAlt = Color(0xFF331857),
            accent = Color(0xFFFF5EC4),
            accentSecondary = Color(0xFF38E8FF),
            glow = Color(0xFFFF79D1),
            isCrystalGemStyle = true
        ),
        StagePalette(
            id = "lego_bricks",
            label = "LEGO Bricks",
            category = "Blocos Encaixados",
            background = Color(0xFF101318),
            surface = Color(0xFF1B222C),
            surfaceAlt = Color(0xFF293342),
            accent = Color(0xFFFFD500),
            accentSecondary = Color(0xFFE3000B),
            glow = Color(0xFFFFE600),
            isLegoStyle = true
        )
    )

    fun fromLibraryItem(libraryName: String): StagePalette {
        val lower = libraryName.lowercase()
        return when {
            "steven" in lower || "gem" in lower || "crystal" in lower || "quartz" in lower || "garnet" in lower || "pearl" in lower || "amethyst" in lower ->
                presets.first { it.id == "steven_crystal_gem" }
            "lego" in lower || "brick" in lower || "block" in lower ->
                presets.first { it.id == "lego_bricks" }
            "organ" in lower || "b3" in lower || "leslie" in lower || "nord" in lower || "red" in lower ->
                presets[1]
            "console" in lower || "mixer" in lower || "piano" in lower || "grand" in lower || "yamaha" in lower ->
                presets[2]
            "rack" in lower || "synth" in lower || "pad" in lower || "brass" in lower || "gold" in lower ->
                presets[3]
            else -> presets.first()
        }
    }

    fun resolve(themeKey: String?): StagePalette {
        if (themeKey.isNullOrBlank()) return presets.first()
        return presets.find { it.id.equals(themeKey, ignoreCase = true) || it.label.equals(themeKey, ignoreCase = true) }
            ?: fromLibraryItem(themeKey)
    }
}

@Composable
fun StageThemeBackdrop(
    palette: StagePalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (palette.isCrystalGemStyle) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Gradiente Beach City / crepúsculo de cristal
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF120724),
                            Color(0xFF2B104A),
                            Color(0xFF4A155E),
                            Color(0xFF1A2A4A)
                        )
                    )
                )

                // Brilho suave de quartzo-rosa e azul-ciano
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF5EC4).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.22f),
                        radius = size.minDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.22f),
                    radius = size.minDimension * 0.55f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38E8FF).copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.72f),
                        radius = size.minDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.72f),
                    radius = size.minDimension * 0.55f
                )

                // Estrela de 5 pontas sutil ao fundo
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val outerR = size.minDimension * 0.34f
                val innerR = outerR * 0.42f
                val starPath = Path()
                for (i in 0 until 10) {
                    val angle = (-PI / 2.0) + (i * PI / 5.0)
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = center.x + (cos(angle) * r).toFloat()
                    val y = center.y + (sin(angle) * r).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                drawPath(
                    path = starPath,
                    color = Color(0xFFFF79D1).copy(alpha = 0.11f)
                )
                drawPath(
                    path = starPath,
                    color = Color(0xFF38E8FF).copy(alpha = 0.22f),
                    style = Stroke(width = 2f)
                )

                // Pontos de estrelas no céu
                val stars = listOf(
                    Offset(0.12f, 0.12f) to 2.5f,
                    Offset(0.28f, 0.08f) to 1.8f,
                    Offset(0.47f, 0.14f) to 2.2f,
                    Offset(0.68f, 0.10f) to 2.8f,
                    Offset(0.86f, 0.16f) to 2.0f,
                    Offset(0.18f, 0.36f) to 1.8f,
                    Offset(0.76f, 0.34f) to 2.2f,
                    Offset(0.35f, 0.62f) to 1.8f,
                    Offset(0.64f, 0.58f) to 2.0f
                )
                stars.forEach { (normPos, radius) ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = radius,
                        center = Offset(size.width * normPos.x, size.height * normPos.y)
                    )
                }
            }
        }
    }
}
