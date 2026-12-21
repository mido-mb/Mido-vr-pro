package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.theme.VoidNavy
import java.io.File
import java.io.FileOutputStream

data class SnapshotStat(
    val label: String,
    val value: String,
    val color: Color
)

@Composable
fun VictoryStatsRow(
    stats: List<SnapshotStat>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stats.forEach { stat ->
            Surface(
                color = VoidNavy.copy(alpha = 0.78f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, stat.color.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stat.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.LightGray
                    )
                    Text(
                        stat.value,
                        style = MaterialTheme.typography.titleMedium,
                        color = stat.color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

object VictorySnapshotSharer {
    fun shareCard(
        context: Context,
        title: String,
        subtitle: String,
        stats: List<Pair<String, String>>,
        accentHex: Int = 0xFF00E5FF.toInt()
    ) {
        try {
            val width = 1080
            val height = 600
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFF07111F.toInt(), 0xFF0E2238.toInt(), 0xFF07111F.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 8f
                color = accentHex
            }
            canvas.drawRoundRect(RectF(26f, 26f, width - 26f, height - 26f), 34f, 34f, framePaint)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentHex
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("MIDO VR • AR TACTICAL", width / 2f, 92f, brandPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 64f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(title, width / 2f, 185f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCBD5E1.toInt()
                textSize = 32f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(subtitle, width / 2f, 240f, subPaint)

            // Draw stat tiles
            val count = stats.size.coerceAtLeast(1)
            val gap = 24f
            val totalInner = width - 120f - gap * (count - 1)
            val cardW = totalInner / count
            val top = 300f
            val bottom = 500f

            val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCC0D1B2E.toInt()
            }
            val tileBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = accentHex
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF94A3B8.toInt()
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentHex
                textSize = 52f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            stats.forEachIndexed { idx, (label, value) ->
                val left = 60f + idx * (cardW + gap)
                val rect = RectF(left, top, left + cardW, bottom)
                canvas.drawRoundRect(rect, 22f, 22f, tileBg)
                canvas.drawRoundRect(rect, 22f, 22f, tileBorder)
                val cx = rect.centerX()
                canvas.drawText(value, cx, rect.centerY() + 6f, valPaint)
                canvas.drawText(label, cx, rect.bottom - 28f, labelPaint)
            }

            val dir = File(context.cacheDir, "snapshots").apply { mkdirs() }
            val file = File(dir, "mido_vr_victory_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title — $subtitle | MIDO VR")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "مشاركة بطاقة النتيجة"))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر مشاركة البطاقة", Toast.LENGTH_SHORT).show()
        }
    }
}
