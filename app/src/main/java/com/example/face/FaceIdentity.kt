package com.example.face

import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceLandmark
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * On-device face-feature template from ML Kit landmarks/contours.
 * HONEST LIMIT: ML Kit gives geometry (landmarks/contours), not a true identity
 * embedding. Matching is therefore best-effort ONLY among registered room
 * players, with a strict distance + margin gate and an "unknown" fallback.
 * It must never be presented as perfect identification.
 */
data class FaceQuality(val ok: Boolean, val guidance: String)
data class FaceMatch(val uid: String, val confidence: Float, val distance: Float, val margin: Float)

object FaceIdentity {
    const val MAX_DISTANCE = 0.115f
    const val MIN_MARGIN = 0.028f
    const val MIN_CONFIDENCE = 0.48f

    private val landmarkTypes = intArrayOf(
        FaceLandmark.LEFT_EYE, FaceLandmark.RIGHT_EYE, FaceLandmark.NOSE_BASE,
        FaceLandmark.MOUTH_LEFT, FaceLandmark.MOUTH_RIGHT, FaceLandmark.MOUTH_BOTTOM,
        FaceLandmark.LEFT_CHEEK, FaceLandmark.RIGHT_CHEEK,
        FaceLandmark.LEFT_EAR, FaceLandmark.RIGHT_EAR
    )
    private val contourSpec = listOf(
        FaceContour.FACE to 16, FaceContour.LEFT_EYE to 6, FaceContour.RIGHT_EYE to 6,
        FaceContour.LEFT_EYEBROW_TOP to 5, FaceContour.RIGHT_EYEBROW_TOP to 5,
        FaceContour.NOSE_BRIDGE to 4, FaceContour.NOSE_BOTTOM to 5,
        FaceContour.UPPER_LIP_TOP to 8, FaceContour.LOWER_LIP_BOTTOM to 6
    )

    fun template(face: Face): FloatArray? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
        val mouthL = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position ?: return null
        val mouthR = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position ?: return null
        val cx = (leftEye.x + rightEye.x) / 2f
        val cy = (leftEye.y + rightEye.y) / 2f
        val dx = rightEye.x - leftEye.x
        val dy = rightEye.y - leftEye.y
        val scale = sqrt(dx * dx + dy * dy)
        if (scale < 8f) return null
        val angle = atan2(dy, dx)
        val ca = cos(-angle); val sa = sin(-angle)
        fun norm(x: Float, y: Float): Pair<Float, Float> {
            val px = (x - cx) / scale; val py = (y - cy) / scale
            return (px * ca - py * sa) to (px * sa + py * ca)
        }
        val out = ArrayList<Float>(180)
        for (type in landmarkTypes) {
            val p = face.getLandmark(type)?.position
            val n = if (p != null) norm(p.x, p.y) else norm(cx, cy)
            out.add(n.first); out.add(n.second)
        }
        for ((type, count) in contourSpec) {
            val pts = face.getContour(type)?.points.orEmpty()
            for (i in 0 until count) {
                val p = if (pts.isEmpty()) null else pts[(i * pts.size / count).coerceAtMost(pts.size - 1)]
                val n = if (p != null) norm(p.x, p.y) else norm(cx, cy)
                out.add(n.first); out.add(n.second)
            }
        }
        fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float {
            val ddx = (ax - bx) / scale; val ddy = (ay - by) / scale
            return sqrt(ddx * ddx + ddy * ddy)
        }
        val box = face.boundingBox
        out.add(box.width() / scale); out.add(box.height() / scale)
        out.add(dist(nose.x, nose.y, cx, cy))
        out.add(dist(mouthL.x, mouthL.y, mouthR.x, mouthR.y))
        out.add(dist((mouthL.x + mouthR.x) / 2f, (mouthL.y + mouthR.y) / 2f, cx, cy))
        out.add(dist(nose.x, nose.y, (mouthL.x + mouthR.x) / 2f, (mouthL.y + mouthR.y) / 2f))
        out.add(dist(leftEye.x, leftEye.y, mouthL.x, mouthL.y))
        out.add(dist(rightEye.x, rightEye.y, mouthR.x, mouthR.y))
        return out.toFloatArray()
    }

    fun average(templates: List<FloatArray>): FloatArray {
        val size = templates.first().size
        val avg = FloatArray(size)
        for (t in templates) for (i in 0 until size) avg[i] += t[i] / templates.size
        return avg
    }

    fun encode(templates: List<FloatArray>): String {
        if (templates.isEmpty()) return ""
        val all = listOf(average(templates)) + templates
        return all.joinToString(";") { t -> t.joinToString(",") { String.format(Locale.US, "%.4f", it) } }
    }

    fun decode(encoded: String): List<FloatArray> =
        encoded.split(";").filter { it.isNotBlank() }.mapNotNull { part ->
            val values = part.split(",").mapNotNull { it.toFloatOrNull() }
            if (values.size < 40) null else values.toFloatArray()
        }

    fun distance(a: FloatArray, b: FloatArray): Float {
        val n = minOf(a.size, b.size)
        if (n == 0) return Float.MAX_VALUE
        var sum = 0.0
        for (i in 0 until n) { val d = (a[i] - b[i]).toDouble(); sum += d * d }
        return sqrt(sum / n).toFloat()
    }

    fun bestDistance(live: FloatArray, encoded: String): Float =
        decode(encoded).minOfOrNull { distance(live, it) } ?: Float.MAX_VALUE

    fun identify(live: FloatArray, candidates: Map<String, String>, bodyBoost: Map<String, Float> = emptyMap()): FaceMatch? {
        val scored = candidates.entries.mapNotNull { (uid, encoded) ->
            if (encoded.isBlank()) null else {
                val raw = bestDistance(live, encoded)
                val credit = (bodyBoost[uid] ?: 0f).coerceIn(0f, 1f) * 0.02f
                uid to (raw - credit)
            }
        }.sortedBy { it.second }
        if (scored.isEmpty()) return null
        val best = scored[0]
        val margin = if (scored.size > 1) scored[1].second - best.second else 1f
        val confidence = exp(-best.second * 7f).coerceIn(0f, 1f)
        if (best.second > MAX_DISTANCE) return null
        if (margin < MIN_MARGIN) return null
        if (confidence < MIN_CONFIDENCE) return null
        return FaceMatch(best.first, confidence, best.second, margin)
    }

    fun blend(encoded: String, live: FloatArray, alpha: Float = 0.08f): String {
        val decoded = decode(encoded)
        if (decoded.isEmpty() || decoded.first().size != live.size) return encoded
        val blended = decoded.map { t -> FloatArray(t.size) { i -> t[i] * (1f - alpha) + live[i] * alpha } }
        return blended.joinToString(";") { t -> t.joinToString(",") { String.format(Locale.US, "%.4f", it) } }
    }

    fun quality(face: Face, imageWidth: Int, imageHeight: Int, step: Int, firstSideYaw: Float?, brightness: Float, sharpness: Float): FaceQuality {
        val box = face.boundingBox
        val widthRatio = box.width().toFloat() / imageWidth.coerceAtLeast(1)
        if (widthRatio < 0.30f) return FaceQuality(false, "اقترب أكثر من الكاميرا حتى يملأ وجهك الإطار")
        if (widthRatio > 0.88f) return FaceQuality(false, "ابتعد قليلاً عن الكاميرا")
        val centerX = box.centerX().toFloat() / imageWidth.coerceAtLeast(1)
        val centerY = box.centerY().toFloat() / imageHeight.coerceAtLeast(1)
        if (centerX < 0.32f || centerX > 0.68f || centerY < 0.28f || centerY > 0.72f)
            return FaceQuality(false, "ضع وجهك في وسط الإطار")
        if (brightness in 1f..55f) return FaceQuality(false, "الإضاءة ضعيفة: واجه مصدر ضوء وحاول مجدداً")
        if (brightness > 235f) return FaceQuality(false, "الإضاءة قوية جداً: ابتعد عن الضوء المباشر")
        if (sharpness in 0.01f..4f) return FaceQuality(false, "الصورة غير واضحة: ثبّت الهاتف وحاول مجدداً")
        val leftOpen = face.leftEyeOpenProbability
        val rightOpen = face.rightEyeOpenProbability
        if ((leftOpen != null && leftOpen < 0.55f) || (rightOpen != null && rightOpen < 0.55f))
            return FaceQuality(false, "افتح عينيك وانظر إلى الكاميرا")
        if (abs(face.headEulerAngleX) > 18f) return FaceQuality(false, "ارفع رأسك واجعله مستقيماً")
        if (abs(face.headEulerAngleZ) > 18f) return FaceQuality(false, "لا تمِل رأسك جانباً")
        val yaw = face.headEulerAngleY
        when (step) {
            0 -> if (abs(yaw) > 12f) return FaceQuality(false, "انظر مباشرة إلى الكاميرا (وجه أمامي)")
            1 -> if (abs(yaw) < 14f || abs(yaw) > 38f) return FaceQuality(false, "أدر وجهك قليلاً إلى أحد الجانبين")
            else -> {
                if (abs(yaw) < 14f || abs(yaw) > 38f) return FaceQuality(false, "أدر وجهك قليلاً إلى الجانب الآخر")
                if (firstSideYaw != null && yaw * firstSideYaw > 0f) return FaceQuality(false, "هذا نفس الجانب السابق: أدر وجهك إلى الجانب الآخر")
            }
        }
        return FaceQuality(true, "ممتاز! اضغط زر الالتقاط")
    }
}
