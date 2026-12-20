package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Privacy for registered body scans.
 * The face is pixelated and covered with a visor band before a body image
 * is shared with other players. Identification uses a non-face descriptor:
 * body proportions plus average clothes colours in body zones and the
 * head/shoulder shape ratio, so an opponent device can distinguish players
 * without ever receiving or showing their face.
 */
fun hideFaceInBodyPhoto(base64: String, bounds: String = ""): String {
    if (base64.isBlank()) return base64
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return base64
        val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = bmp.width
        val h = bmp.height
        val head = parseHeadBounds(bounds)
        val left = (w * (head?.get(0) ?: 0.28f)).toInt().coerceIn(0, w - 1)
        val right = (w * (head?.get(2) ?: 0.72f)).toInt().coerceIn(left + 1, w)
        val top = (h * (head?.get(1) ?: 0.01f)).toInt().coerceIn(0, h - 1)
        val bottom = (h * (head?.get(3) ?: 0.27f)).toInt().coerceIn(top + 1, h)
        if (right > left && bottom > top) {
            val face = Bitmap.createBitmap(bmp, left, top, right - left, bottom - top)
            val tiny = Bitmap.createScaledBitmap(face, 8, 8, true)
            val canvas = Canvas(bmp)
            val paint = Paint().apply { isFilterBitmap = false }
            canvas.drawBitmap(tiny, null, Rect(left, top, right, bottom), paint)
            val visor = Paint().apply { color = 0xE6101420.toInt() }
            val visorTop = top + ((bottom - top) * 0.34f).toInt()
            val visorBottom = top + ((bottom - top) * 0.62f).toInt()
            canvas.drawRect(left.toFloat(), visorTop.toFloat(), right.toFloat(), visorBottom.toFloat(), visor)
        }
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        base64
    }
}

private fun zoneAverage(bmp: Bitmap, y0: Float, y1: Float): IntArray {
    val x0 = (bmp.width * 0.22f).toInt()
    val x1 = max(x0 + 1, (bmp.width * 0.78f).toInt())
    val yy0 = (bmp.height * y0).toInt()
    val yy1 = max(yy0 + 1, (bmp.height * y1).toInt())
    var r = 0L; var g = 0L; var b = 0L; var n = 0L
    var y = yy0
    while (y < min(yy1, bmp.height)) {
        var x = x0
        while (x < min(x1, bmp.width)) {
            val p = bmp.getPixel(x, y)
            r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF; n++
            x += 6
        }
        y += 6
    }
    if (n == 0L) return intArrayOf(0, 0, 0)
    return intArrayOf((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
}

/** Descriptor from body/clothes/head-shoulder shape. Contains no face image. */
fun bodySignature(base64: String): String {
    if (base64.isBlank()) return ""
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return ""
        val zones = listOf(0.20f to 0.34f, 0.34f to 0.58f, 0.58f to 0.82f, 0.82f to 1.0f)
        val parts = zones.map { (a, b) -> zoneAverage(bmp, a, b).joinToString(",") }
        val ratio = ((bmp.width * 100) / max(1, bmp.height)).toString()
        (parts + ratio).joinToString("|")
    } catch (e: Exception) {
        ""
    }
}

data class BodyIdentification(val identified: Boolean, val signature: String, val bounds: String, val confidence: Float)

fun parseHeadBounds(bounds: String): FloatArray? {
    val p = bounds.split(",").mapNotNull { it.toFloatOrNull() }
    if (p.size < 8) return null
    return floatArrayOf(p[4].coerceIn(0f, 1f), p[5].coerceIn(0f, 1f), p[6].coerceIn(0f, 1f), p[7].coerceIn(0f, 1f))
}

private fun sampleColor(bmp: Bitmap, cx: Float, cy: Float): IntArray {
    var r = 0; var g = 0; var b = 0; var n = 0
    for (dx in -4..4 step 2) for (dy in -4..4 step 2) {
        val x = (cx.toInt() + dx).coerceIn(0, bmp.width - 1)
        val y = (cy.toInt() + dy).coerceIn(0, bmp.height - 1)
        val c = bmp.getPixel(x, y); r += android.graphics.Color.red(c); g += android.graphics.Color.green(c); b += android.graphics.Color.blue(c); n++
    }
    return intArrayOf(r / n, g / n, b / n)
}

/** On-device ML Kit pose identification. The photo never leaves the device for this. */
suspend fun identifyBodyPhoto(base64: String): BodyIdentification {
    if (base64.isBlank()) return BodyIdentification(false, "", "", 0f)
    val fallback = BodyIdentification(false, bodySignature(base64), "", 0f)
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return fallback
        val detector = PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE).build())
        val pose = try { suspendCancellableCoroutine<Pose?> { cont -> detector.process(InputImage.fromBitmap(bmp, 0)).addOnSuccessListener { if (cont.isActive) cont.resume(it) }.addOnFailureListener { if (cont.isActive) cont.resume(null) } } } finally { detector.close() }
        if (pose == null) return fallback
        fun lm(type: Int) = pose.getPoseLandmark(type)?.takeIf { it.inFrameLikelihood >= 0.5f }
        val ls = lm(PoseLandmark.LEFT_SHOULDER); val rs = lm(PoseLandmark.RIGHT_SHOULDER)
        val lh = lm(PoseLandmark.LEFT_HIP); val rh = lm(PoseLandmark.RIGHT_HIP)
        if (ls == null || rs == null || lh == null || rh == null) return fallback
        val pts = pose.allPoseLandmarks.filter { it.inFrameLikelihood >= 0.5f }
        if (pts.size < 8) return fallback
        val w = bmp.width.toFloat(); val h = bmp.height.toFloat()
        val bodyL = ((pts.minOf { it.position.x } / w) - 0.03f).coerceIn(0f, 1f)
        val bodyT = ((pts.minOf { it.position.y } / h) - 0.03f).coerceIn(0f, 1f)
        val bodyR = ((pts.maxOf { it.position.x } / w) + 0.03f).coerceIn(0f, 1f)
        val bodyB = ((pts.maxOf { it.position.y } / h) + 0.03f).coerceIn(0f, 1f)
        val shoulderW = abs(ls.position.x - rs.position.x)
        val headPts = listOfNotNull(lm(PoseLandmark.NOSE), lm(PoseLandmark.LEFT_EYE), lm(PoseLandmark.RIGHT_EYE), lm(PoseLandmark.LEFT_EAR), lm(PoseLandmark.RIGHT_EAR))
        val headCx = if (headPts.isEmpty()) (ls.position.x + rs.position.x) / 2f else headPts.map { it.position.x }.average().toFloat()
        val headCy = if (headPts.isEmpty()) min(ls.position.y, rs.position.y) - shoulderW * 0.45f else headPts.map { it.position.y }.average().toFloat()
        val headHalfW = max(shoulderW * 0.34f, w * 0.07f); val headHalfH = max(shoulderW * 0.42f, h * 0.06f)
        val headL = ((headCx - headHalfW) / w).coerceIn(0f, 1f); val headT = ((headCy - headHalfH) / h).coerceIn(0f, 1f)
        val headR = ((headCx + headHalfW) / w).coerceIn(0f, 1f); val headB = ((headCy + headHalfH) / h).coerceIn(0f, 1f)
        val torso = sampleColor(bmp, (ls.position.x + rs.position.x + lh.position.x + rh.position.x) / 4f, (ls.position.y + rs.position.y + lh.position.y + rh.position.y) / 4f)
        val lk = lm(PoseLandmark.LEFT_KNEE); val rk = lm(PoseLandmark.RIGHT_KNEE)
        val legY = if (lk != null && rk != null) (lh.position.y + rh.position.y + lk.position.y + rk.position.y) / 4f else (lh.position.y + rh.position.y) / 2f + h * 0.12f
        val legs = sampleColor(bmp, (lh.position.x + rh.position.x) / 2f, legY)
        val bodyH = max(1f, (bodyB - bodyT) * h)
        val values = listOf(torso[0] / 16, torso[1] / 16, torso[2] / 16, legs[0] / 16, legs[1] / 16, legs[2] / 16, (shoulderW / bodyH * 100).toInt(), (abs(lh.position.x - rh.position.x) / max(1f, shoulderW) * 100).toInt())
        var hash = 2166136261L
        values.forEach { v -> hash = hash xor (v.toLong() and 0xffL); hash = (hash * 16777619L) and 0xffffffffL }
        val hex = hash.toString(16).uppercase().padStart(8, '0')
        val signature = "ID-" + hex.substring(0, 4) + "-" + hex.substring(4, 8)
        val bounds = String.format(java.util.Locale.US, "%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f", bodyL, bodyT, bodyR, bodyB, headL, headT, headR, headB)
        val confidence = listOf(ls, rs, lh, rh).map { it.inFrameLikelihood }.average().toFloat()
        BodyIdentification(true, signature, bounds, confidence)
    } catch (e: Exception) { fallback }
}

fun bodySignatureSimilarity(a: String, b: String): Double {
    if (a.isBlank() || b.isBlank()) return 0.0
    val av = a.replace('|', ',').split(',').mapNotNull { it.toDoubleOrNull() }
    val bv = b.replace('|', ',').split(',').mapNotNull { it.toDoubleOrNull() }
    if (av.isEmpty() || av.size != bv.size) return 0.0
    var diff = 0.0
    for (i in av.indices) diff += abs(av[i] - bv[i])
    val maxDiff = av.size * 255.0
    return (1.0 - (diff / maxDiff)).coerceIn(0.0, 1.0)
}
