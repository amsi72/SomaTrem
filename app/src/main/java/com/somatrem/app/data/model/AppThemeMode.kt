package com.somatrem.app.data.model

enum class AppThemeMode(val displayName: String, val storageKey: String) {
    CLASSIC_LIGHT("Cartela Clássica", "classic_light"),
    DARK("Escuro", "dark"),
    AMOLED("AMOLED", "amoled");

    companion object {
        fun fromStorageKey(key: String?): AppThemeMode {
            return entries.firstOrNull { it.storageKey == key } ?: CLASSIC_LIGHT
        }
    }
}
