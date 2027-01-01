package com.somatrem.app.scanner

import android.graphics.Bitmap

enum class ScanEngineMode(val label: String, val storageKey: String) {
    GEMINI_AI("IA (Gemini)", "gemini_ai"),
    TILE_SEGMENTED("Offline (Pedras)", "tile_segmented"),
    TFLITE_LOCAL("TFLite (Modelo)", "tflite_local");

    companion object {
        fun fromStorageKey(key: String?): ScanEngineMode {
            return entries.firstOrNull { it.storageKey == key } ?: TILE_SEGMENTED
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

data class DominoScanResult(
    val detectedTileValues: List<Int>,
    val totalPoints: Int,
    val confidence: Float,
    val message: String,
    val isLowConfidence: Boolean = confidence < 0.55f,
    val annotatedBitmap: Bitmap? = null,
    val tileBreakdown: List<DetectedTileSummary> = emptyList(),
    val needsApiKey: Boolean = false,
    val needsModelFile: Boolean = false,
    val engineUsed: ScanEngineMode = ScanEngineMode.TILE_SEGMENTED
)

/**
 * Interface desacoplada para contagem de pontos de pedras de dominó a partir de uma foto.
 */
interface DominoTileScanner {
    suspend fun scan(bitmap: Bitmap): DominoScanResult
}
