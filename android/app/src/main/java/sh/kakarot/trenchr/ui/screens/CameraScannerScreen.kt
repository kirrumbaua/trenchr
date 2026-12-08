package sh.kakarot.trenchr.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import sh.kakarot.trenchr.domain.ShareExtractor
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.ScanFrameIcon
import sh.kakarot.trenchr.ui.theme.TrenchrColors
import sh.kakarot.trenchr.util.Haptics

/**
 * Native CameraX + On-Device ML Kit QR & OCR Lens.
 * Point at any Solana Pay/Blink QR code, laptop chart, tweet, or `.skr` domain -> instant haptic
 * lock -> jumps straight onto the live Exit-Liquidity Radar or Wallet Watch view.
 */
@Composable
fun CameraScannerScreen(
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    onDetected: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var liveHint by remember { mutableStateOf("Point at any Solana QR, CA, chart, or .skr") }

    val actuallyGranted = hasCameraPermission || ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black),
    ) {
        if (actuallyGranted) {
            LiveCameraPreview(
                lifecycleOwner = lifecycleOwner,
                onCameraBound = { boundCamera = it },
                onTokenLocked = { hit ->
                    Haptics.detent(context)
                    onDetected(hit)
                },
                onScanStatus = { status -> liveHint = status },
            )

            // Crisp monochrome corner-bracket viewfinder overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frameSize = size.minDimension * 0.68f
                val left = (size.width - frameSize) / 2f
                val top = (size.height - frameSize) / 2.25f
                val right = left + frameSize
                val bottom = top + frameSize
                val arm = 34.dp.toPx()
                val sw = 2.5.dp.toPx()
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val corners = listOf(
                    Path().apply { moveTo(left, top + arm); lineTo(left, top); lineTo(left + arm, top) },
                    Path().apply { moveTo(right - arm, top); lineTo(right, top); lineTo(right, top + arm) },
                    Path().apply { moveTo(left, bottom - arm); lineTo(left, bottom); lineTo(left + arm, bottom) },
                    Path().apply { moveTo(right - arm, bottom); lineTo(right, bottom); lineTo(right, bottom - arm) },
                )
                corners.forEach { drawPath(it, color = Color.White, style = stroke) }
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = Offset(left + 16.dp.toPx(), (top + bottom) / 2f),
                    end = Offset(right - 16.dp.toPx(), (top + bottom) / 2f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        } else {
            // Permission fallback with zero dead-end (Grant Camera OR Pick Screenshot)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    ScanFrameIcon(color = TrenchrColors.White, size = 30.dp)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Live Token & QR Lens",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TrenchrColors.White,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Allow camera access to scan Solana QR codes, contract addresses, or laptop charts in one tap. Everything runs on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrenchrColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TrenchrColors.White)
                        .clickable(onClick = onRequestPermission)
                        .semantics {
                            contentDescription = "Allow camera access"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Allow camera",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrenchrColors.Black,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickFromGallery)
                        .semantics {
                            contentDescription = "Scan screenshot from gallery"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Scan screenshot instead",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrenchrColors.White,
                    )
                }
            }
        }

        // Top controls bar (all >= 48x48dp touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable(onClick = onClose)
                    .semantics {
                        contentDescription = "Close scanner"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                CloseGlyphIcon(color = TrenchrColors.White, size = 18.dp)
            }

            if (actuallyGranted) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (torchEnabled) TrenchrColors.White else Color.Black.copy(alpha = 0.58f)
                        )
                        .clickable {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        }
                        .padding(horizontal = 16.dp)
                        .semantics {
                            contentDescription = if (torchEnabled) "Turn flash off" else "Turn flash on"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (torchEnabled) "Flash on" else "Flash",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (torchEnabled) TrenchrColors.Black else TrenchrColors.White,
                    )
                }
            }
        }

        // Thumb-zone bottom bar with live status + Gallery fallback
        if (actuallyGranted) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = liveHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrenchrColors.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickFromGallery)
                        .semantics {
                            contentDescription = "Pick chart screenshot from gallery"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Pick screenshot from gallery",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrenchrColors.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun LiveCameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCameraBound: (Camera) -> Unit,
    onTokenLocked: (String) -> Unit,
    onScanStatus: (String) -> Unit,
) {
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val delivered = remember { AtomicBoolean(false) }
    val lastOcrMs = remember { AtomicLong(0L) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { barcodeScanner.close() }
            runCatching { textRecognizer.close() }
            runCatching { executor.shutdown() }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                runCatching {
                    val cameraProvider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analysis.setAnalyzer(executor) { imageProxy ->
                        if (delivered.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val input = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees,
                        )
                        barcodeScanner.process(input)
                            .addOnSuccessListener { barcodes ->
                                if (delivered.get()) return@addOnSuccessListener
                                for (code in barcodes) {
                                    val raw = code.rawValue.orEmpty().trim()
                                    if (raw.isBlank()) continue
                                    val skr = ShareExtractor.extractSkrDomain(raw)
                                    val token = ShareExtractor.extractTokenQuery(raw)
                                    val hit = skr ?: token
                                    if (hit != null && delivered.compareAndSet(false, true)) {
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            onTokenLocked(hit)
                                        }
                                        return@addOnSuccessListener
                                    }
                                }
                                // Fallback to throttled on-device OCR every 450ms for laptop charts / CAs
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastOcrMs.get() >= 450L) {
                                    lastOcrMs.set(now)
                                    textRecognizer.process(input)
                                        .addOnSuccessListener { visionText ->
                                            if (delivered.get()) return@addOnSuccessListener
                                            val rawText = visionText.text
                                            val skr = ShareExtractor.extractSkrDomain(rawText)
                                            val strictCa = ShareExtractor.extractClipboardMint(rawText)?.mint
                                            val tokenHit = skr ?: strictCa ?: ShareExtractor.extractTokenQuery(rawText)
                                            if (tokenHit != null && delivered.compareAndSet(false, true)) {
                                                ContextCompat.getMainExecutor(ctx).execute {
                                                    onTokenLocked(tokenHit)
                                                }
                                            }
                                        }
                                        .addOnCompleteListener { imageProxy.close() }
                                } else {
                                    imageProxy.close()
                                }
                            }
                            .addOnFailureListener { imageProxy.close() }
                    }

                    cameraProvider.unbindAll()
                    val cam = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                    onCameraBound(cam)
                }.onFailure {
                    onScanStatus("Camera unavailable on this device — pick a screenshot below")
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
    )
}
