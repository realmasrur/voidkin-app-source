package world.voidkin.app.ui.components

import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.SoftBlueLight
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

@Composable
fun CameraQrScanner(
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val lastDetectedAt = remember { AtomicLong(0L) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { analysisExecutor.shutdown() }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0B1220))
            .testTag("camera_qr_preview")
    ) {
        if (cameraError == null) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        runCatching {
                            val cameraProvider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            @Suppress("DEPRECATION")
                            val analysis = ImageAnalysis.Builder()
                                .setTargetResolution(Size(640, 480))
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { imageAnalysis ->
                                    val analyzer = ZxingQrAnalyzer { decoded ->
                                        val now = System.currentTimeMillis()
                                        if (now - lastDetectedAt.get() > 2200L) {
                                            lastDetectedAt.set(now)
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                onQrDetected(decoded)
                                            }
                                        }
                                    }
                                    imageAnalysis.setAnalyzer(analysisExecutor, analyzer)
                                }

                            cameraProvider.unbindAll()
                            cameraRef = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        }.onFailure { err ->
                            cameraError = err.localizedMessage ?: "Camera preview unavailable"
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Camera preview unavailable on this device. Paste a token address or Solana Pay link below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.8f)
                )
            }
        }

        // Minimalist corner viewfinder overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxSize = (size.minDimension * 0.62f).coerceAtMost(210.dp.toPx())
            val left = (size.width - boxSize) / 2f
            val top = (size.height - boxSize) / 2f
            val cornerLen = 26.dp.toPx()
            val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)

            // Subtle frame guide
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(boxSize, boxSize),
                cornerRadius = CornerRadius(18.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            val right = left + boxSize
            val bottom = top + boxSize
            // Top-left
            drawLine(SoftBlueLight, Offset(left, top + cornerLen), Offset(left, top), stroke.width, StrokeCap.Round)
            drawLine(SoftBlueLight, Offset(left, top), Offset(left + cornerLen, top), stroke.width, StrokeCap.Round)
            // Top-right
            drawLine(SoftBlueLight, Offset(right - cornerLen, top), Offset(right, top), stroke.width, StrokeCap.Round)
            drawLine(SoftBlueLight, Offset(right, top), Offset(right, top + cornerLen), stroke.width, StrokeCap.Round)
            // Bottom-left
            drawLine(SoftBlueLight, Offset(left, bottom - cornerLen), Offset(left, bottom), stroke.width, StrokeCap.Round)
            drawLine(SoftBlueLight, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke.width, StrokeCap.Round)
            // Bottom-right
            drawLine(SoftBlueLight, Offset(right - cornerLen, bottom), Offset(right, bottom), stroke.width, StrokeCap.Round)
            drawLine(SoftBlueLight, Offset(right, bottom - cornerLen), Offset(right, bottom), stroke.width, StrokeCap.Round)
        }

        // Torch button
        if (cameraRef?.cameraInfo?.hasFlashUnit() == true) {
            IconButton(
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    cameraRef?.cameraControl?.enableTorch(next)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .testTag("camera_torch_button")
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = if (torchEnabled) "Turn off flashlight" else "Turn on flashlight",
                    tint = PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            color = Color.Black.copy(alpha = 0.48f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "Point at token QR or Solana Pay code",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

private class ZxingQrAnalyzer(
    private val onDecoded: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to false
            )
        )
    }

    override fun analyze(image: ImageProxy) {
        try {
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)
            val source = PlanarYUVLuminanceSource(
                data,
                plane.rowStride,
                image.height,
                0,
                0,
                image.width,
                image.height,
                false
            )
            val binary = BinaryBitmap(HybridBinarizer(source))
            val result = reader.decodeWithState(binary)
            val text = result?.text?.trim()
            if (!text.isNullOrEmpty()) {
                onDecoded(text)
            }
        } catch (_: Exception) {
            // No QR code found in this frame
        } finally {
            reader.reset()
            image.close()
        }
    }
}
