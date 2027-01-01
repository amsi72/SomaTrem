package com.somatrem.app.scanner

import android.graphics.Bitmap

enum class ScanEngineMode(val label: String, val storageKey: String) {
    TFLITE_LOCAL("IA TFLite", "tflite_local"),
    TILE_SEGMENTED("Pedras OpenCV", "tile_segmented"),
    GLOBAL_CONTRAST("Alto Contraste", "global_contrast");

    companion object {
        fun fromStorageKey(key: String?): ScanEngineMode {
            return entries.firstOrNull { it.storageKey == key } ?: TFLITE_LOCAL
        }
    }
}

data class DetectedTileSummary(
    val left: Int,
    val right: Int
) {
    val total: Int get() = left + right
    fun format(): String = "[$left|$right] = $total"
}

/**
 * Coordenada normalizada [0..1] de um ponto (pip) sobre a foto capturada,
 * permitindo edição interativa por toque direto na tela de revisão.
 */
data class NormalizedPip(
    val nx: Float,
    val ny: Float,
    val nr: Float = 0.018f
)

/**
 * Caixa delimitadora normalizada [0..1] de uma face (metade de pedra) detectada.
 */
data class NormalizedHalfBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val pips: Int,
    val confidence: Float
)

data class DominoScanResult(
    val detectedTileValues: List<Int>,
    val totalPoints: Int,
    val confidence: Float,
    val message: String,
    val isLowConfidence: Boolean = confidence < 0.55f,
    val annotatedBitmap: Bitmap? = null,
    val tileBreakdown: List<DetectedTileSummary> = emptyList(),
    val normalizedPips: List<NormalizedPip> = emptyList(),
    val halfBoxes: List<NormalizedHalfBox> = emptyList(),
    val needsModelFile: Boolean = false,
    val engineUsed: ScanEngineMode = ScanEngineMode.TFLITE_LOCAL
)

/**
 * Interface desacoplada para contagem local/offline de pontos de pedras de dominó.
 */
interface DominoTileScanner {
    suspend fun scan(bitmap: Bitmap): DominoScanResult
}
