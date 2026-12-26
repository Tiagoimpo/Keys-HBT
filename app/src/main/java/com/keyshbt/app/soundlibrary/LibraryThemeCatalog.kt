package com.keyshbt.app.soundlibrary

import android.content.Context
import androidx.compose.ui.graphics.Color

data class LibraryVisualTheme(
    val id: String,
    val family: String,
    val name: String,
    val description: String,
    val accent: Color,
    val background: Color,
    val panel: Color
)

object LibraryThemeCatalog {
    private val families = listOf(
        Family("Nord Stage", 0xFFE53935, "Vermelho escandinavo"),
        Family("Yamaha MONTAGE", 0xFF42A5F5, "Azul performance"),
        Family("Roland FANTOM", 0xFFB388FF, "Violeta futurista"),
        Family("Korg KRONOS", 0xFFFFB74D, "Âmbar workstation"),
        Family("Korg NAUTILUS", 0xFF26C6DA, "Ciano minimalista"),
        Family("Yamaha MODX", 0xFF7E57C2, "Roxo stage"),
        Family("Roland JUPITER", 0xFFEC407A, "Magenta analógico"),
        Family("Sequential Prophet", 0xFF66BB6A, "Verde vintage"),
        Family("Roland JUNO", 0xFFFF7043, "Coral moderno"),
        Family("Studio Classic", 0xFFB0BEC5, "Grafite premium")
    )

    val themes: List<LibraryVisualTheme> = families.flatMap { family ->
        (0..9).map { variant ->
            val accent = tint(family.base, variant)
            val bg = when (variant % 5) {
                0 -> Color(0xFF080B11)
                1 -> Color(0xFF0D1119)
                2 -> Color(0xFF10141B)
                3 -> Color(0xFF111016)
                else -> Color(0xFF090F14)
            }
            val panel = when (variant % 3) {
                0 -> Color(0xFF151C26)
                1 -> Color(0xFF1A202B)
                else -> Color(0xFF20232D)
            }
            val suffix = listOf("Stage", "Midnight", "Studio", "Live", "Vintage", "Neon", "Carbon", "Pearl", "Deep", "Signature")[variant]
            LibraryVisualTheme(
                id = "${family.slug}_${variant + 1}",
                family = family.name,
                name = "${family.name} $suffix",
                description = "${family.description} • edição ${variant + 1}",
                accent = accent,
                background = bg,
                panel = panel
            )
        }
    }

    fun find(id: String?): LibraryVisualTheme =
        themes.firstOrNull { it.id == id } ?: themes.first()

    fun load(context: Context): LibraryVisualTheme {
        val id = context.getSharedPreferences("keys_hbt_library_visuals", Context.MODE_PRIVATE)
            .getString("selected_library_theme", null)
        return find(id)
    }

    fun save(context: Context, theme: LibraryVisualTheme) {
        context.getSharedPreferences("keys_hbt_library_visuals", Context.MODE_PRIVATE)
            .edit().putString("selected_library_theme", theme.id).apply()
    }

    private fun tint(base: Long, index: Int): Color {
        val source = Color(base)
        val factor = 0.78f + index * 0.035f
        return Color(
            red = (source.red * factor).coerceIn(0.25f, 1f),
            green = (source.green * factor).coerceIn(0.25f, 1f),
            blue = (source.blue * factor).coerceIn(0.25f, 1f),
            alpha = 1f
        )
    }

    private data class Family(val name: String, val base: Long, val description: String) {
        val slug: String = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    }
}
