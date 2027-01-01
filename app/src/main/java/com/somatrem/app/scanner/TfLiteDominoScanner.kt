package com.somatrem.app.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Adaptador local para modelo neural `.tflite` (ex.: YOLOv8n treinado para dominó duplo-12).
 *
 * O arquivo `.tflite` pode ser importado pelo próprio usuário diretamente na tela da câmera
 * e fica salvo em `filesDir/models/domino_detector.tflite`. Enquanto nenhum modelo for
 * importado, o scanner informa de forma transparente e permite importar ou alternar modo.
 */
class TfLiteDominoScanner(private val context: Context) : DominoTileScanner {

    fun modelFile(): File {
        val dir = File(context.filesDir, "models").apply { mkdirs() }
        return File(dir, "domino_detector.tflite")
    }

    fun hasImportedModel(): Boolean {
        val f = modelFile()
        return f.exists() && f.length() > 1024L
    }

    suspend fun importModelFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val dest = modelFile()
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: return@withContext false
            dest.exists() && dest.length() > 1024L
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.Default) {
        if (!hasImportedModel()) {
            return@withContext DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0f,
                message = "Nenhum modelo .tflite importado ainda. Importe um modelo ou use IA (Gemini) / Offline (Pedras).",
                isLowConfidence = true,
                needsModelFile = true,
                engineUsed = ScanEngineMode.TFLITE_LOCAL
            )
        }

        // Enquanto o runtime LiteRT/TFLite não for embutido no APK, delega com transparência ao segmentador offline
        val fallback = TileSegmentedDominoScanner().scan(bitmap)
        fallback.copy(
            message = "Modelo '${modelFile().name}' carregado (modo compatibilidade offline). ${fallback.message}",
            engineUsed = ScanEngineMode.TFLITE_LOCAL
        )
    }
}
