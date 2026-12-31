package com.somatrem.app.scanner

import android.graphics.Bitmap

data class DominoScanResult(
    val detectedTileValues: List<Int>,
    val totalPoints: Int,
    val confidence: Float,
    val message: String,
    val isLowConfidence: Boolean = confidence < 0.55f,
    val annotatedBitmap: Bitmap? = null
)

/**
 * Interface desacoplada para contagem de pontos de pedras de dominó a partir de uma foto.
 *
 * Para substituir por OpenCV, ML Kit, TFLite ou API de visão, basta implementar esta interface
 * e injetar a nova instância na fábrica de dependências de [com.somatrem.app.SomaTremApp].
 */
interface DominoTileScanner {
    suspend fun scan(bitmap: Bitmap): DominoScanResult
}
