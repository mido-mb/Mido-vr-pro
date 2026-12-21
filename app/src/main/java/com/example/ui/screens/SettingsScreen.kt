package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ImageUtils
import com.example.data.UserProfile
import com.example.game.ProControlsPrefs
import com.example.ui.components.PhotoCaptureDialog
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.data.hideFaceInBodyPhoto
import java.security.MessageDigest
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    profile: UserProfile,
    isAdminOwner: Boolean,
    isBusy: Boolean,
    onSaveSettings: (displayName: String, invertGyro: Boolean, sensitivity: Double, sound: Boolean, haptics: Boolean) -> Unit,
    onSaveBodyPhoto: (String) -> Unit,
    onSaveFacePhoto: (String) -> Unit, onRegisterFace: () -> Unit = {}, onDeleteFaceRegistration: () -> Unit = {},
    onCheckUpdates: () -> Unit,
    isCheckingUpdates: Boolean = false,
    updateCheckStatus: String? = null,
    onPublishUpdate: (versionCode: Long, versionName: String, changelog: String, url: String, mandatory: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var proControls by remember(context) { mutableStateOf(ProControlsPrefs.load(context)) }
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var invertGyro by remember(profile.invertGyro) { mutableStateOf(profile.invertGyro) }
    var sensitivity by remember(profile.sensitivity) { mutableDoubleStateOf(profile.sensitivity) }
    var soundEnabled by remember(profile.soundEnabled) { mutableStateOf(profile.soundEnabled) }
    var hapticsEnabled by remember(profile.hapticsEnabled) { mutableStateOf(profile.hapticsEnabled) }

    var captureMode by remember { mutableStateOf<String?>(null) } // "BODY" or "FACE"

    // Admin forced update publisher fields
    var pubVersionCode by remember { mutableStateOf("${BuildConfig.VERSION_CODE + 1}") }
    var pubVersionName by remember { mutableStateOf("2.0") }
    var pubChangelog by remember { mutableStateOf("تحديث إجباري جديد يتضمن تحسينات وأسلحة جديدة.") }
    var pubUrl by remember { mutableStateOf("") }
    var pubMandatory by remember { mutableStateOf(true) }
    var publishCode by remember { mutableStateOf("") }
    var publishUnlocked by remember { mutableStateOf(false) }
    var publishCodeError by remember { mutableStateOf(false) }

    val bodyBmp = remember(profile.bodyPhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(profile.bodyPhotoBase64) }
    val faceBmp = remember(profile.facePhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(profile.facePhotoBase64) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الإعدادات والملف الشخصي", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonAlert),
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = CrimsonAlert)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sign_out), color = CrimsonAlert)
            }
        }

        Column(Modifier.fillMaxWidth().background(TacticalSurface, RoundedCornerShape(12.dp)).padding(12.dp)) { Text(if (profile.faceTemplate.isBlank()) "تسجيل الوجه: غير مسجّل" else "تسجيل الوجه: مسجّل ✓", color = ElectricCyan, fontWeight = FontWeight.Bold); Text("صورتك خاصة بك وحدك ولا تظهر للآخرين؛ يُشارك قالب رقمي فقط مع لاعبي الغرفة للتعرف عليك في المباراة.", color = TextSecondary); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Button(onClick = onRegisterFace) { Text(if (profile.faceTemplate.isBlank()) "تسجيل وجهي" else "إعادة تسجيل الوجه") }; if (profile.faceTemplate.isNotBlank()) OutlinedButton(onClick = onDeleteFaceRegistration) { Text("حذف التسجيل", color = CrimsonAlert) } } }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left: Body & Face Photo Identity Card
            Surface(
                color = TacticalSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("صورة الجسم والوجه (تظهر للخصوم)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(width = 88.dp, height = 116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VoidNavy)
                                    .border(1.5.dp, ElectricCyan, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bodyBmp != null) {
                                    Image(bodyBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Default.Person, null, tint = TextSecondary, modifier = Modifier.size(44.dp))
                                }
                            }
                            Button(
                                onClick = { captureMode = "BODY" },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                                modifier = Modifier.testTag("capture_body_button")
                            ) {
                                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.capture_body), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .background(VoidNavy)
                                    .border(1.5.dp, GoldRank, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (faceBmp != null) {
                                    Image(faceBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Default.Person, null, tint = GoldRank, modifier = Modifier.size(40.dp))
                                }
                            }
                            Button(
                                onClick = { captureMode = "FACE" },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldRank, contentColor = VoidNavy),
                                modifier = Modifier.testTag("capture_face_button")
                            ) {
                                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.capture_face), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(30) },
                        label = { Text("اسم اللاعب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("display_name_input")
                    )
                }
            }

            // Right: Controls & Updates Card
            Surface(
                color = TacticalSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("التحكم والتحديثات", style = MaterialTheme.typography.titleMedium, color = Color.White)

                    Text("حساسية الدوران (الجيروسكوب): ${"%.1f".format(sensitivity)}x", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Slider(
                        value = sensitivity.toFloat(),
                        onValueChange = { sensitivity = it.toDouble() },
                        valueRange = 0.5f..2.5f
                    )

                    ToggleRow("عكس محور الجيروسكوب", invertGyro) { invertGyro = it }
                    ToggleRow("الأصوات الواقعية", soundEnabled) { soundEnabled = it }
                    ToggleRow("الاهتزاز (Haptics)", hapticsEnabled) { hapticsEnabled = it }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                ProControlsPrefs.save(context, proControls)
                                onSaveSettings(displayName, invertGyro, sensitivity, soundEnabled, hapticsEnabled)
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHeal, contentColor = VoidNavy),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("save_settings_button")
                        ) {
                            Icon(Icons.Default.Save, null)
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ الإعدادات", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !isCheckingUpdates,
                            border = BorderStroke(1.dp, ElectricCyan),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("check_updates_button")
                        ) {
                            Icon(Icons.Default.SystemUpdate, null, tint = ElectricCyan)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isCheckingUpdates) "جارٍ الفحص..." else "فحص التحديثات",
                                color = ElectricCyan,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    // Live Version & Update Status Strip
                    Surface(
                        color = VoidNavy.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "الإصدار الحالي: v${BuildConfig.VERSION_NAME} (بناء #${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                updateCheckStatus ?: "اضغط «فحص التحديثات» للتحقق من آخر إصدار متاح",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Pro Controls Card (ADS Gyro, Auto-Fire on Lock, HUD Opacity)
        Surface(
            color = TacticalSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, GoldRank.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تحكم احترافي (Pro Controls)", style = MaterialTheme.typography.titleMedium, color = GoldRank)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "حساسية الجيروسكوب بالمنظار (ADS): ${"%.2f".format(proControls.adsGyroSensitivity)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = proControls.adsGyroSensitivity,
                            onValueChange = {
                                val next = proControls.copy(adsGyroSensitivity = it)
                                proControls = next
                                ProControlsPrefs.save(context, next)
                            },
                            valueRange = 0.3f..2.5f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "شفافية أزرار التحكم: ${(proControls.hudOpacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = proControls.hudOpacity,
                            onValueChange = {
                                val next = proControls.copy(hudOpacity = it)
                                proControls = next
                                ProControlsPrefs.save(context, next)
                            },
                            valueRange = 0.45f..1.0f
                        )
                    }
                }
                ToggleRow(
                    label = "إطلاق تلقائي عند تثبيت الايم على الوجه أو الدرون (Auto-Fire)",
                    checked = proControls.autoFireOnLock
                ) { enabled ->
                    val next = proControls.copy(autoFireOnLock = enabled)
                    proControls = next
                    ProControlsPrefs.save(context, next)
                }
            }
        }

        // Owner-only In-App Forced Update Publisher
                    if (isAdminOwner && !publishUnlocked) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F2E)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Owner Publishing Panel", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Locked. Enter the owner code to publish updates.", color = Color.LightGray, fontSize = 12.sp)
                        OutlinedTextField(
                            value = publishCode,
                            onValueChange = { publishCode = it.filter { c -> c.isDigit() }; publishCodeError = false },
                            label = { Text("Owner code") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = publishCodeError,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (publishCodeError) Text("Incorrect code.", color = Color(0xFFFF5252), fontSize = 12.sp)
                        Button(
                            onClick = {
                                val digest = MessageDigest.getInstance("SHA-256").digest(publishCode.toByteArray())
                                val hex = digest.joinToString("") { "%02x".format(it) }
                                if (hex == "eac64e8d6c2b21d16a02082b779f8f47b5a9d14c9c900cbdf36f1b0a2b16d0ef") publishUnlocked = true else publishCodeError = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Unlock publishing panel") }
                    }
                }
            }
if (isAdminOwner && publishUnlocked) {
            Surface(
                color = TacticalSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GoldRank.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("لوحة نشر التحديث الإجباري (خاصة بمالك التطبيق)", style = MaterialTheme.typography.titleMedium, color = GoldRank)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pubVersionCode,
                            onValueChange = { pubVersionCode = it.filter(Char::isDigit).take(6) },
                            label = { Text("رقم البناء") },
                            singleLine = true,
                            modifier = Modifier.weight(0.5f)
                        )
                        OutlinedTextField(
                            value = pubVersionName,
                            onValueChange = { pubVersionName = it.take(20) },
                            label = { Text("اسم الإصدار") },
                            singleLine = true,
                            modifier = Modifier.weight(0.5f)
                        )
                        OutlinedTextField(
                            value = pubUrl,
                            onValueChange = { pubUrl = it.take(500) },
                            label = { Text("رابط APK المباشر للتحديث") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    OutlinedTextField(
                        value = pubChangelog,
                        onValueChange = { pubChangelog = it.take(500) },
                        label = { Text("ملاحظات التحديث") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToggleRow("إجباري للنسخ القديمة", pubMandatory) { pubMandatory = it }
                        Button(
                            onClick = {
                                val code = pubVersionCode.toLongOrNull() ?: (BuildConfig.VERSION_CODE + 1L)
                                onPublishUpdate(code, pubVersionName, pubChangelog, pubUrl, pubMandatory)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldRank, contentColor = VoidNavy),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("نشر التحديث الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    captureMode?.let { mode ->
        PhotoCaptureDialog(
            title = if (mode == "BODY") stringResource(R.string.capture_body) else stringResource(R.string.capture_face),
            isBodyMode = mode == "BODY",
            onCapturedBase64 = { b64 ->
                if (mode == "BODY") onSaveBodyPhoto(b64) else onSaveFacePhoto(b64)
            },
            onDismiss = { captureMode = null }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
