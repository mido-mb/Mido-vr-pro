package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppVersionConfig
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun ForcedUpdateDialog(
    config: AppVersionConfig,
    isMandatory: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = { if (!isMandatory) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory
        )
    ) {
        Surface(
            color = TacticalSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isMandatory) CrimsonAlert else ElectricCyan
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Update",
                        tint = if (isMandatory) CrimsonAlert else ElectricCyan,
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(
                            text = if (isMandatory) {
                                stringResource(R.string.update_required_title)
                            } else {
                                stringResource(R.string.update_optional_title)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isMandatory) CrimsonAlert else ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "الإصدار الجديد: v${config.latestVersionName} (#${config.latestVersionCode})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    color = VoidNavy.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = config.changelog.ifBlank { "تحسينات في الأداء وإصلاحات جديدة للعبة." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                ) {
                    if (!isMandatory) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("لاحقاً")
                        }
                    }
                    Button(
                        onClick = { launchInAppUpdate(context, config.updateUrl, config.latestVersionName) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMandatory) CrimsonAlert else ElectricCyan,
                            contentColor = if (isMandatory) MaterialTheme.colorScheme.onError else VoidNavy
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("download_update_button")
                    ) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.update_now))
                    }
                }
            }
        }
    }
}

private fun launchInAppUpdate(context: Context, rawUrl: String, versionName: String) {
    val url = rawUrl.trim()
    if (url.isBlank()) {
        Toast.makeText(
            context,
            "يرجى إضافة رابط APK المباشر عند نشر التحديث",
            Toast.LENGTH_LONG
        ).show()
        return
    }
    try {
        if (url.lowercase().endsWith(".apk")) {
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("mido vr v$versionName")
                .setDescription("جارٍ تحميل التحديث الجديد مباشرة...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "mido-vr-$versionName.apk")
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(context, "بدأ تحميل التحديث v$versionName...", Toast.LENGTH_SHORT).show()
        } else {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح رابط التحديث", Toast.LENGTH_SHORT).show()
        }
    }
}
