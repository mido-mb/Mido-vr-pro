import pathlib, re, sys
ROOT = pathlib.Path('app/src/main/java/com/example')
def read(p):
    f = ROOT / p
    return f, f.read_text()
def write(f, s):
    f.write_text(s)
def sub(p, pattern, repl, count=0, flags=0):
    f, s = read(p)
    s2, n = re.subn(pattern, repl, s, count=count, flags=flags)
    print(p, pattern[:60], '->', n)
    if n: write(f, s2)
    return n
def rep(p, old, new):
    f, s = read(p)
    n = s.count(old)
    print(p, old[:60], '->', n)
    if n: write(f, s.replace(old, new))
    return n

# ---------- New file: face privacy + body signature ----------
face_privacy = '''package com.example.data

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

/**
 * Privacy for registered body scans.
 * The face is pixelated and covered with a visor band before a body image
 * is shared with other players. Identification uses a non-face descriptor:
 * body proportions plus average clothes colours in body zones and the
 * head/shoulder shape ratio, so an opponent device can distinguish players
 * without ever receiving or showing their face.
 */
fun hideFaceInBodyPhoto(base64: String): String {
    if (base64.isBlank()) return base64
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return base64
        val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = bmp.width
        val h = bmp.height
        val left = (w * 0.28f).toInt()
        val right = (w * 0.72f).toInt()
        val top = (h * 0.01f).toInt()
        val bottom = (h * 0.27f).toInt()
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
'''
(ROOT / 'data/FacePrivacy.kt').write_text(face_privacy)
print('wrote FacePrivacy.kt')

# ---------- Repository: never publish face, publish face-hidden body ----------
rep('data/GameRepository.kt', 'facePhotoBase64 = profile.facePhotoBase64', 'facePhotoBase64 = ""')
rep('data/GameRepository.kt', 'bodyPhotoBase64 = profile.bodyPhotoBase64', 'bodyPhotoBase64 = hideFaceInBodyPhoto(profile.bodyPhotoBase64)')

# ---------- Gyro aim: adaptive smoothing + jitter deadzone ----------
sub('game/SpatialOrientationEngine.kt', r'val alpha = [0-9.]+f', 'val deltaMag = kotlin.math.max(kotlin.math.abs(yawDelta), kotlin.math.abs(pitchDelta))\n            val alpha = when { deltaMag < 0.05f -> 0.10f; deltaMag < 0.6f -> 0.26f; deltaMag < 2.5f -> 0.45f; else -> 0.65f }')
rep('game/SpatialOrientationEngine.kt', 'SensorManager.SENSOR_DELAY_UI', 'SensorManager.SENSOR_DELAY_GAME')
rep('game/SpatialOrientationEngine.kt', 'SensorManager.SENSOR_DELAY_NORMAL', 'SensorManager.SENSOR_DELAY_GAME')

# ---------- Bullet: projectile head travels muzzle -> exact crosshair ----------
f, s = read('ui/components/WeaponOverlay.kt')
if 'exactCrosshair' not in s:
    # Insert animated bullet after tracer lines: find last drawLine with tracerColor
    marker = 'drawLine(tracerColor'
    idx = s.rfind(marker)
    print('tracer marker idx', idx)
    if idx >= 0:
        end = s.find('\n', idx)
        bullet = '''
            // Bullet projectile: head travels from the muzzle to the exact
            // crosshair centre (cx, cy) with no spread or offset.
            val exactCrosshair = Offset(cx, cy)
            val bulletHead = Offset(
                muzzle.x + (exactCrosshair.x - muzzle.x) * tracerProgress,
                muzzle.y + (exactCrosshair.y - muzzle.y) * tracerProgress
            )
            val trailStart = Offset(
                muzzle.x + (exactCrosshair.x - muzzle.x) * maxOf(0f, tracerProgress - 0.22f),
                muzzle.y + (exactCrosshair.y - muzzle.y) * maxOf(0f, tracerProgress - 0.22f)
            )
            drawLine(tracerColor.copy(alpha = 0.95f), trailStart, bulletHead, strokeWidth = 7f, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = 7f, center = bulletHead)
            drawCircle(tracerColor, radius = 11f, center = bulletHead, alpha = 0.55f)
            if (tracerProgress > 0.92f) {
                drawCircle(tracerColor, radius = 16f, center = exactCrosshair, style = Stroke(width = 3f))
            }'''
        s = s[:end] + bullet + s[end:]
        write(f, s)
        print('bullet projectile inserted')

print('patch part 1 done')
