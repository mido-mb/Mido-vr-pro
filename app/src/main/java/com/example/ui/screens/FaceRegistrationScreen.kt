package com.example.ui.screens

import android.graphics.Bitmap
import android.util.Base64
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.face.FaceIdentity
import com.example.ui.components.LiveCameraBackground
import com.example.ui.components.rememberCameraPermissionState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Face registration: consent -> front + slight left/right captures with
 * quality gates. The original photo stays owner-only/private; only the
 * numeric template is shared with room participants for match identification.
 */
@Composable
fun FaceRegistrationScreen(
    onComplete: (photoBase64: String, template: String) -> Unit,
    onSkip: () -> Unit,
    isUpdate: Boolean = false
) {
    val context = LocalContext.current
    val (hasPermission, requestPermission) = rememberCameraPermissionState()
    var consented by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) }
    var guidance by remember { mutableStateOf("ضع وجهك داخل الإطار") }
    var qualityOk by remember { mutableStateOf(false) }
    var latestTemplate by remember { mutableStateOf<FloatArray?>(null) }
    var latestYaw by remember { mutableFloatStateOf(0f) }
    var firstSideYaw by remember { mutableStateOf<Float?>(null) }
    var photoBase64 by remember { mutableStateOf("") }
    var capturing by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    val templates = remember { mutableStateListOf<FloatArray>() }
    val stepState = rememberUpdatedState(step)
    val firstSideState = rememberUpdatedState(firstSideYaw)
    val imageCapture = remember { ImageCapture.Builder().build() }
    val detector = remember {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setMinFaceSize(0.25f)
                .build()
        )
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { detector.close(); executor.shutdown() } }
    val analysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build().also { useCase ->
                useCase.setAnalyzer(executor) { proxy ->
                    val media = proxy.image
                    if (media == null) { proxy.close(); return@setAnalyzer }
                    var brightness = 0f; var sharpness = 0f
                    try {
                        val buffer = proxy.planes[0].buffer.duplicate()
                        var sum = 0L; var diff = 0L; var count = 0; var prev = -1
                        var i = 0
                        while (i < buffer.remaining()) {
                            val v = buffer.get(i).toInt() and 0xFF
                            sum += v; if (prev >= 0) diff += abs(v - prev)
                            prev = v; count++; i += 16
                        }
                        if (count > 0) { brightness = sum.toFloat() / count; sharpness = diff.toFloat() / count }
                    } catch (_: Exception) { }
                    val rotation = proxy.imageInfo.rotationDegrees
                    val input = InputImage.fromMediaImage(media, rotation)
                    val w = if (rotation == 90 || rotation == 270) proxy.height else proxy.width
                    val h = if (rotation == 90 || rotation == 270) proxy.width else proxy.height
                    detector.process(input)
                        .addOnSuccessListener { faces ->
                            when {
                                faces.isEmpty() -> { qualityOk = false; guidance = "لم يتم العثور على وجه: قرّب وجهك من الكاميرا" }
                                faces.size > 1 -> { qualityOk = false; guidance = "يوجد أكثر من وجه: ابقَ وحدك أمام الكاميرا" }
                                else -> {
                                    val face = faces[0]
                                    val q = FaceIdentity.quality(face, w, h, stepState.value, firstSideState.value, brightness, sharpness)
                                    guidance = q.guidance
                                    qualityOk = q.ok
                                    latestYaw = face.headEulerAngleY
                                    if (q.ok) latestTemplate = FaceIdentity.template(face)
                                }
                            }
                        }
                        .addOnFailureListener { qualityOk = false; guidance = "حدث خطأ في الكشف: حاول مجدداً" }
                        .addOnCompleteListener { proxy.close() }
                }
            }
    }
    LaunchedEffect(templates.size) {
        if (templates.size >= 3 && !finished) {
            finished = true
            onComplete(photoBase64, FaceIdentity.encode(templates.toList()))
        }
    }
    fun advance() {
        val t = latestTemplate ?: return
        templates.add(t)
        if (step == 1) firstSideYaw = latestYaw
        qualityOk = false; latestTemplate = null; capturing = false
        if (step < 2) step++
    }
    if (!consented) {
        Column(
            Modifier.fillMaxSize().background(Color(0xFF0B1220)).padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(if (isUpdate) "تحديث تسجيل الوجه" else "تسجيل وجهك", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Text(
                "سنلتقط 3 صور بالكاميرا الأمامية: وجه أمامي ثم إمالة بسيطة لليمين واليسار، حتى يتعرّف هاتف خصمك عليك أثناء المباراة بدقة أكبر.\n\n" +
                "الخصوصية: صورة وجهك الأصلية خاصة بك وحدك ولا تظهر أبداً للاعبين الآخرين. ما يُشارك مع لاعبي الغرفة فقط هو قالب رقمي (أرقام لمعالم ونِسب الوجه) لتمييزك أثناء المباراة، بدون صورتك وبدون بريدك. يمكنك إعادة التسجيل أو حذف التسجيل في أي وقت من الإعدادات.\n\n" +
                "ملاحظة: التعرّف تقريبي ويعتمد على الإضاءة والزاوية، وقد يظهر الخصم كغير معروف بدلاً من تسمية خاطئة.",
                color = Color(0xFFD6E4FF), fontSize = 16.sp, lineHeight = 24.sp
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = { consented = true; if (!hasPermission) requestPermission() }, modifier = Modifier.fillMaxWidth()) {
                Text("أوافق وأبدأ التسجيل")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text("لاحقاً", color = Color.White) }
        }
        return
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            LiveCameraBackground(
                modifier = Modifier.fillMaxSize(),
                lensFacing = CameraSelector.LENS_FACING_FRONT,
                imageCapture = imageCapture,
                imageAnalysis = analysis
            )
        }
        Box(
            Modifier.align(Alignment.Center).size(width = 250.dp, height = 330.dp)
                .border(3.dp, if (qualityOk) Color(0xFF35E0A1) else Color.White, CircleShape)
        )
        Column(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(20.dp)
                .background(Color(0xCC0B1220), RoundedCornerShape(16.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("تسجيل الوجه ${minOf(step + 1, 3)} / 3", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                when (step) { 0 -> "انظر مباشرة إلى الكاميرا"; 1 -> "أدر وجهك قليلاً إلى أحد الجانبين"; else -> "أدر وجهك قليلاً إلى الجانب الآخر" },
                color = Color(0xFF9FD8FF), fontSize = 16.sp
            )
            Text(guidance, color = if (qualityOk) Color(0xFF35E0A1) else Color(0xFFFFD166), fontSize = 16.sp)
            if (!hasPermission) Text("نحتاج إذن الكاميرا للتسجيل", color = Color.White)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!hasPermission) {
                Button(onClick = requestPermission, modifier = Modifier.fillMaxWidth()) { Text("السماح بالكاميرا") }
            } else {
                Button(
                    enabled = qualityOk && !capturing && !finished,
                    onClick = {
                        if (step == 0 && photoBase64.isEmpty()) {
                            capturing = true
                            imageCapture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        try { photoBase64 = compressFacePhoto(image.toBitmap()) } catch (_: Exception) { }
                                        image.close(); advance()
                                    }
                                    override fun onError(exception: ImageCaptureException) { advance() }
                                }
                            )
                        } else advance()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (capturing) "جارٍ الالتقاط…" else "التقاط") }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = {
                    templates.clear(); step = 0; firstSideYaw = null; photoBase64 = ""; qualityOk = false; finished = false
                }) { Text("إعادة", color = Color.White) }
                OutlinedButton(onClick = onSkip) { Text("إلغاء", color = Color.White) }
            }
        }
    }
}

private fun compressFacePhoto(bitmap: Bitmap): String {
    val maxSide = 480
    val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
    val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
