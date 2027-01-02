package com.somatrem.app.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri

/**
 * Implementações leves (sem OpenCV, sem TensorFlow Lite e sem modelos .tflite)
 * para a variante Lite do SomaTrem.
 */
object OpenCvDominoHelper {
    fun ensureInitialized(): Boolean = false
}

class TfLiteDominoScanner(
    @Suppress("UNUSED_PARAMETER") private val context: Context,
    @Suppress("UNUSED_PARAMETER") private val prioritizeOpenCv: Boolean = false,
    private val maxAnalysisDimension: Int = 1600
) : DominoTileScanner {

    private val fallback = LocalPipDominoScanner(maxAnalysisDimension = maxAnalysisDimension)

    fun hasAnyModel(): Boolean = false

    @Suppress("UNUSED_PARAMETER")
    suspend fun importModelFromUri(uri: Uri): Boolean = false

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = fallback.scan(bitmap)
}

class TileSegmentedDominoScanner(
    @Suppress("UNUSED_PARAMETER") context: Context,
    maxAnalysisDimension: Int = 1600
) : DominoTileScanner {

    private val fallback = LocalPipDominoScanner(maxAnalysisDimension = maxAnalysisDimension)

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = fallback.scan(bitmap)
}
