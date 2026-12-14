package com.forai.medicalexplorer

import android.content.Context

enum class ThemeMode(val label: String, val key: String) {
    SYSTEM("System", "system"),
    LIGHT("Light", "light"),
    DARK("Dark", "dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = values().firstOrNull { it.key == key } ?: SYSTEM
    }
}

/** A colour theme. The whole colour scheme is generated from [hue]. */
class Palette(
    val id: String,
    val name: String,
    val hue: Float,
    val saturation: Float = 1f
)

object Palettes {
    /** Material You colours from the wallpaper (Android 12 and newer). */
    const val DYNAMIC_ID = "dynamic"

    val all: List<Palette> = listOf(
        Palette("teal", "Teal", 175f),
        Palette("mint", "Mint", 152f),
        Palette("forest", "Forest", 128f),
        Palette("lime", "Lime", 78f),
        Palette("amber", "Amber", 40f),
        Palette("sunset", "Sunset", 20f),
        Palette("crimson", "Crimson", 2f),
        Palette("rose", "Rose", 345f),
        Palette("magenta", "Magenta", 322f),
        Palette("orchid", "Orchid", 292f),
        Palette("violet", "Violet", 268f),
        Palette("indigo", "Indigo", 245f),
        Palette("blue", "Blue", 222f),
        Palette("ocean", "Ocean", 200f),
        Palette("graphite", "Graphite", 210f, 0.12f)
    )

    fun find(id: String): Palette = all.firstOrNull { it.id == id } ?: all.first()
}

object TextSizes {
    val labels = listOf("Small", "Default", "Large", "Huge")
    val factors = listOf(0.9f, 1f, 1.15f, 1.3f)
}

data class AppSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val paletteId: String = "teal",
    val amoled: Boolean = false,
    val textSize: Int = 1,
    val showExamples: Boolean = true
) {
    val fontFactor: Float
        get() = TextSizes.factors[textSize.coerceIn(0, TextSizes.factors.size - 1)]
}

/** Saves the settings in SharedPreferences. */
object SettingsStore {
    private const val FILE = "medical_explorer_settings"

    fun load(context: Context): AppSettings {
        val d = AppSettings()
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return AppSettings(
            mode = ThemeMode.fromKey(p.getString("mode", d.mode.key)),
            paletteId = p.getString("palette", d.paletteId) ?: d.paletteId,
            amoled = p.getBoolean("amoled", d.amoled),
            textSize = p.getInt("textSize", d.textSize),
            showExamples = p.getBoolean("showExamples", d.showExamples)
        )
    }

    fun save(context: Context, settings: AppSettings) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString("mode", settings.mode.key)
            .putString("palette", settings.paletteId)
            .putBoolean("amoled", settings.amoled)
            .putInt("textSize", settings.textSize)
            .putBoolean("showExamples", settings.showExamples)
            .apply()
    }
}
