package com.somatrem.app.data.model

data class TrainColorOption(
    val name: String,
    val argb: Long
)

object TrainColors {
    val palette: List<TrainColorOption> = listOf(
        TrainColorOption("Vermelho", 0xFFD32F2F),
        TrainColorOption("Azul", 0xFF1976D2),
        TrainColorOption("Verde", 0xFF2E7D32),
        TrainColorOption("Amarelo", 0xFFF9A825),
        TrainColorOption("Laranja", 0xFFEF6C00),
        TrainColorOption("Roxo", 0xFF7B1FA2),
        TrainColorOption("Rosa", 0xFFC2185B),
        TrainColorOption("Ciano", 0xFF00838F),
        TrainColorOption("Marrom", 0xFF6D4C41),
        TrainColorOption("Preto", 0xFF212121),
        TrainColorOption("Cinza Claro", 0xFFBDBDBD),
        TrainColorOption("Verde-Limão", 0xFF7CB342)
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
