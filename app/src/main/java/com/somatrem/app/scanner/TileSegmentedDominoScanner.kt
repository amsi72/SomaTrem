package com.somatrem.app.scanner

import android.content.Context
import android.graphics.Bitmap

/**
 * Scanner de pedras com priorização geométrica OpenCV 4.10.0 (`OpenCvDominoHelper`:
 * barras divisórias + retificação de perspectiva `warpPerspective` 96×96) combinada
 * com verificação neural TFLite embutida contra falsos positivos de mesa/objetos.
 */
class TileSegmentedDominoScanner(
    context: Context,
    maxAnalysisDimension: Int = 1600
) : DominoTileScanner {

    private val delegate = TfLiteDominoScanner(
        context = context,
        prioritizeOpenCv = true,
        maxAnalysisDimension = maxAnalysisDimension
    )

    override suspend fun scan(bitmap: Bitmap): DominoScanResult {
        return delegate.scan(bitmap)
    }
}
