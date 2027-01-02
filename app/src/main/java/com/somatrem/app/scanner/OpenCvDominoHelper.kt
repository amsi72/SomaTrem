package com.somatrem.app.scanner

import android.graphics.Bitmap
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class HalfTileProposal(
    val score: Float,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val fromNeuralDetector: Boolean,
    val rectifiedCrop96: Bitmap? = null
)

/**
 * Motor geométrico OpenCV 4.10.0 para detecção e retificação de faces (metades) de dominó.
 *
 * Explora a invariante física universal do dominó: toda pedra possui uma barra divisória central
 * escura retangular cercada perpendicularmente em AMBOS os lados pela superfície clara da pedra,
 * permitindo isolar e endireitar (`warpPerspective`) cada metade `96×96` mesmo quando várias
 * pedras estão encostadas lado a lado ou inclinadas sobre mesas de madeira/bandejas.
 */
object OpenCvDominoHelper {

    private val attemptedInit = AtomicBoolean(false)
    @Volatile
    private var initialized = false

    fun ensureInitialized(): Boolean {
        if (initialized) return true
        if (!attemptedInit.compareAndSet(false, true)) return initialized
        initialized = try {
            OpenCVLoader.initLocal()
        } catch (_: Throwable) {
            false
        }
        return initialized
    }

    fun proposeHalvesFromDividers(source: Bitmap): List<HalfTileProposal> {
        if (!ensureInitialized()) return emptyList()

        val origW = source.width
        val origH = source.height
        if (origW < 32 || origH < 32) return emptyList()

        // Escala de trabalho controlada para velocidade e nitidez das barras divisórias
        val scale = when {
            max(origW, origH) > 960 -> 960f / max(origW, origH).toFloat()
            min(origW, origH) < 360 -> 360f / min(origW, origH).toFloat()
            else -> 1f
        }
        val workBmp = if (scale != 1f) {
            Bitmap.createScaledBitmap(
                source,
                (origW * scale).roundToInt().coerceAtLeast(32),
                (origH * scale).roundToInt().coerceAtLeast(32),
                true
            )
        } else {
            source
        }

        val wh = workBmp.height
        val ww = workBmp.width

        val rgba = Mat()
        val gray = Mat()
        val enh = Mat()
        val darkMask = Mat()
        val proposals = ArrayList<HalfTileProposal>()

        try {
            Utils.bitmapToMat(workBmp, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)

            val clahe = Imgproc.createCLAHE(2.0, Size(8.0, 8.0))
            clahe.apply(gray, enh)

            // Extrai luminância em memória rápida para amostragem P75 nos dois lados da barra
            val grayBytes = ByteArray(ww * wh)
            gray.get(0, 0, grayBytes)

            val hist = IntArray(256)
            val stepSample = ((ww * wh) / 2048).coerceAtLeast(1)
            var sIdx = 0
            var sCount = 0
            while (sIdx < grayBytes.size) {
                hist[grayBytes[sIdx].toInt() and 0xFF]++
                sCount++
                sIdx += stepSample
            }
            val targetP80 = (sCount * 80) / 100
            var acc = 0
            var p80Lum = 180
            for (lv in 0..255) {
                acc += hist[lv]
                if (acc >= targetP80) {
                    p80Lum = lv
                    break
                }
            }
            val adaptiveDarkThresh = (p80Lum * 0.74).coerceIn(126.0, 154.0)
            Imgproc.threshold(gray, darkMask, adaptiveDarkThresh, 255.0, Imgproc.THRESH_BINARY_INV)

            val blockDivs = intArrayOf(14, 24, 40)
            val sampleDf = floatArrayOf(0.18f, 0.38f, 0.62f, 0.82f)
            val sampleUf = floatArrayOf(-0.32f, 0f, 0.32f)
            val valsBuf = IntArray(16)

            for (bdiv in blockDivs) {
                var bsz = max(15, min(wh, ww) / bdiv)
                if (bsz % 2 == 0) bsz++

                val bw = Mat()
                val hierarchy = Mat()
                val contours = ArrayList<MatOfPoint>()
                try {
                    Imgproc.adaptiveThreshold(
                        enh,
                        bw,
                        255.0,
                        Imgproc.ADAPTIVE_THRESH_MEAN_C,
                        Imgproc.THRESH_BINARY_INV,
                        bsz,
                        20.0
                    )
                    Core.bitwise_and(bw, darkMask, bw)
                    Imgproc.findContours(bw, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)

                    for (c in contours) {
                        val area = Imgproc.contourArea(c)
                        if (area < 18.0 || area > (wh * ww * 0.04)) continue

                        val c2f = MatOfPoint2f(*c.toArray())
                        val rect = Imgproc.minAreaRect(c2f)
                        c2f.release()

                        val pts = arrayOf(Point(), Point(), Point(), Point())
                        rect.points(pts)

                        val e0x = (pts[1].x - pts[0].x).toFloat()
                        val e0y = (pts[1].y - pts[0].y).toFloat()
                        val e1x = (pts[2].x - pts[1].x).toFloat()
                        val e1y = (pts[2].y - pts[1].y).toFloat()
                        val l0 = hypot(e0x, e0y)
                        val l1 = hypot(e1x, e1y)

                        val longS: Float
                        val shortS: Float
                        val ux: Float
                        val uy: Float
                        if (l0 >= l1) {
                            longS = l0
                            shortS = max(1f, l1)
                            ux = e0x / max(1e-5f, l0)
                            uy = e0y / max(1e-5f, l0)
                        } else {
                            longS = l1
                            shortS = max(1f, l0)
                            ux = e1x / max(1e-5f, l1)
                            uy = e1y / max(1e-5f, l1)
                        }
                        val nx = -uy
                        val ny = ux

                        val aspect = longS / shortS
                        val fill = area.toFloat() / max(1f, longS * shortS)
                        if (longS < 14f || aspect !in 3.3f..17.5f || fill < 0.45f) continue

                        val rcx = rect.center.x.toFloat()
                        val rcy = rect.center.y.toFloat()
                        val halfS = longS * 1.24f

                        val barX = rcx.roundToInt().coerceIn(0, ww - 1)
                        val barY = rcy.roundToInt().coerceIn(0, wh - 1)
                        val barLum = grayBytes[barY * ww + barX].toInt() and 0xFF

                        var okSides = true
                        for (sgn in floatArrayOf(1f, -1f)) {
                            var count = 0
                            for (df in sampleDf) {
                                for (uf in sampleUf) {
                                    val sx = (rcx + sgn * nx * (halfS * df) + ux * (longS * uf)).roundToInt()
                                    val sy = (rcy + sgn * ny * (halfS * df) + uy * (longS * uf)).roundToInt()
                                    if (sx in 0 until ww && sy in 0 until wh) {
                                        valsBuf[count++] = grayBytes[sy * ww + sx].toInt() and 0xFF
                                    }
                                }
                            }
                            if (count < 6) {
                                okSides = false
                                break
                            }
                            java.util.Arrays.sort(valsBuf, 0, count)
                            val p75 = valsBuf[(count * 3) / 4]
                            if (p75 < 115 || (p75 - barLum) < 35) {
                                okSides = false
                                break
                            }
                        }
                        if (!okSides) continue

                        for (sgn in floatArrayOf(1f, -1f)) {
                            val hcxWork = rcx + sgn * nx * (halfS * 0.53f)
                            val hcyWork = rcy + sgn * ny * (halfS * 0.53f)
                            val halfOrig = halfS / scale
                            val hcxOrig = hcxWork / scale
                            val hcyOrig = hcyWork / scale

                            val x1 = (hcxOrig - halfOrig * 0.53f).coerceIn(0f, origW.toFloat())
                            val y1 = (hcyOrig - halfOrig * 0.53f).coerceIn(0f, origH.toFloat())
                            val x2 = (hcxOrig + halfOrig * 0.53f).coerceIn(0f, origW.toFloat())
                            val y2 = (hcyOrig + halfOrig * 0.53f).coerceIn(0f, origH.toFloat())
                            if ((x2 - x1) < 16f || (y2 - y1) < 16f) continue

                            // Retifica perspectiva do quadrado rotacionado diretamente para 96×96!
                            val halfR = halfS * 0.52f
                            val snx = sgn * nx
                            val sny = sgn * ny
                            val warpedBmp = warpRotatedSquare96(rgba, hcxWork, hcyWork, ux, uy, snx, sny, halfR)

                            proposals.add(
                                HalfTileProposal(
                                    score = 0.55f,
                                    x1 = x1,
                                    y1 = y1,
                                    x2 = x2,
                                    y2 = y2,
                                    fromNeuralDetector = false,
                                    rectifiedCrop96 = warpedBmp
                                )
                            )
                        }
                    }
                } finally {
                    for (c in contours) c.release()
                    hierarchy.release()
                    bw.release()
                }
            }
        } catch (_: Throwable) {
            return emptyList()
        } finally {
            darkMask.release()
            enh.release()
            gray.release()
            rgba.release()
            if (workBmp !== source) workBmp.recycle()
        }

        return proposals
    }

    private fun warpRotatedSquare96(
        rgba: Mat,
        cx: Float,
        cy: Float,
        ux: Float,
        uy: Float,
        nx: Float,
        ny: Float,
        halfRadius: Float
    ): Bitmap? {
        val srcPts = MatOfPoint2f(
            Point((cx - ux * halfRadius - nx * halfRadius).toDouble(), (cy - uy * halfRadius - ny * halfRadius).toDouble()),
            Point((cx + ux * halfRadius - nx * halfRadius).toDouble(), (cy + uy * halfRadius - ny * halfRadius).toDouble()),
            Point((cx + ux * halfRadius + nx * halfRadius).toDouble(), (cy + uy * halfRadius + ny * halfRadius).toDouble()),
            Point((cx - ux * halfRadius + nx * halfRadius).toDouble(), (cy - uy * halfRadius + ny * halfRadius).toDouble())
        )
        val dstPts = MatOfPoint2f(
            Point(0.0, 0.0),
            Point(95.0, 0.0),
            Point(95.0, 95.0),
            Point(0.0, 95.0)
        )
        var transform: Mat? = null
        val warped = Mat(96, 96, CvType.CV_8UC4)
        return try {
            transform = Imgproc.getPerspectiveTransform(srcPts, dstPts)
            Imgproc.warpPerspective(rgba, warped, transform, Size(96.0, 96.0))
            val outBmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(warped, outBmp)
            outBmp
        } catch (_: Throwable) {
            null
        } finally {
            srcPts.release()
            dstPts.release()
            transform?.release()
            warped.release()
        }
    }
}
