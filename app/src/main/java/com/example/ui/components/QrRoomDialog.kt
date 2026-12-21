package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.camera.core.ImageAnalysis
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors

fun generateRoomQrBitmap(roomCode: String, sizePx: Int = 360): Bitmap? {
    return try {
        val payload = "MIDO:${roomCode.trim().uppercase()}"
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bmp
    } catch (_: Exception) {
        null
    }
}

fun parseRoomCodeFromQr(raw: String): String? {
    val clean = raw.trim().uppercase()
    val extracted = if (clean.startsWith("MIDO:")) clean.removePrefix("MIDO:") else clean
    val alnum = extracted.filter { it.isLetterOrDigit() }
    return alnum.takeIf { it.length in 4..10 }
}

@Composable
fun RoomQrCodeBadge(
    roomCode: String,
    modifier: Modifier = Modifier,
    qrSize: Dp = 86.dp
) {
    val bmp = remember(roomCode) { generateRoomQrBitmap(roomCode, 320)?.asImageBitmap() }
    if (bmp != null) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, ElectricCyan),
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Image(
                    bitmap = bmp,
                    contentDescription = "QR $roomCode",
                    modifier = Modifier.size(qrSize)
                )
                Text(
                    "امسح للدخول",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoidNavy,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun QrRoomScannerDialog(
    onCodeScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val (hasCamera, requestCamera) = rememberCameraPermissionState()
    var handled by remember { mutableStateOf(false) }

    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(scanner) {
        onDispose {
            scanner.close()
            executor.shutdown()
        }
    }

    val analysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build().also { useCase ->
                useCase.setAnalyzer(executor) { proxy ->
                    val media = proxy.image
                    if (media == null || handled) {
                        proxy.close()
                    } else {
                        val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                if (handled) return@addOnSuccessListener
                                for (barcode in barcodes) {
                                    val code = barcode.rawValue?.let(::parseRoomCodeFromQr)
                                    if (code != null) {
                                        handled = true
                                        onCodeScanned(code)
                                        break
                                    }
                                }
                            }
                            .addOnCompleteListener { proxy.close() }
                    }
                }
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = TacticalSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, ElectricCyan),
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(320.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (hasCamera) {
                    LiveCameraBackground(
                        modifier = Modifier.fillMaxSize(),
                        imageAnalysis = analysis
                    )
                    // Center aiming frame
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(168.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(2.5.dp, ElectricCyan, RoundedCornerShape(18.dp))
                    )
                } else {
                    CameraPermissionGateBanner(onRequestPermission = requestCamera)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoidNavy.copy(alpha = 0.78f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.QrCodeScanner, null, tint = ElectricCyan)
                        Column {
                            Text("مسح رمز QR للغرفة", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("وجّه الكاميرا نحو رمز الغرفة لدى صديقك", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(1.dp).align(Alignment.BottomCenter))
            }
        }
    }
}
