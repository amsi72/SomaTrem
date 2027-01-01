package com.somatrem.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.LocalAppStrings
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.scanner.DominoScanResult
import com.somatrem.app.viewmodel.CameraTarget
import java.util.Locale
import java.util.concurrent.Executors

@Composable
fun CameraScannerScreen(
    target: CameraTarget,
    isScanning: Boolean,
    scanResult: DominoScanResult?,
    capturedBitmap: Bitmap?,
    onPhotoCaptured: (Bitmap) -> Unit,
    onRetry: () -> Unit,
    onConfirmScore: (Int) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Surface(
        color = Color.Black,
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            capturedBitmap != null -> {
                ScanReviewContent(
                    target = target,
                    bitmap = capturedBitmap,
                    isScanning = isScanning,
                    scanResult = scanResult,
                    onRetry = onRetry,
                    onConfirmScore = onConfirmScore,
                    onClose = onClose
                )
            }
            !hasPermission -> {
                PermissionDeniedContent(
                    onRequestAgain = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onClose = onClose
                )
            }
            else -> {
                CameraPreviewContent(
                    target = target,
                    onPhotoCaptured = onPhotoCaptured,
                    onClose = onClose
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewContent(
    target: CameraTarget,
    onPhotoCaptured: (Bitmap) -> Unit,
    onClose: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by rememberSaveable { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var minZoomRatio by remember { mutableFloatStateOf(1.0f) }
    var currentZoomRatio by remember { mutableFloatStateOf(1.0f) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val resolutionSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
    }

    val imageCapture = remember(resolutionSelector) {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setResolutionSelector(resolutionSelector)
            .build()
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                camera?.cameraControl?.enableTorch(false)
            } catch (_: Exception) {
            }
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    // FIT_CENTER exibe todo o campo da câmera sem recortar peças nas bordas
                    scaleType = PreviewView.ScaleType.FIT_CENTER
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .build()
                            .also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                        cameraProvider.unbindAll()
                        val bound = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageCapture
                        )
                        camera = bound
                        hasFlash = bound.cameraInfo.hasFlashUnit()

                        // Abre automaticamente no maior ângulo aberto suportado (ex.: 0.5x / 0.6x)
                        val zoomState = bound.cameraInfo.zoomState.value
                        val minZ = zoomState?.minZoomRatio ?: 1.0f
                        minZoomRatio = minZ
                        currentZoomRatio = minZ
                        if (minZ < 0.99f) {
                            bound.cameraControl.setZoomRatio(minZ)
                        }
                    } catch (_: Exception) {
                        captureError = "Câmera indisponível neste dispositivo."
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )

        // Moldura guia ampla (94% x 72%) para capturar todas as peças restantes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameW = size.width * 0.94f
            val frameH = size.height * 0.66f
            val left = (size.width - frameW) / 2f
            val top = (size.height - frameH) / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 3f)
            )
        }

        // Barra superior
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = s.close,
                    tint = Color.White
                )
            }

            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "${target.playerName} • ${s.roundPrefix} ${target.roundValue}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    try {
                        camera?.cameraControl?.enableTorch(next)
                    } catch (_: Exception) {
                        torchEnabled = false
                    }
                },
                enabled = hasFlash,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (hasFlash) 0.55f else 0.25f))
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = "Flash",
                    tint = if (hasFlash) Color.White else Color.White.copy(alpha = 0.4f)
                )
            }
        }

        // Rodapé com seletor de ângulo aberto (se disponível), instrução e disparador
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (minZoomRatio < 0.99f) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        val isWide = currentZoomRatio < 0.9f
                        TextButton(
                            onClick = {
                                currentZoomRatio = minZoomRatio
                                camera?.cameraControl?.setZoomRatio(minZoomRatio)
                            }
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1fx", minZoomRatio),
                                color = if (isWide) Color(0xFF00E676) else Color.White,
                                fontWeight = if (isWide) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                        TextButton(
                            onClick = {
                                currentZoomRatio = 1.0f
                                camera?.cameraControl?.setZoomRatio(1.0f)
                            }
                        ) {
                            Text(
                                text = "1.0x",
                                color = if (!isWide) Color(0xFF00E676) else Color.White,
                                fontWeight = if (!isWide) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.68f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = captureError ?: "Afaste para enquadrar todas as pedras restantes sobre fundo contrastante",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    captureError = null
                    imageCapture.takePicture(
                        cameraExecutor,
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                try {
                                    val rotated = imageProxyToRotatedBitmap(image)
                                    ContextCompat.getMainExecutor(context).execute {
                                        onPhotoCaptured(rotated)
                                    }
                                } finally {
                                    image.close()
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                ContextCompat.getMainExecutor(context).execute {
                                    captureError = "Falha ao capturar foto. Tente novamente."
                                }
                            }
                        }
                    )
                },
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = s.takePhoto,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
private fun ScanReviewContent(
    target: CameraTarget,
    bitmap: Bitmap,
    isScanning: Boolean,
    scanResult: DominoScanResult?,
    onRetry: () -> Unit,
    onConfirmScore: (Int) -> Unit,
    onClose: () -> Unit
) {
    val s = LocalAppStrings.current
    var scoreText by rememberSaveable(scanResult) {
        mutableStateOf(scanResult?.totalPoints?.toString() ?: "0")
    }
    var showAnnotated by remember { mutableStateOf(true) }

    LaunchedEffect(scanResult) {
        if (scanResult != null) {
            scoreText = scanResult.totalPoints.toString()
            showAnnotated = scanResult.annotatedBitmap != null
        }
    }

    val previewBitmap = if (showAnnotated && scanResult?.annotatedBitmap != null) {
        scanResult.annotatedBitmap
    } else {
        bitmap
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Revisar Contagem",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = s.close)
                }
            }

            Text(
                text = "${target.playerName} • ${s.roundPrefix} ${target.roundValue}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Foto capturada das pedras",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (scanResult?.annotatedBitmap != null) {
                TextButton(
                    onClick = { showAnnotated = !showAnnotated },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showAnnotated) "Ver foto original" else "Mostrar marcações verdes")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isScanning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 24.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Analisando pedras localmente...")
                }
            } else if (scanResult != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (scanResult.isLowConfidence) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (scanResult.isLowConfidence) {
                                Icons.Rounded.WarningAmber
                            } else {
                                Icons.Rounded.Check
                            },
                            contentDescription = null,
                            tint = if (scanResult.isLowConfidence) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = scanResult.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (scanResult.isLowConfidence) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            val current = ScoreCalculator.parseScoreSafely(scoreText) ?: 0
                            scoreText = (current - 1).coerceAtLeast(0).toString()
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "-1")
                    }

                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { raw ->
                            scoreText = raw.filter { it.isDigit() }.take(3)
                        },
                        label = { Text("Total de pontos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = {
                            val current = ScoreCalculator.parseScoreSafely(scoreText) ?: 0
                            scoreText = (current + 1).coerceAtMost(GameConstants.MAX_SCORE).toString()
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "+1")
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nova foto")
                    }
                    Button(
                        onClick = {
                            val finalScore = ScoreCalculator.parseScoreSafely(scoreText) ?: 0
                            onConfirmScore(finalScore)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.confirm, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionDeniedContent(
    onRequestAgain: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Permissão de câmera necessária",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Para fotografar e estimar a soma das pedras restantes, permita o acesso à câmera.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onClose) {
                Text("Voltar")
            }
            Button(onClick = onRequestAgain) {
                Text("Permitir câmera")
            }
        }
    }
}

private fun imageProxyToRotatedBitmap(image: ImageProxy): Bitmap {
    val rawBitmap = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees.toFloat()
    if (rotation == 0f) return rawBitmap
    val matrix = Matrix().apply { postRotate(rotation) }
    val rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
    if (rotated !== rawBitmap) rawBitmap.recycle()
    return rotated
}
