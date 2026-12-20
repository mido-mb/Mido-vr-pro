package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldRank
import com.example.ui.theme.VoidNavy
import kotlin.math.cos
import kotlin.math.sin

data class RadarBlip(
    val relYawDeg: Float,
    val color: Color,
    val sizePx: Float = 6.5f
)

data class KillFeedEntry(
    val id: Long,
    val killer: String,
    val victim: String,
    val weaponTag: String,
    val isHeadshot: Boolean
)

@Composable
fun CircularMiniRadar(
    blips: List<RadarBlip>,
    sweepAngleDeg: Float = 0f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(VoidNavy.copy(alpha = 0.78f))
            .border(1.5.dp, ElectricCyan.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(66.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 2f

            // Concentric radar rings
            drawCircle(ElectricCyan.copy(alpha = 0.22f), r * 0.45f, Offset(cx, cy), style = Stroke(1f))
            drawCircle(ElectricCyan.copy(alpha = 0.22f), r * 0.85f, Offset(cx, cy), style = Stroke(1f))
            drawLine(ElectricCyan.copy(alpha = 0.18f), Offset(cx - r, cy), Offset(cx + r, cy), 1f)
            drawLine(ElectricCyan.copy(alpha = 0.18f), Offset(cx, cy - r), Offset(cx, cy + r), 1f)

            // Forward FOV cone
            drawArc(
                color = ElectricCyan.copy(alpha = 0.18f),
                startAngle = -125f,
                sweepAngle = 70f,
                useCenter = true,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f)
            )

            // Sweeping line
            val sweepRad = Math.toRadians((sweepAngleDeg - 90f).toDouble())
            drawLine(
                color = ElectricCyan.copy(alpha = 0.55f),
                start = Offset(cx, cy),
                end = Offset(cx + (cos(sweepRad) * r).toFloat(), cy + (sin(sweepRad) * r).toFloat()),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )

            // Blips mapped relative to phone heading (top = straight ahead)
            blips.forEach { blip ->
                val rad = Math.toRadians((blip.relYawDeg - 90f).toDouble())
                val dist = r * 0.68f
                val bx = cx + (cos(rad) * dist).toFloat()
                val by = cy + (sin(rad) * dist).toFloat()
                drawCircle(blip.color.copy(alpha = 0.35f), blip.sizePx + 4f, Offset(bx, by))
                drawCircle(blip.color, blip.sizePx, Offset(bx, by))
            }

            // Player center marker
            drawCircle(Color.White, 4.5f, Offset(cx, cy))
        }
    }
}

@Composable
fun KillFeedStrip(
    entries: List<KillFeedEntry>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        entries.takeLast(3).forEach { entry ->
            Surface(
                color = VoidNavy.copy(alpha = 0.82f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (entry.isHeadshot) GoldRank else ElectricCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(entry.killer, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    if (entry.isHeadshot) {
                        Icon(Icons.Default.GpsFixed, null, tint = GoldRank, modifier = Modifier.size(12.dp))
                    } else {
                        Icon(Icons.Default.Bolt, null, tint = CrimsonAlert, modifier = Modifier.size(12.dp))
                    }
                    Text(entry.victim, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun DamageDirectionArc(
    angleDeg: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    if (alpha <= 0.02f) return
    Canvas(modifier = modifier) {
        val diameter = size.minDimension * 0.42f
        val left = (size.width - diameter) / 2f
        val top = (size.height - diameter) / 2f
        drawArc(
            color = CrimsonAlert.copy(alpha = alpha * 0.9f),
            startAngle = angleDeg - 28f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = Offset(left, top),
            size = Size(diameter, diameter),
            style = Stroke(width = 10f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun HeadshotBanner(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.7f),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = GoldRank.copy(alpha = 0.22f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, GoldRank)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.GpsFixed, null, tint = GoldRank, modifier = Modifier.size(18.dp))
                Text(
                    "HEADSHOT x2!",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldRank,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
