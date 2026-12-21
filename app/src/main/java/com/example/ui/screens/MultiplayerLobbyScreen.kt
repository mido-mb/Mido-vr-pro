package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.R
import com.example.data.GameRoom
import com.example.data.ImageUtils
import com.example.data.MapPreset
import com.example.data.RoomPlayerState
import androidx.compose.runtime.LaunchedEffect
import com.example.data.UserProfile
import com.example.game.QuickEmotes
import com.example.game.TeamUtils
import com.example.ui.components.QrRoomScannerDialog
import com.example.ui.components.RoomQrCodeBadge
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.data.hideFaceInBodyPhoto
import com.example.data.bodySignature
import androidx.compose.material3.LinearProgressIndicator

@Composable
fun MultiplayerLobbyScreen(
    myUid: String,
    profile: UserProfile,
    activeRoom: GameRoom?,
    peerStates: Map<String, RoomPlayerState>,
    isBusy: Boolean,
    onCreateRoom: (MapPreset, Long, Long) -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartMatch: () -> Unit,
    onSendLobbyEmote: (String) -> Unit = {},
    onLeaveRoom: () -> Unit,
    onOpenSettingsForPhoto: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        if (activeRoom != null) onLeaveRoom() else onBack()
    }

    val context = LocalContext.current
    var roomCodeInput by remember { mutableStateOf("") }
    var selectedMap by remember { mutableStateOf(MapPreset.AR_ARENA) }
    var targetKills by remember { mutableLongStateOf(5L) }
    var isTeamMatch2v2 by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var knownMemberUids by remember(activeRoom?.roomCode) { mutableStateOf<Set<String>>(emptySet()) }
    var joinAlertText by remember(activeRoom?.roomCode) { mutableStateOf<String?>(null) }

    LaunchedEffect(activeRoom?.memberUids, peerStates) {
        val current = activeRoom?.memberUids?.toSet().orEmpty()
        if (knownMemberUids.isNotEmpty() && current.size > knownMemberUids.size) {
            val newcomers = current - knownMemberUids
            newcomers.filter { it != myUid }.forEach { uid ->
                val name = peerStates[uid]?.displayName ?: "لاعب جديد"
                val msg = "انضم $name إلى الغرفة!"
                joinAlertText = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
        knownMemberUids = current
    }

    LaunchedEffect(joinAlertText) {
        if (joinAlertText != null) {
            kotlinx.coroutines.delay(3500L)
            joinAlertText = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { if (activeRoom != null) onLeaveRoom() else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = if (activeRoom == null) "غرف اللعب الجماعي" else "غرفة المواجهة: ${activeRoom.roomCode}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyan
                )
            }

            if (profile.bodyPhotoBase64.isBlank()) {
                OutlinedButton(
                    onClick = onOpenSettingsForPhoto,
                    border = BorderStroke(1.dp, GoldRank)
                ) {
                    Text("صوّر جسمك ووجهك أولاً", color = GoldRank)
                }
            }
        }

        if (activeRoom == null) {
            // Create & Join side-by-side landscape layout
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Create Room Card
                Surface(
                    color = TacticalSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("إنشاء غرفة جديدة", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("اختر نمط الساحة وعدد الإقصاءات المطلوبة للفوز", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MapPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedMap == preset,
                                    onClick = { selectedMap = preset },
                                    label = { Text(preset.arabicLabel, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("هدف الإقصاء:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            listOf(5L, 10L, 15L).forEach { goal ->
                                FilterChip(
                                    selected = targetKills == goal,
                                    onClick = { targetKills = goal },
                                    label = { Text("$goal") }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("النمط:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            FilterChip(
                                selected = !isTeamMatch2v2,
                                onClick = { isTeamMatch2v2 = false },
                                label = { Text("فردي / 1v1") }
                            )
                            FilterChip(
                                selected = isTeamMatch2v2,
                                onClick = {
                                    isTeamMatch2v2 = true
                                    if (targetKills < 10L) targetKills = 10L
                                },
                                label = { Text("فرق 2 ضد 2") }
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = { onCreateRoom(selectedMap, targetKills, if (isTeamMatch2v2) 4L else 6L) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_room_button")
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.create_room), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Join Room Card
                Surface(
                    color = TacticalSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("الانضمام بكود الغرفة", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("اطلب كود الغرفة من صديقك (6 أحرف وأرقام) وادخل فوراً", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { roomCodeInput = it.uppercase().take(8) },
                            label = { Text(stringResource(R.string.room_code_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("room_code_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onJoinRoom(roomCodeInput) },
                                enabled = !isBusy && roomCodeInput.trim().length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("join_room_button")
                            ) {
                                Icon(Icons.Default.Login, null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.join_room), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showQrScanner = true },
                                border = BorderStroke(1.dp, ElectricCyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(50.dp).testTag("scan_qr_button")
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", tint = ElectricCyan)
                                Spacer(Modifier.width(6.dp))
                                Text("مسح QR", color = ElectricCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Live Waiting Room
            Surface(
                color = TacticalSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ElectricCyan),
                            modifier = Modifier.clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Room Code", activeRoom.roomCode))
                                Toast.makeText(context, "تم نسخ الكود: ${activeRoom.roomCode}", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("الكود:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                Text(
                                    activeRoom.roomCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "اللاعبون: ${activeRoom.memberUids.size}/${activeRoom.maxPlayers} • هدف الإقصاء: ${activeRoom.targetKills}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldRank
                                )
                                if (activeRoom.maxPlayers == 4L) {
                                    Text(
                                        "نمط فرق 2 ضد 2 (تلقائي عند دخول 3+ لاعبين)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                }
                            }
                            RoomQrCodeBadge(roomCode = activeRoom.roomCode, qrSize = 68.dp)
                        }
                    }

                    joinAlertText?.let { alertMsg ->
                        Surface(
                            color = EmeraldHeal.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldHeal)
                        ) {
                            Text(
                                text = alertMsg,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldHeal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeRoom.memberUids) { uid ->
                            val player = peerStates[uid]
                            val faceBmp = remember(player?.bodyPhotoBase64) {
                                ImageUtils.decodeBase64ToImageBitmap(hideFaceInBodyPhoto(player?.bodyPhotoBase64.orEmpty()))
                            }
                            Surface(
                                color = VoidNavy.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (uid == activeRoom.hostUid) GoldRank else ElectricCyan.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.width(142.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .background(TacticalSurface)
                                            .border(2.dp, ElectricCyan, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (faceBmp != null) {
                                            Image(faceBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Default.Person, null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                                        }
                                    }
                                    Text(
                                        text = player?.displayName ?: "لاعب...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (uid == activeRoom.hostUid) "قائد الغرفة" else "جاهز",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uid == activeRoom.hostUid) GoldRank else EmeraldHeal
                                    )
                                    if (TeamUtils.isTeamMode(activeRoom)) {
                                        val team = TeamUtils.teamForMember(activeRoom, uid)
                                        Surface(
                                            color = team.color.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, team.color)
                                        ) {
                                            Text(
                                                "فريق ${team.arabicLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = team.color,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                Text(text = "HP ${player?.hp ?: 100} • ID ${bodySignature(player?.bodyPhotoBase64.orEmpty()).hashCode().toString().takeLast(4)}", style = MaterialTheme.typography.labelSmall, color = if ((player?.hp ?: 100) > 35) EmeraldHeal else Color(0xFFFF5252), fontWeight = FontWeight.Bold)
                                LinearProgressIndicator(progress = { ((player?.hp ?: 100).coerceIn(0, 100)) / 100f }, modifier = Modifier.fillMaxWidth(0.8f).height(5.dp), color = if ((player?.hp ?: 100) > 35) EmeraldHeal else Color(0xFFFF5252), trackColor = Color.DarkGray)
                                    val emote = player?.quickEmote.orEmpty()
                                    val isFreshEmote = emote.isNotBlank() &&
                                        (System.currentTimeMillis() - (player?.emoteAtEpochMs ?: 0L)) < 10000L
                                    if (isFreshEmote) {
                                        Surface(
                                            color = GoldRank,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = emote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VoidNavy,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Tactical Emotes bar in lobby
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(QuickEmotes.all) { emote ->
                            Surface(
                                color = VoidNavy.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GoldRank.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable { onSendLobbyEmote(emote) }
                            ) {
                                Text(
                                    text = emote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldRank,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = onLeaveRoom,
                            border = BorderStroke(1.dp, CrimsonAlert)
                        ) {
                            Text(stringResource(R.string.leave_room), color = CrimsonAlert)
                        }

                        if (activeRoom.hostUid == myUid) {
                            Button(
                                onClick = onStartMatch,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldHeal, contentColor = VoidNavy),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(50.dp).testTag("start_match_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.start_match), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                "بانتظار قائد الغرفة لبدء المواجهة...",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQrScanner) {
        QrRoomScannerDialog(
            onCodeScanned = { code ->
                showQrScanner = false
                roomCodeInput = code
                onJoinRoom(code)
            },
            onDismiss = { showQrScanner = false }
        )
    }
}
