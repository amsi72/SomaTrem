package com.somatrem.app.scanner

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

/**
 * Scanner de alta precisão usando Gemini Vision API (gemini-2.5-flash).
 * Identifica cada pedra individualmente ([a|b]), ignora fundo/sombras/reflexos
 * e soma automaticamente. Requer internet e uma chave de API configurada pelo usuário.
 */
class GeminiVisionDominoScanner(
    private val apiKeyProvider: () -> String,
    private val doubleZeroWorth50: Boolean = false
) : DominoTileScanner {

    override suspend fun scan(bitmap: Bitmap): DominoScanResult = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return@withContext DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0f,
                message = "Configure sua chave da API Gemini para usar a contagem por IA.",
                isLowConfidence = true,
                needsApiKey = true,
                engineUsed = ScanEngineMode.GEMINI_AI
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val resized = resizeForUpload(bitmap, maxDim = 1024)
            val jpegBytes = ByteArrayOutputStream().use { baos ->
                resized.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                baos.toByteArray()
            }
            if (resized !== bitmap) resized.recycle()
            val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

            val ruleDoubleZero = if (doubleZeroWorth50) {
                "A pedra duplo-0 ([0|0]) vale 50 pontos."
            } else {
                "A pedra duplo-0 ([0|0]) vale 0 pontos."
            }

            val prompt = """
                Você é um contador preciso de pontos de dominó Mexican Train (duplo-12 com pontos pretos ou coloridos).
                Analise cuidadosamente a foto e liste TODAS as pedras de dominó visíveis com suas duas metades (left e right, de 0 a 12).
                Ignore mesa, sombras, reflexos e marcas.
                $ruleDoubleZero
                Responda APENAS com um JSON válido neste formato exato:
                {"tiles":[{"left":12,"right":7},{"left":0,"right":0}],"total":19,"notes":"ok"}
            """.trimIndent()

            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray()
                                .put(JSONObject().put("text", prompt))
                                .put(
                                    JSONObject().put(
                                        "inline_data",
                                        JSONObject()
                                            .put("mime_type", "image/jpeg")
                                            .put("data", base64Image)
                                    )
                                )
                        )
                    )
                )
                put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.0)
                        .put("responseMimeType", "application/json")
                )
            }

            val endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            connection.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val hint = if (code == 400 || code == 401 || code == 403) {
                    "Chave da API inválida ou sem permissão ($code). Revise a chave nas configurações."
                } else {
                    "Falha na consulta à IA ($code). Verifique sua conexão ou use modo Offline."
                }
                return@withContext DominoScanResult(
                    detectedTileValues = emptyList(),
                    totalPoints = 0,
                    confidence = 0f,
                    message = hint,
                    isLowConfidence = true,
                    needsApiKey = (code == 401 || code == 403),
                    engineUsed = ScanEngineMode.GEMINI_AI
                )
            }

            val root = JSONObject(body)
            val text = root
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsed = JSONObject(text)
            val tilesArray = parsed.optJSONArray("tiles") ?: JSONArray()
            val tiles = mutableListOf<DetectedTileSummary>()
            for (i in 0 until tilesArray.length()) {
                val obj = tilesArray.optJSONObject(i) ?: continue
                val l = obj.optInt("left", 0).coerceIn(0, 12)
                val r = obj.optInt("right", 0).coerceIn(0, 12)
                tiles.add(DetectedTileSummary(left = l, right = r))
            }

            val computedTotal = tiles.sumOf { tile ->
                if (tile.left == 0 && tile.right == 0 && doubleZeroWorth50) 50 else tile.total
            }.coerceIn(0, 999)

            val finalTotal = if (tiles.isNotEmpty()) {
                computedTotal
            } else {
                parsed.optInt("total", 0).coerceIn(0, 999)
            }

            val message = if (tiles.isEmpty()) {
                "A IA não identificou pedras claras na foto. Tente outra foto ou ajuste manualmente."
            } else {
                "IA detectou ${tiles.size} pedra${if (tiles.size == 1) "" else "s"} — total $finalTotal pts. Confira a lista abaixo."
            }

            DominoScanResult(
                detectedTileValues = tiles.map { it.total },
                totalPoints = finalTotal,
                confidence = if (tiles.isNotEmpty()) 0.94f else 0.30f,
                message = message,
                isLowConfidence = tiles.isEmpty(),
                annotatedBitmap = null,
                tileBreakdown = tiles,
                engineUsed = ScanEngineMode.GEMINI_AI
            )
        } catch (_: Exception) {
            DominoScanResult(
                detectedTileValues = emptyList(),
                totalPoints = 0,
                confidence = 0f,
                message = "Erro ao consultar IA (sem internet ou resposta inválida). Use Offline ou ajuste manualmente.",
                isLowConfidence = true,
                engineUsed = ScanEngineMode.GEMINI_AI
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun resizeForUpload(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}
