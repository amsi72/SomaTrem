package com.somatrem.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.somatrem.app.scanner.DominoScanResult
import com.somatrem.app.scanner.ScanEngineMode
import com.somatrem.app.viewmodel.CameraTarget

/**
 * Stub sem CameraX para a variante Lite (o botão de câmera fica oculto na interface Lite).
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun CameraScannerScreen(
    target: CameraTarget,
    selectedMode: ScanEngineMode,
    hasTfLiteModel: Boolean,
    isScanning: Boolean,
    scanResult: DominoScanResult?,
    capturedBitmap: Bitmap?,
    previousReadings: List<Int> = emptyList(),
    doubleBlankPoints: Int = 50,
    onSelectMode: (ScanEngineMode) -> Unit,
    onImportTfLiteModel: (Uri) -> Unit,
    onPhotoCaptured: (Bitmap) -> Unit,
    onRetry: () -> Unit,
    onTakeNextCapture: (Int) -> Unit = {},
    onConfirmScore: (Int) -> Unit,
    onClose: () -> Unit
) {
    LaunchedEffect(Unit) {
        onClose()
    }
}
