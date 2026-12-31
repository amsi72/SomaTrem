package com.somatrem.app.data.model

data class TrainColorOption(
    val name: String,
    val argb: Long
)

object TrainColors {
    /**
     * Cores reais dos 9 trens do conjunto Mexican Train.
     */
    val palette: List<TrainColorOption> = listOf(
        TrainColorOption("Marrom", 0xFF6D442B),
        TrainColorOption("Azul", 0xFF0A7AC8),
        TrainColorOption("Laranja", 0xFFF26419),
        TrainColorOption("Branco", 0xFFF2F4F7),
        TrainColorOption("Rosa", 0xFFE91EA4),
        TrainColorOption("Verde", 0xFF00B87C),
        TrainColorOption("Vermelho", 0xFFD62318),
        TrainColorOption("Roxo", 0xFF4C2A85),
        TrainColorOption("Amarelo", 0xFFF4DF3E)
    )

    fun defaultForPosition(position: Int): Long {
        return palette[position % palette.size].argb
    }

    fun isLightColor(argb: Long): Boolean {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        val luminance = 0.299 * r + 0.587 * g + 0.114 * b
        return luminance > 0.62
    }
}
