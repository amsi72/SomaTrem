package com.somatrem.app.data.model

enum class AppThemeMode(
    val displayName: String,
    val storageKey: String,
    val isLight: Boolean,
    val swatchColorArgb: Long
) {
    CLASSIC_LIGHT("Cartela Clássica", "classic_light", true, 0xFFF0ECE1),
    DARK_BLUE("Azul Escuro", "dark_blue", false, 0xFF2196F3),
    AMOLED("AMOLED", "amoled", false, 0xFF000000),
    GRAPHITE("Grafite", "graphite", false, 0xFF607D8B),
    EMERALD("Esmeralda", "emerald", false, 0xFF10B981),
    DEEP_PURPLE("Roxo Profundo", "deep_purple", false, 0xFF8B5CF6),
    DARK_AMBER("Âmbar Escuro", "dark_amber", false, 0xFFF59E0B);

    companion object {
        fun fromStorageKey(key: String?): AppThemeMode {
            if (key == "dark") return GRAPHITE
            return entries.firstOrNull { it.storageKey == key } ?: CLASSIC_LIGHT
        }
    }
}
