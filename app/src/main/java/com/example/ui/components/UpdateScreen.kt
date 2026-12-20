package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.data.AppVersionConfig
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

private fun formatMegabytes(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    return String.format(Locale.US, "%.1f MB", bytes / 1024f / 1024f)
}

@Composable
fun UpdateScreen(
    config: AppVersionConfig,
    isMandatory: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = if (isMandatory) CrimsonAlert else ElectricCyan
    val green = Color(0xFF00E676)
    val whatsNew = remember(config.changelog) {
        config.changelog.lines().map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("تحسينات عامة وإصلاحات للأخطاء.") }
    }

    // idle -> downloading (progress bar) -> ready (install button) / failed
    var downloadState by remember { mutableStateOf("idle") }
    var downloadId by remember { mutableStateOf<Long?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var downloadedBytes by remember { mutableStateOf(0L) }
    var totalBytes by remember { mutableStateOf(0L) }
    val apkFileName = "MidoVRPro-v" + config.latestVersionName + ".apk"
    val apkFile = remember(apkFileName) {
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), apkFileName)
    }

    // Poll DownloadManager and drive the progress bar.
    LaunchedEffect(downloadId) {
        val id = downloadId ?: return@LaunchedEffect
        val downloadManager =
            context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        while (true) {
            var finished = false
            val cursor = downloadManager.query(DownloadManager.Query().setFilterById(id))
            if (cursor != null && cursor.moveToFirst()) {
                val status = cursor.getInt(
                    cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                )
                downloadedBytes = cursor.getLong(
                    cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                )
                totalBytes = cursor.getLong(
                    cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                )
                if (totalBytes > 0L) {
                    progress = (downloadedBytes.toFloat() / totalBytes.toFloat())
                        .coerceIn(0f, 1f)
                }
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        progress = 1f
                        if (totalBytes <= 0L) totalBytes = downloadedBytes
                        downloadState = "ready"
                        finished = true
                    }
                    DownloadManager.STATUS_FAILED -> {
                        downloadState = "failed"
                        finished = true
                    }
                }
            } else if (cursor != null) {
                downloadState = "failed"
                finished = true
            }
            cursor?.close()
            if (finished) break
            delay(400)
        }
    }

    fun startDownload() {
        val updateUrl = config.updateUrl.trim()
        if (updateUrl.isBlank()) {
            Toast.makeText(context, "رابط التحديث غير متاح حاليًا", Toast.LENGTH_LONG).show()
            return
        }
        if (!updateUrl.endsWith(".apk", ignoreCase = true)) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
                Toast.makeText(context, "تعذر فتح صفحة التحديث", Toast.LENGTH_LONG).show()
            }
            return
        }
        try {
            if (apkFile.exists()) apkFile.delete()
            progress = 0f
            downloadedBytes = 0L
            totalBytes = 0L
            val request = DownloadManager.Request(Uri.parse(updateUrl))
                .setTitle("MIDO VR " + config.latestVersionName)
                .setDescription("جاري تحميل تحديث MIDO VR")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    apkFileName
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
            val downloadManager =
                context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadId = downloadManager.enqueue(request)
            downloadState = "downloading"
        } catch (e: Exception) {
            downloadState = "failed"
            Toast.makeText(context, "تعذر بدء التحميل", Toast.LENGTH_LONG).show()
        }
    }

    fun installUpdate() {
        if (!apkFile.exists()) {
            downloadState = "failed"
            Toast.makeText(context, "ملف التحديث غير موجود، حمّله من جديد", Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                context,
                "اسمح لـ MIDO VR بتثبيت التحديثات ثم اضغط تثبيت من جديد",
                Toast.LENGTH_LONG
            ).show()
            try {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + context.packageName)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
                Toast.makeText(context, "تعذر فتح إعدادات التثبيت", Toast.LENGTH_LONG).show()
            }
            return
        }
        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر فتح مثبّت التحديث", Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = !isMandatory) { onDismiss() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VoidNavy, Color(0xFF030A12), Color.Black)
                )
            )
            .testTag("update_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "MIDO VR",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (isMandatory) R.string.update_title_mandatory
                    else R.string.update_title_optional
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "v" + BuildConfig.VERSION_NAME + "  →  v" + config.latestVersionName,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isMandatory) {
                    "هذا التحديث مطلوب لمواصلة استخدام MIDO VR. حمّل الإصدار الجديد وثبّته للمتابعة."
                } else {
                    "يتوفر إصدار جديد من MIDO VR. حدّث الآن للحصول على أحدث التحسينات."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "ما الجديد؟",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = TacticalSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    whatsNew.forEach { item ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = item.removePrefix("- ").removePrefix("• "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            if (downloadState != "idle") {
                Spacer(modifier = Modifier.height(24.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (downloadState) {
                                "downloading" -> "جاري تحميل التحديث..."
                                "ready" -> "اكتمل التحميل"
                                else -> "فشل التحميل"
                            },
                            color = when (downloadState) {
                                "ready" -> green
                                "failed" -> CrimsonAlert
                                else -> Color.White
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (totalBytes > 0L) {
                                (progress * 100).toInt().toString() + "%"
                            } else {
                                "..."
                            },
                            color = accent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.15f))
                            .testTag("update_download_progress")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (downloadState == "ready") green else accent)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (totalBytes > 0L) {
                            formatMegabytes(downloadedBytes) + " / " + formatMegabytes(totalBytes)
                        } else {
                            formatMegabytes(downloadedBytes)
                        },
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    when (downloadState) {
                        "ready" -> installUpdate()
                        "downloading" -> Unit
                        else -> startDownload()
                    }
                },
                enabled = downloadState != "downloading",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag(
                        if (downloadState == "ready") "install_update_button"
                        else "update_now_button"
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (downloadState == "ready") green else accent,
                    contentColor = Color.Black,
                    disabledContainerColor = accent.copy(alpha = 0.35f),
                    disabledContentColor = Color.Black.copy(alpha = 0.70f)
                )
            ) {
                Icon(
                    imageVector = if (downloadState == "ready") {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.SystemUpdate
                    },
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when (downloadState) {
                        "downloading" -> if (totalBytes > 0L) {
                            "جاري التحميل " + (progress * 100).toInt() + "%"
                        } else {
                            "جاري التحميل..."
                        }
                        "ready" -> "تثبيت التحديث"
                        "failed" -> "إعادة محاولة التحميل"
                        else -> stringResource(R.string.update_now)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (downloadState == "ready") {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { startDownload() }) {
                    Text(text = "تحميل من جديد", color = TextSecondary)
                }
            }
            if (!isMandatory && downloadState != "downloading") {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss) {
                    Text(text = "لاحقًا", color = TextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "اترك التطبيق مفتوحًا أثناء التحميل، ثم اضغط «تثبيت التحديث» عند اكتماله.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
        }
    }
}
