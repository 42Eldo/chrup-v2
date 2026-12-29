package pl.chrup.app.data

import android.content.Context

enum class ThemeVariant(val key: String, val label: String) {
    CREAM("cream", "Kremowy"),
    WHITE("white", "Czysta biel"),
    PAPER("paper", "Ciepły papier")
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("chrup_prefs", Context.MODE_PRIVATE)

    fun getThemeVariant(): ThemeVariant {
        val raw = prefs.getString("theme_variant", ThemeVariant.CREAM.key)
        return ThemeVariant.entries.find { it.key == raw } ?: ThemeVariant.CREAM
    }

    fun setThemeVariant(variant: ThemeVariant) {
        prefs.edit().putString("theme_variant", variant.key).apply()
    }

    fun getDefaultStatsUnitPacks(): Boolean = prefs.getBoolean("stats_unit_packs", false)

    fun setDefaultStatsUnitPacks(usePacks: Boolean) {
        prefs.edit().putBoolean("stats_unit_packs", usePacks).apply()
    }

    fun getUseKgThreshold(): Boolean = prefs.getBoolean("use_kg_threshold", true)

    fun setUseKgThreshold(enabled: Boolean) {
        prefs.edit().putBoolean("use_kg_threshold", enabled).apply()
    }
}
