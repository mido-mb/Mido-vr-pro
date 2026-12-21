package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.*
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.ImageUtils
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.VoidNavy

@Composable
fun rememberCameraPermissionState(): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        granted = isGranted
    }
    return granted to { launcher.launch(Manifest.permission.CAMERA) }
}

@Composable
fun LiveCameraBackground(
    modifier: Modifier = Modifier,
    lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    imageCapture: ImageCapture? = null, imageAnalysis: ImageAnalysis? = null, onHorizontalFovDeg: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.LaunchedEffect(lensFacing) { try { val cm = context.getSystemService(android.content.Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager; val facing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT else android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK; val camId = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) == facing }; if (camId != null) { val ch = cm.getCameraCharacteristics(camId); val focal = ch.get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull(); val phys = ch.get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE); if (focal != null && phys != null && focal > 0f) { val fovDeg = (2.0 * kotlin.math.atan(phys.width / (2.0 * focal)) * 57.29577951308232).toFloat(); if (fovDeg in 40f..110f) onHorizontalFovDeg?.invoke(fovDeg) } } } catch (_: Exception) { } }; val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lensFacing, lifecycleOwner, imageCapture, imageAnalysis) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                provider.unbindAll()
                if (imageCapture != null) {
                    if (imageAnalysis != null) provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture, imageAnalysis) else provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                } else {
                    if (imageAnalysis != null) provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis) else provider.bindToLifecycle(lifecycleOwner, selector, preview)
                }
            } catch (_: Exception) {
                // Gracefully display dark cyber backdrop when camera is absent
            }
        }, executor)

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    Box(modifier = modifier.background(VoidNavy)) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CameraPermissionGateBanner(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(VoidNavy, DeepNavy, VoidNavy))
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = TacticalSurface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            modifier = Modifier.padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Camera",
                    tint = ElectricCyan,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = stringResource(R.string.camera_permission_needed),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                    modifier = Modifier.testTag("grant_camera_button")
                ) {
                    Text(stringResource(R.string.grant_camera))
                }
            }
        }
    }
}

@Composable
fun PhotoCaptureDialog(
    title: String,
    isBodyMode: Boolean,
    onCapturedBase64: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val (hasPermission, requestPermission) = rememberCameraPermissionState()
    var lensFacing by remember {
        mutableIntStateOf(
            if (isBodyMode) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT
        )
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var captureError by remember { mutableStateOf<String?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val maxDim = if (isBodyMode) 300 else 180
            val b64 = ImageUtils.uriToCompressedBase64(context, uri, maxDimension = maxDim, jpegQuality = 60)
            if (b64 != null) {
                onCapturedBase64(b64)
                onDismiss()
            } else {
                captureError = "تعذر قراءة الصورة المختارة"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidNavy)
        ) {
            if (hasPermission) {
                LiveCameraBackground(
                    modifier = Modifier.fillMaxSize(),
                    lensFacing = lensFacing,
                    imageCapture = imageCapture
                )
                // Guide frame overlay
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val frameW = if (isBodyMode) 150.dp else 180.dp
                    val frameH = if (isBodyMode) 250.dp else 180.dp
                    Box(
                        modifier = Modifier
                            .size(width = frameW, height = frameH)
                            .border(
                                width = 2.dp,
                                color = ElectricCyan.copy(alpha = 0.85f),
                                shape = if (isBodyMode) RoundedCornerShape(24.dp) else CircleShape
                            )
                    )
                }
            } else {
                CameraPermissionGateBanner(onRequestPermission = requestPermission)
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricCyan
                )
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    }
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                }
            }

            // Bottom controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                captureError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("من المعرض", color = Color.White)
                    }

                    if (hasPermission) {
                        Button(
                            onClick = {
                                val executor = ContextCompat.getMainExecutor(context)
                                imageCapture.takePicture(
                                    executor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            try {
                                                val bmp = imageProxyToBitmap(image)
                                                val rotated = ImageUtils.rotateBitmap(
                                                    bmp,
                                                    image.imageInfo.rotationDegrees.toFloat()
                                                )
                                                val maxDim = if (isBodyMode) 300 else 180
                                                val b64 = ImageUtils.bitmapToCompressedBase64(
                                                    rotated,
                                                    maxDimension = maxDim,
                                                    jpegQuality = 58
                                                )
                                                onCapturedBase64(b64)
                                                onDismiss()
                                            } catch (_: Exception) {
                                                captureError = "تعذر حفظ الصورة"
                                            } finally {
                                                image.close()
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            captureError = "فشل الالتقاط، حاول مجدداً"
                                        }
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = VoidNavy
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .testTag("capture_shutter_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Capture")
                            Spacer(Modifier.width(8.dp))
                            Text("التقاط الآن")
                        }
                    }
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
