package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

/**
 * Normalized live face-tracking geometry detected by ML Kit in the camera feed.
 * All coordinates are normalized (0f..1f) in the upright/rotated image frame.
 */
data class TrackedFaceMarker(
    val uid: String?,
    val displayName: String,
    val isVerifiedMatch: Boolean,
    val confidence: Float,
    val hp: Long,
    val maxHp: Long,
    val alive: Boolean,
    val shieldActive: Boolean,
    val healingActive: Boolean,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val imageAspect: Float,
    val landmarks: List<Pair<Float, Float>>,
    val faceOvalPoints: List<Pair<Float, Float>>,
    val leftEyePoints: List<Pair<Float, Float>>,
    val rightEyePoints: List<Pair<Float, Float>>,
    val mouthPoints: List<Pair<Float, Float>>
)

/**
 * Maps a normalized point (0..1) from an upright camera image to screen pixels
 * matching PreviewView.ScaleType.FILL_CENTER.
 */
fun mapImagePointToFillCenter(
    nx: Float,
    ny: Float,
    imageAspect: Float,
    viewWidthPx: Float,
    viewHeightPx: Float,
    mirrorHorizontal: Boolean = false
): Offset {
    if (viewWidthPx <= 0f || viewHeightPx <= 0f || imageAspect <= 0f) return Offset.Zero
    val viewAspect = viewWidthPx / viewHeightPx
    val px = if (mirrorHorizontal) 1f - nx else nx
    val scaledW: Float
    val scaledH: Float
    val offsetX: Float
    val offsetY: Float
    if (imageAspect > viewAspect) {
        scaledH = viewHeightPx
        scaledW = viewHeightPx * imageAspect
        offsetX = (scaledW - viewWidthPx) / 2f
        offsetY = 0f
    } else {
        scaledW = viewWidthPx
        scaledH = viewWidthPx / imageAspect
        offsetX = 0f
        offsetY = (scaledH - viewHeightPx) / 2f
    }
    return Offset(px * scaledW - offsetX, ny * scaledH - offsetY)
}

fun mapFaceRectToScreen(
    face: TrackedFaceMarker,
    viewWidthPx: Float,
    viewHeightPx: Float
): Rect {
    val tl = mapImagePointToFillCenter(face.left, face.top, face.imageAspect, viewWidthPx, viewHeightPx)
    val br = mapImagePointToFillCenter(face.right, face.bottom, face.imageAspect, viewWidthPx, viewHeightPx)
    return Rect(
        left = minOf(tl.x, br.x),
        top = minOf(tl.y, br.y),
        right = maxOf(tl.x, br.x),
        bottom = maxOf(tl.y, br.y)
    )
}

/**
 * Returns true when the center crosshair (0.5, 0.5) falls inside the tracked
 * face rectangle with a small aim-assist margin for responsive panning.
 */
fun isCrosshairInsideFace(
    face: TrackedFaceMarker,
    viewWidthPx: Float,
    viewHeightPx: Float,
    marginFraction: Float = 0.14f
): Boolean {
    if (viewWidthPx <= 0f || viewHeightPx <= 0f) return false
    val rect = mapFaceRectToScreen(face, viewWidthPx, viewHeightPx)
    val padX = maxOf(rect.width * marginFraction, 14f)
    val padY = maxOf(rect.height * marginFraction, 14f)
    val cx = viewWidthPx / 2f
    val cy = viewHeightPx / 2f
    return cx in (rect.left - padX)..(rect.right + padX) &&
        cy in (rect.top - padY)..(rect.bottom + padY)
}

@Composable
fun LiveFaceTargetOverlay(
    faces: List<TrackedFaceMarker>,
    lockedUid: String?,
    lastDamagePop: Pair<String, String>?, // (uid, "-42")
    onViewportMeasured: (widthPx: Float, heightPx: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "face_pulse").animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewW = constraints.maxWidth.toFloat()
        val viewH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current
        androidx.compose.runtime.LaunchedEffect(viewW, viewH) {
            onViewportMeasured(viewW, viewH)
        }

        // Tactical vector outlines, corner brackets, contour ring & landmark dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            faces.forEach { face ->
                val rect = mapFaceRectToScreen(face, size.width, size.height)
                if (rect.width < 12f || rect.height < 12f) return@forEach

                val isLockedOn = face.uid != null && face.uid == lockedUid && face.alive
                val markerColor = when {
                    face.uid == null -> WarningAmber
                    !face.alive -> Color.Gray
                    isLockedOn -> CrimsonAlert
                    face.shieldActive -> ElectricCyan
                    face.healingActive -> EmeraldHeal
                    face.isVerifiedMatch -> EmeraldHeal
                    else -> ElectricCyan
                }

                // Subtle translucent highlight fill inside locked face
                if (isLockedOn) {
                    drawRect(
                        color = CrimsonAlert.copy(alpha = 0.14f * pulse),
                        topLeft = Offset(rect.left, rect.top),
                        size = rect.size
                    )
                }

                // Contour oval tracing the real face outline
                if (face.faceOvalPoints.size >= 3) {
                    val ovalPath = Path().apply {
                        face.faceOvalPoints.forEachIndexed { idx, (nx, ny) ->
                            val pt = mapImagePointToFillCenter(nx, ny, face.imageAspect, size.width, size.height)
                            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(
                        path = ovalPath,
                        color = markerColor.copy(alpha = if (isLockedOn) 0.92f else 0.7f),
                        style = Stroke(width = if (isLockedOn) 3.5f else 2.2f)
                    )
                }

                // Eye & mouth contour traces for precision AR feedback
                listOf(face.leftEyePoints, face.rightEyePoints, face.mouthPoints).forEach { pts ->
                    if (pts.size >= 3) {
                        val subPath = Path().apply {
                            pts.forEachIndexed { idx, (nx, ny) ->
                                val pt = mapImagePointToFillCenter(nx, ny, face.imageAspect, size.width, size.height)
                                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(
                            path = subPath,
                            color = markerColor.copy(alpha = 0.6f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                }

                // Tactical corner targeting brackets around the face bounding box
                val bracketLen = (minOf(rect.width, rect.height) * 0.28f).coerceIn(14f, 44f)
                val strokeW = if (isLockedOn) 5.5f else 3.8f
                val l = rect.left
                val t = rect.top
                val r = rect.right
                val b = rect.bottom
                val alphaColor = markerColor.copy(alpha = if (isLockedOn) pulse else 0.95f)

                // Top-left
                drawLine(alphaColor, Offset(l, t), Offset(l + bracketLen, t), strokeW, StrokeCap.Round)
                drawLine(alphaColor, Offset(l, t), Offset(l, t + bracketLen), strokeW, StrokeCap.Round)
                // Top-right
                drawLine(alphaColor, Offset(r, t), Offset(r - bracketLen, t), strokeW, StrokeCap.Round)
                drawLine(alphaColor, Offset(r, t), Offset(r, t + bracketLen), strokeW, StrokeCap.Round)
                // Bottom-left
                drawLine(alphaColor, Offset(l, b), Offset(l + bracketLen, b), strokeW, StrokeCap.Round)
                drawLine(alphaColor, Offset(l, b), Offset(l, b - bracketLen), strokeW, StrokeCap.Round)
                // Bottom-right
                drawLine(alphaColor, Offset(r, b), Offset(r - bracketLen, b), strokeW, StrokeCap.Round)
                drawLine(alphaColor, Offset(r, b), Offset(r, b - bracketLen), strokeW, StrokeCap.Round)

                // Subtle hairline frame ticks on mid-edges
                val midX = (l + r) / 2f
                val midY = (t + b) / 2f
                drawLine(markerColor.copy(alpha = 0.45f), Offset(midX, t - 6f), Offset(midX, t + 6f), 2f)
                drawLine(markerColor.copy(alpha = 0.45f), Offset(midX, b - 6f), Offset(midX, b + 6f), 2f)
                drawLine(markerColor.copy(alpha = 0.45f), Offset(l - 6f, midY), Offset(l + 6f, midY), 2f)
                drawLine(markerColor.copy(alpha = 0.45f), Offset(r - 6f, midY), Offset(r + 6f, midY), 2f)

                // Glowing landmark dots on eyes, nose, mouth corners & cheeks
                face.landmarks.forEach { (nx, ny) ->
                    val pt = mapImagePointToFillCenter(nx, ny, face.imageAspect, size.width, size.height)
                    drawCircle(
                        color = markerColor.copy(alpha = 0.35f),
                        radius = if (isLockedOn) 9f else 7f,
                        center = pt
                    )
                    drawCircle(
                        color = if (isLockedOn) GoldRank else Color.White,
                        radius = if (isLockedOn) 4f else 3f,
                        center = pt
                    )
                }
            }
        }

        // Crisp HUD cards anchored directly above each tracked face
        faces.forEach { face ->
            val rect = mapFaceRectToScreen(face, viewW, viewH)
            if (rect.width < 12f || rect.height < 12f) return@forEach

            val isLockedOn = face.uid != null && face.uid == lockedUid && face.alive
            val frameColor = when {
                face.uid == null -> WarningAmber
                !face.alive -> Color.Gray
                isLockedOn -> CrimsonAlert
                face.shieldActive -> ElectricCyan
                face.healingActive -> EmeraldHeal
                face.isVerifiedMatch -> EmeraldHeal
                else -> ElectricCyan
            }
            val hpFrac = (face.hp.toFloat() / face.maxHp.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
            val cardW = 148.dp
            val cardWPx = with(density) { cardW.toPx() }
            val tagOffsetX = (rect.center.x - cardWPx / 2f).coerceIn(8f, (viewW - cardWPx - 8f).coerceAtLeast(8f))
            val tagOffsetY = (rect.top - with(density) { 58.dp.toPx() }).coerceAtLeast(with(density) { 64.dp.toPx() })

            Column(
                modifier = Modifier
                    .offset { IntOffset(tagOffsetX.roundToInt(), tagOffsetY.roundToInt()) }
                    .width(cardW),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isLockedOn) {
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, tint = GoldRank, modifier = Modifier.size(12.dp))
                            Text(
                                "قفل على الوجه • x2",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }

                Surface(
                    color = VoidNavy.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (isLockedOn) 1.5.dp else 1.dp, frameColor)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (face.shieldActive) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(12.dp))
                            }
                            Text(
                                text = when {
                                    face.uid == null -> "وجه غير مطابق"
                                    face.isVerifiedMatch -> "🎯 ${face.displayName}"
                                    else -> face.displayName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        if (face.uid != null) {
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { hpFrac },
                                    color = if (face.healingActive) EmeraldHeal else if (hpFrac > 0.35f) ElectricCyan else CrimsonAlert,
                                    trackColor = Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = "${face.hp.coerceAtLeast(0)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hpFrac > 0.35f) Color.White else CrimsonAlert,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Instant floating damage popup beside the face box
            if (face.uid != null && lastDamagePop?.first == face.uid) {
                Surface(
                    color = GoldRank,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.offset {
                        IntOffset(
                            (rect.right + 8f).coerceAtMost(viewW - 72f).roundToInt(),
                            rect.center.y.coerceIn(72f, viewH - 64f).roundToInt()
                        )
                    }
                ) {
                    Text(
                        text = lastDamagePop.second,
                        style = MaterialTheme.typography.labelMedium,
                        color = VoidNavy,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
