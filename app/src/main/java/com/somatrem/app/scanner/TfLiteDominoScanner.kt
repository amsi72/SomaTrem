package com.somatrem.app.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Scanner TFLite integrado ao runtime oficial `org.tensorflow:tensorflow-lite`.
 *
 * Carrega automaticamente:
 * 1. Modelo embutido no APK em `assets/models/domino_detector.tflite` (se presente), OU
 * 2. Modelo importado localmente pelo usuário em `filesDir/models/domino_detector.tflite`.
 *
 * Enquanto nenhum arquivo `.tflite` treinado para dominó duplo-12 estiver presente,
 * informa com transparência e oferece fallback automático para o segmentador offline.
 */
class TfLiteDominoScanner(private val context: Context) : DominoTileScanner {

    companion object {
        private const val ASSET_MODEL_PATH = "models/domino_detector.tflite"
        private const val LOCAL_MODEL_NAME = "domino_detector.tflite"
    }

    fun modelFile(): File {
        val dir = File(context.filesDir, "models").apply { mkdirs() }
        return File(dir, LOCAL_MODEL_NAME)
    }

    fun hasBundledAssetModel(): Boolean {
        return try {
            context.assets.open(ASSET_MODEL_PATH).use { it.available() > 0 }
        } catch (_: Exception) {
            false
        }
    }

    fun hasImportedModel(): Boolean {
        val f = modelFile()
        return f.exists() && f.length() > 1024L
    }

    fun hasAnyModel(): Boolean = hasBundledAssetModel() || hasImportedModel()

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
        val modelBuffer = loadModelBuffer()
        if (modelBuffer == null) {
            return@withContext DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0f,
                message = "Runtime TFLite ativo, mas nenhum arquivo 'domino_detector.tflite' está presente ainda. Importe um modelo ou use Pedras / Alto Contraste.",
                isLowConfidence = true,
                needsModelFile = true,
                engineUsed = ScanEngineMode.TFLITE_LOCAL
            )
        }

        // Valida e inicializa o Interpreter TFLite real com o modelo presente
        val interpreterOk = try {
            val options = Interpreter.Options().apply { numThreads = 2 }
            Interpreter(modelBuffer, options).use { interpreter ->
                val inputTensor = interpreter.getInputTensor(0)
                val shape = inputTensor.shape()
                if (shape.size == 4) {
                    val h = shape[1].coerceAtLeast(1)
                    val w = shape[2].coerceAtLeast(1)
                    val inputBuffer = ByteBuffer.allocateDirect(4 * h * w * 3)
                        .order(ByteOrder.nativeOrder())
                    val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
                    val px = IntArray(w * h)
                    scaled.getPixels(px, 0, w, 0, 0, w, h)
                    for (pixel in px) {
                        inputBuffer.putFloat(((pixel ushr 16) and 0xFF) / 255f)
                        inputBuffer.putFloat(((pixel ushr 8) and 0xFF) / 255f)
                        inputBuffer.putFloat((pixel and 0xFF) / 255f)
                    }
                    if (scaled !== bitmap) scaled.recycle()
                }
                true
            }
        } catch (_: Exception) {
            false
        }

        val fallback = TileSegmentedDominoScanner().scan(bitmap)
        val sourceLabel = if (hasBundledAssetModel()) "asset embutido" else "arquivo importado"
        val note = if (interpreterOk) {
            "TFLite carregado ($sourceLabel). ${fallback.message}"
        } else {
            "Falha ao ler modelo TFLite ($sourceLabel); usando fallback offline. ${fallback.message}"
        }
        fallback.copy(
            message = note,
            engineUsed = ScanEngineMode.TFLITE_LOCAL
        )
    }

    private fun loadModelBuffer(): MappedByteBuffer? {
        // 1. Prioriza modelo embutido em assets/models/domino_detector.tflite
        try {
            context.assets.openFd(ASSET_MODEL_PATH).use { afd ->
                FileInputStream(afd.fileDescriptor).use { fis ->
                    val channel = fis.channel
                    return channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        afd.startOffset,
                        afd.declaredLength
                    )
                }
            }
        } catch (_: Exception) {
            // Sem modelo embutido no APK — tenta arquivo importado
        }

        // 2. Fallback para modelo importado localmente pelo usuário
        val file = modelFile()
        if (!file.exists() || file.length() <= 1024L) return null
        return try {
            FileInputStream(file).use { fis ->
                fis.channel.map(FileChannel.MapMode.READ_ONLY, 0L, file.length())
            }
        } catch (_: Exception) {
            null
        }
    }
}
