package com.somatrem.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.somatrem.app.data.model.GameConstants
import com.somatrem.app.data.model.LocalAppStrings
import com.somatrem.app.data.model.ScoreCalculator
import com.somatrem.app.scanner.DominoScanResult
import com.somatrem.app.scanner.NormalizedPip
import com.somatrem.app.scanner.ScanEngineMode
import com.somatrem.app.viewmodel.CameraTarget
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Frações normalizadas exatas da moldura guia dentro do frame 4:3 da câmera
private const val GUIDE_LEFT_FRAC = 0.04f
private const val GUIDE_RIGHT_FRAC = 0.96f
private const val GUIDE_TOP_FRAC = 0.12f
private const val GUIDE_BOTTOM_FRAC = 0.88f

@Composable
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

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportTfLiteModel(uri)
        }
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
                    selectedMode = selectedMode,
                    hasTfLiteModel = hasTfLiteModel,
                    bitmap = capturedBitmap,
                    isScanning = isScanning,
                    scanResult = scanResult,
                    previousReadings = previousReadings,
                    doubleBlankPoints = doubleBlankPoints,
                    onSelectMode = onSelectMode,
                    onPickTfLiteModel = { modelPickerLauncher.launch(arrayOf("*/*")) },
                    onRetry = onRetry,
                    onTakeNextCapture = onTakeNextCapture,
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
                    selectedMode = selectedMode,
                    hasTfLiteModel = hasTfLiteModel,
                    previousReadings = previousReadings,
                    onSelectMode = onSelectMode,
                    onPickTfLiteModel = { modelPickerLauncher.launch(arrayOf("*/*")) },
                    onPhotoCaptured = onPhotoCaptured,
                    onClose = onClose
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanEngineSelectorBar(
    selectedMode: ScanEngineMode,
    onSelectMode: (ScanEngineMode) -> Unit,
    darkBackground: Boolean
) {
    val labelColor = if (darkBackground) Color.White else MaterialTheme.colorScheme.onSurface
    val unselectedBg = if (darkBackground) Color.Black.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        ScanEngineMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val icon = when (mode) {
                ScanEngineMode.TFLITE_LOCAL -> Icons.Rounded.Memory
                ScanEngineMode.TILE_SEGMENTED -> Icons.Rounded.ViewModule
                ScanEngineMode.GLOBAL_CONTRAST -> Icons.Rounded.Contrast
            }
            FilterChip(
                selected = selected,
                onClick = { onSelectMode(mode) },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = mode.label,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = unselectedBg,
                    labelColor = labelColor,
                    iconColor = labelColor
                )
            )
        }
    }
}

@Composable
private fun CameraPreviewContent(
    target: CameraTarget,
    selectedMode: ScanEngineMode,
    hasTfLiteModel: Boolean,
    previousReadings: List<Int>,
    onSelectMode: (ScanEngineMode) -> Unit,
    onPickTfLiteModel: () -> Unit,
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
    // Lente principal nítida (1.0x) por padrão; 0.5x disponível sob toque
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

                        val zoomState = bound.cameraInfo.zoomState.value
                        val minZ = zoomState?.minZoomRatio ?: 1.0f
                        minZoomRatio = minZ
                        currentZoomRatio = 1.0f
                        bound.cameraControl.setZoomRatio(1.0f)
                    } catch (_: Exception) {
                        captureError = "Câmera indisponível neste dispositivo."
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )

        // Moldura guia alinhada geometricamente à área FIT_CENTER 4:3 do preview (e escurecimento externo)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val isPortraitCanvas = size.height >= size.width
            val camAspect = if (isPortraitCanvas) 3f / 4f else 4f / 3f
            val dispW: Float
            val dispH: Float
            if (size.width / size.height.coerceAtLeast(1f) < camAspect) {
                dispW = size.width
                dispH = dispW / camAspect
            } else {
                dispH = size.height
                dispW = dispH * camAspect
            }
            val offX = (size.width - dispW) * 0.5f
            val offY = (size.height - dispH) * 0.5f

            val left = offX + dispW * GUIDE_LEFT_FRAC
            val top = offY + dispH * GUIDE_TOP_FRAC
            val frameW = dispW * (GUIDE_RIGHT_FRAC - GUIDE_LEFT_FRAC)
            val frameH = dispH * (GUIDE_BOTTOM_FRAC - GUIDE_TOP_FRAC)

            val maskColor = Color.Black.copy(alpha = 0.42f)
            drawRect(maskColor, Offset(0f, 0f), Size(size.width, top))
            drawRect(maskColor, Offset(0f, top + frameH), Size(size.width, (size.height - (top + frameH)).coerceAtLeast(0f)))
            drawRect(maskColor, Offset(0f, top), Size(left.coerceAtLeast(0f), frameH))
            drawRect(maskColor, Offset(left + frameW, top), Size((size.width - (left + frameW)).coerceAtLeast(0f), frameH))

            drawRoundRect(
                color = Color(0xFF00E676).copy(alpha = 0.88f),
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 3.5f)
            )
        }

        // Topo: controles + seletor dos 3 modos 100% offline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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

            ScanEngineSelectorBar(
                selectedMode = selectedMode,
                onSelectMode = onSelectMode,
                darkBackground = true
            )

            if (selectedMode == ScanEngineMode.TFLITE_LOCAL && !hasTfLiteModel) {
                AssistChip(
                    onClick = onPickTfLiteModel,
                    leadingIcon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Importar modelo .tflite") }
                )
            }
        }

        // Rodapé: zoom + instrução + botão de captura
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
                val nextPhotoNum = previousReadings.size + 1
                val progressPrefix = if (previousReadings.isNotEmpty()) {
                    "Foto $nextPhotoNum (${previousReadings.joinToString(", ")} ${s.ptsSuffix}) • "
                } else {
                    "Foto 1/3 • "
                }
                Text(
                    text = captureError ?: "${progressPrefix}Enquadre apenas as pedras dentro da moldura verde (${selectedMode.label})",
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
                                    val rotatedAndCropped = imageProxyToGuideCroppedBitmap(image)
                                    ContextCompat.getMainExecutor(context).execute {
                                        onPhotoCaptured(rotatedAndCropped)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanReviewContent(
    target: CameraTarget,
    selectedMode: ScanEngineMode,
    hasTfLiteModel: Boolean,
    bitmap: Bitmap,
    isScanning: Boolean,
    scanResult: DominoScanResult?,
    previousReadings: List<Int>,
    doubleBlankPoints: Int,
    onSelectMode: (ScanEngineMode) -> Unit,
    onPickTfLiteModel: () -> Unit,
    onRetry: () -> Unit,
    onTakeNextCapture: (Int) -> Unit,
    onConfirmScore: (Int) -> Unit,
    onClose: () -> Unit
) {
    val s = LocalAppStrings.current
    var currentPhotoReading by rememberSaveable(scanResult) {
        mutableStateOf(scanResult?.totalPoints ?: 0)
    }
    var scoreText by rememberSaveable(scanResult) {
        mutableStateOf(scanResult?.totalPoints?.toString() ?: "0")
    }
    var showAnnotated by remember { mutableStateOf(true) }
    val editablePips = remember { mutableStateListOf<NormalizedPip>() }
    var pipsEditedManually by remember { mutableStateOf(false) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val allReadings = remember(previousReadings, currentPhotoReading) {
        previousReadings + currentPhotoReading
    }
    val totalCaptures = allReadings.size
    val consensus = remember(allReadings) {
        ScoreCalculator.consensusScore(allReadings)
    }

    LaunchedEffect(scanResult) {
        if (scanResult != null) {
            currentPhotoReading = scanResult.totalPoints
            val candidateReadings = previousReadings + scanResult.totalPoints
            val autoConsensus = if (candidateReadings.size >= 3) {
                ScoreCalculator.consensusScore(candidateReadings)?.first
            } else {
                null
            }
            scoreText = (autoConsensus ?: scanResult.totalPoints).toString()
            editablePips.clear()
            editablePips.addAll(scanResult.normalizedPips)
            pipsEditedManually = false
            showAnnotated = true
        }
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

            Spacer(modifier = Modifier.height(10.dp))

            ScanEngineSelectorBar(
                selectedMode = selectedMode,
                onSelectMode = onSelectMode,
                darkBackground = false
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Foto interativa: toque num círculo verde para remover (-1) ou toque num ponto para adicionar (+1)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .onSizeChanged { boxSize = it }
                    .pointerInput(bitmap, scanResult, boxSize, isScanning) {
                        if (isScanning) return@pointerInput
                        detectTapGestures { tapOffset ->
                            val bw = bitmap.width.toFloat().coerceAtLeast(1f)
                            val bh = bitmap.height.toFloat().coerceAtLeast(1f)
                            val vw = boxSize.width.toFloat().coerceAtLeast(1f)
                            val vh = boxSize.height.toFloat().coerceAtLeast(1f)
                            val scale = min(vw / bw, vh / bh)
                            val dispW = bw * scale
                            val dispH = bh * scale
                            val offX = (vw - dispW) * 0.5f
                            val offY = (vh - dispH) * 0.5f

                            val nx = (tapOffset.x - offX) / dispW
                            val ny = (tapOffset.y - offY) / dispH
                            if (nx !in 0f..1f || ny !in 0f..1f) return@detectTapGestures

                            showAnnotated = true
                            val minDisp = min(dispW, dispH).coerceAtLeast(1f)
                            var hitIdx = -1
                            var bestDist = Float.MAX_VALUE
                            for (i in editablePips.indices) {
                                val p = editablePips[i]
                                val px = offX + p.nx * dispW
                                val py = offY + p.ny * dispH
                                val hitRadius = max(20f, p.nr * minDisp * 1.65f)
                                val d = hypot(tapOffset.x - px, tapOffset.y - py)
                                if (d <= hitRadius && d < bestDist) {
                                    bestDist = d
                                    hitIdx = i
                                }
                            }

                            val currentVal = ScoreCalculator.parseScoreSafely(scoreText) ?: editablePips.size
                            if (hitIdx >= 0) {
                                editablePips.removeAt(hitIdx)
                                pipsEditedManually = true
                                val nextVal = (currentVal - 1).coerceAtLeast(0)
                                currentPhotoReading = nextVal
                                scoreText = nextVal.toString()
                            } else {
                                val defaultNr = if (editablePips.isNotEmpty()) {
                                    editablePips[editablePips.size / 2].nr
                                } else {
                                    0.020f
                                }
                                editablePips.add(NormalizedPip(nx = nx, ny = ny, nr = defaultNr))
                                pipsEditedManually = true
                                val nextVal = (currentVal + 1).coerceAtMost(GameConstants.MAX_SCORE)
                                currentPhotoReading = nextVal
                                scoreText = nextVal.toString()
                            }
                        }
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Foto capturada das pedras",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (showAnnotated && !isScanning) {
                        val numberPaint = remember {
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.parseColor("#00E676")
                                textAlign = Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                        }
                        val badgePaint = remember {
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.parseColor("#00E5FF")
                                isFakeBoldText = true
                            }
                        }
                        val bgRectPaint = remember {
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.argb(190, 0, 0, 0)
                                style = Paint.Style.FILL
                            }
                        }

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bw = bitmap.width.toFloat().coerceAtLeast(1f)
                            val bh = bitmap.height.toFloat().coerceAtLeast(1f)
                            val scale = min(size.width / bw, size.height / bh)
                            val dispW = bw * scale
                            val dispH = bh * scale
                            val offX = (size.width - dispW) * 0.5f
                            val offY = (size.height - dispH) * 0.5f
                            val minDisp = min(dispW, dispH).coerceAtLeast(1f)

                            // Caixas ciano das metades detectadas
                            scanResult?.halfBoxes?.forEach { box ->
                                val l = offX + box.left * dispW
                                val t = offY + box.top * dispH
                                val r = offX + box.right * dispW
                                val b = offY + box.bottom * dispH
                                drawRoundRect(
                                    color = Color(0xFF00E5FF),
                                    topLeft = Offset(l, t),
                                    size = Size((r - l).coerceAtLeast(2f), (b - t).coerceAtLeast(2f)),
                                    cornerRadius = CornerRadius(8f, 8f),
                                    style = Stroke(width = 2.5f)
                                )
                                if (!pipsEditedManually) {
                                    badgePaint.textSize = max(22f, minDisp * 0.042f)
                                    val tag = "${box.pips}"
                                    val tw = badgePaint.measureText(tag)
                                    val th = badgePaint.textSize
                                    val ty = (t + th + 4f).coerceAtMost(offY + dispH - 4f)
                                    drawContext.canvas.nativeCanvas.drawRoundRect(
                                        l + 2f,
                                        ty - th,
                                        l + tw + 12f,
                                        ty + 5f,
                                        6f,
                                        6f,
                                        bgRectPaint
                                    )
                                    drawContext.canvas.nativeCanvas.drawText(tag, l + 7f, ty, badgePaint)
                                }
                            }

                            // Círculos verdes numerados interativos
                            numberPaint.textSize = max(18f, minDisp * 0.032f)
                            editablePips.forEachIndexed { idx, pip ->
                                val cx = offX + pip.nx * dispW
                                val cy = offY + pip.ny * dispH
                                val rad = max(7f, pip.nr * minDisp * 1.15f)
                                drawCircle(
                                    color = Color(0xFF00E676),
                                    radius = rad,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.8f)
                                )
                                val lbl = (idx + 1).toString()
                                val ly = cy - rad - 4f
                                if (ly - numberPaint.textSize > offY) {
                                    val tw = numberPaint.measureText(lbl)
                                    drawContext.canvas.nativeCanvas.drawRoundRect(
                                        cx - tw * 0.65f,
                                        ly - numberPaint.textSize * 0.9f,
                                        cx + tw * 0.65f,
                                        ly + 3f,
                                        4f,
                                        4f,
                                        bgRectPaint
                                    )
                                    drawContext.canvas.nativeCanvas.drawText(lbl, cx, ly, numberPaint)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pipsEditedManually && scanResult != null) {
                    TextButton(
                        onClick = {
                            editablePips.clear()
                            editablePips.addAll(scanResult.normalizedPips)
                            scoreText = scanResult.totalPoints.toString()
                            pipsEditedManually = false
                        }
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restaurar automático")
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                TextButton(onClick = { showAnnotated = !showAnnotated }) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showAnnotated) "Ver foto limpa" else "Mostrar marcações")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isScanning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 20.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Analisando com ${selectedMode.label}...")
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
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = scanResult.message,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (scanResult.needsModelFile) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onPickTfLiteModel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (hasTfLiteModel) "Trocar modelo .tflite" else "Importar modelo .tflite")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                        contentPadding = PaddingValues(0.dp),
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
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "+1")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Somador rápido por toque (olhando a foto):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssistChip(
                        onClick = {
                            editablePips.clear()
                            pipsEditedManually = true
                            scoreText = "0"
                        },
                        label = { Text("Zerar", fontWeight = FontWeight.Bold) }
                    )
                    (1..12).forEach { value ->
                        AssistChip(
                            onClick = {
                                val current = ScoreCalculator.parseScoreSafely(scoreText) ?: 0
                                scoreText = (current + value).coerceAtMost(GameConstants.MAX_SCORE).toString()
                            },
                            label = { Text("+$value") }
                        )
                    }
                    if (doubleBlankPoints > 0) {
                        AssistChip(
                            onClick = {
                                val current = ScoreCalculator.parseScoreSafely(scoreText) ?: 0
                                scoreText = (current + doubleBlankPoints).coerceAtMost(GameConstants.MAX_SCORE).toString()
                            },
                            label = { Text("0-0 (+$doubleBlankPoints)", fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Verificação por múltiplas capturas (mínimo de 3 imagens + consenso por repetição)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        totalCaptures >= 3 && consensus != null -> MaterialTheme.colorScheme.primaryContainer
                        totalCaptures >= 3 -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = String.format(s.captureProgressFormat, totalCaptures),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = allReadings.mapIndexed { idx, v -> "#${idx + 1}: $v ${s.ptsSuffix}" }
                                .joinToString("  •  "),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val statusText = when {
                            totalCaptures < 3 -> s.needThreeCapturesMsg
                            consensus != null -> String.format(
                                s.consensusConfirmedFormat,
                                consensus.first,
                                consensus.second
                            )
                            else -> s.consensusPendingMsg
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.retakeCurrentPhotoBtn)
                    }
                    if (totalCaptures < 3) {
                        Button(
                            onClick = { onTakeNextCapture(currentPhotoReading) },
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = String.format(s.nextCaptureBtnFormat, totalCaptures + 1),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onTakeNextCapture(currentPhotoReading) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.extraCaptureBtn)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val finalScore = ScoreCalculator.parseScoreSafely(scoreText) ?: 0
                        onConfirmScore(finalScore)
                    },
                    enabled = totalCaptures >= 3,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.confirm, fontWeight = FontWeight.Bold)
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
            text = "Para fotografar e contar os pontos das pedras restantes, permita o acesso à câmera.",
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

/**
 * Rotaciona o frame conforme EXIF/sensor e recorta exatamente a região dentro da moldura guia,
 * eliminando objetos externos (pernas, piso, roupas, bordas da mesa) antes da contagem.
 */
private fun imageProxyToGuideCroppedBitmap(image: ImageProxy): Bitmap {
    val rawBitmap = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees.toFloat()
    val rotated = if (rotation == 0f) {
        rawBitmap
    } else {
        val matrix = Matrix().apply { postRotate(rotation) }
        val r = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        if (r !== rawBitmap) rawBitmap.recycle()
        r
    }

    val w = rotated.width
    val h = rotated.height
    val cropLeft = (w * GUIDE_LEFT_FRAC).roundToInt().coerceIn(0, (w - 32).coerceAtLeast(0))
    val cropTop = (h * GUIDE_TOP_FRAC).roundToInt().coerceIn(0, (h - 32).coerceAtLeast(0))
    val cropW = (w * (GUIDE_RIGHT_FRAC - GUIDE_LEFT_FRAC)).roundToInt().coerceIn(32, w - cropLeft)
    val cropH = (h * (GUIDE_BOTTOM_FRAC - GUIDE_TOP_FRAC)).roundToInt().coerceIn(32, h - cropTop)

    if (cropW <= 0 || cropH <= 0 || (cropW == w && cropH == h)) return rotated
    val cropped = Bitmap.createBitmap(rotated, cropLeft, cropTop, cropW, cropH)
    if (cropped !== rotated) rotated.recycle()
    return cropped
}
