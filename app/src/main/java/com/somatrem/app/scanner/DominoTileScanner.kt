package com.somatrem.app.scanner

import android.graphics.Bitmap

enum class ScanEngineMode(val label: String, val storageKey: String) {
    TILE_SEGMENTED("Pedras", "tile_segmented"),
    GLOBAL_CONTRAST("Alto Contraste", "global_contrast"),
    TFLITE_LOCAL("TFLite", "tflite_local");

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
    val needsModelFile: Boolean = false,
    val engineUsed: ScanEngineMode = ScanEngineMode.TILE_SEGMENTED
)

/**
 * Interface desacoplada para contagem local/offline de pontos de pedras de dominó.
 */
interface DominoTileScanner {
    suspend fun scan(bitmap: Bitmap): DominoScanResult
}
