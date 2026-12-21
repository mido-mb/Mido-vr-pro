package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TagFaces
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GameRoom
import com.example.data.ImageUtils
import com.example.data.RoomHitEvent
import com.example.data.RoomPlayerState
import com.example.data.RoomStatus
import com.example.game.FireMode
import com.example.game.GunsmithLoadout
import com.example.game.ProControlsPrefs
import com.example.game.QuickEmotes
import com.example.game.SoundFxEngine
import com.example.game.SpatialOrientationEngine
import com.example.game.TeamSide
import com.example.game.TeamUtils
import com.example.game.WeaponArsenal
import com.example.ui.components.CameraPermissionGateBanner
import com.example.ui.components.CircularMiniRadar
import com.example.ui.components.DamageDirectionArc
import com.example.ui.components.FirstPersonWeaponAndReticle
import com.example.ui.components.HeadshotBanner
import com.example.ui.components.KillFeedEntry
import com.example.ui.components.KillFeedStrip
import com.example.ui.components.LiveCameraBackground
import com.example.ui.components.RadarBlip
import com.example.ui.components.SnapshotStat
import com.example.ui.components.VictorySnapshotSharer
import com.example.ui.components.VictoryStatsRow
import com.example.ui.components.rememberCameraPermissionState
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import com.example.data.hideFaceInBodyPhoto
import com.example.data.bodySignature; import com.example.data.bodySignatureSimilarity; import com.example.face.FaceIdentity; import com.example.ui.components.LiveFaceTargetOverlay; import com.example.ui.components.TrackedFaceMarker; import com.example.ui.components.isCrosshairInsideFace; import androidx.camera.core.ImageAnalysis; import com.google.mlkit.vision.common.InputImage; import com.google.mlkit.vision.face.FaceContour; import com.google.mlkit.vision.face.FaceDetection; import com.google.mlkit.vision.face.FaceDetectorOptions; import com.google.mlkit.vision.face.FaceLandmark; import java.util.concurrent.Executors; import android.util.Base64; import java.io.ByteArrayOutputStream; import android.graphics.Bitmap

@Composable
fun PvpArenaScreen(
    room: GameRoom,
    myUid: String,
    initialWeaponId: String,
    loadout: GunsmithLoadout = GunsmithLoadout(),
    invertGyro: Boolean,
    sensitivity: Float,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    peerStates: Map<String, RoomPlayerState>,
    incomingHits: List<RoomHitEvent>,
    onSyncTelemetry: (
        hp: Long,
        alive: Boolean,
        healingActive: Boolean,
        healEndsAt: Long,
        yaw: Double,
        pitch: Double,
        kills: Long,
        deaths: Long,
        score: Long,
        shieldActive: Boolean,
        quickEmote: String,
        emoteAtEpochMs: Long
    ) -> Unit,
    onFireHit: (targetUid: String, weaponId: String, isHeadshot: Boolean, damage: Long) -> Unit,
    onFireFlashbang: (targetUid: String, weaponId: String) -> Unit = { _, _ -> },
    onConsumeHit: (hitId: String) -> Unit,
    onFinishMatch: (winnerUid: String, winnerName: String) -> Unit,
    onRecordOutcome: (kills: Long, deaths: Long, won: Boolean) -> Unit,
    onRematch: () -> Unit = {},
    onFaceTemplateUpdated: (String) -> Unit = {}, onLeave: () -> Unit
) {
    BackHandler { onLeave() }
    var identifiedUid by remember { mutableStateOf<String?>(null) }
    var identifiedConfidence by remember { mutableFloatStateOf(0f) }
    var latestPeerStates by remember { mutableStateOf(peerStates) }
    var latestRoomMembers by remember { mutableStateOf(room.memberUids) }
    LaunchedEffect(peerStates) { latestPeerStates = peerStates }
    LaunchedEffect(room.memberUids) { latestRoomMembers = room.memberUids }
    var trackedFaces by remember { mutableStateOf<List<TrackedFaceMarker>>(emptyList()) }
    var lastFaceSeenAtMs by remember { mutableLongStateOf(0L) }
    var cameraViewW by remember { mutableFloatStateOf(0f) }
    var cameraViewH by remember { mutableFloatStateOf(0f) }
    var optimisticPeerHp by remember { mutableStateOf<Map<String, Pair<Long, Long>>>(emptyMap()) } // uid -> (hp, expiresAtMs)
    var lastKillSentAt by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var lastDamagePop by remember { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(lastDamagePop) {
        if (lastDamagePop != null) {
            delay(650L)
            lastDamagePop = null
        }
    }
    val faceVotes = remember { mutableListOf<String>() }
    val localFaceTemplates = remember { mutableMapOf<String, String>() }
    var lastFaceMatchAt by remember { mutableStateOf(0L) }
    var lastFaceAnalyzeAt by remember { mutableStateOf(0L) }
    var lastBodySigAt by remember { mutableStateOf(0L) }
    var liveBodySig by remember { mutableStateOf("") }
    var selfTemplateUpdated by remember { mutableStateOf(false) }
    val faceDetector = remember {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setMinFaceSize(0.10f)
                .build()
        )
    }
    val faceExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(faceDetector) { onDispose { faceDetector.close(); faceExecutor.shutdown() } }
    val faceAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build().also { useCase ->
                useCase.setAnalyzer(faceExecutor) { proxy ->
                    val now = System.currentTimeMillis()
                    val media = proxy.image
                    if (media == null || now - lastFaceAnalyzeAt < 100L) {
                        proxy.close()
                    } else {
                        lastFaceAnalyzeAt = now
                        val rotation = proxy.imageInfo.rotationDegrees
                        val imgW = (if (rotation == 90 || rotation == 270) proxy.height else proxy.width).coerceAtLeast(1)
                        val imgH = (if (rotation == 90 || rotation == 270) proxy.width else proxy.height).coerceAtLeast(1)
                        val imgAspect = imgW.toFloat() / imgH.toFloat()
                        if (now - lastBodySigAt > 1200L) {
                            lastBodySigAt = now
                            try {
                                val bmp = proxy.toBitmap()
                                val scaled = Bitmap.createScaledBitmap(bmp, 160, (160f * bmp.height / bmp.width.coerceAtLeast(1)).toInt().coerceAtLeast(1), true)
                                val out = ByteArrayOutputStream()
                                scaled.compress(Bitmap.CompressFormat.JPEG, 50, out)
                                liveBodySig = bodySignature(Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
                            } catch (_: Exception) { }
                        }
                        val input = InputImage.fromMediaImage(media, rotation)
                        faceDetector.process(input)
                            .addOnSuccessListener { faces ->
                                val candidates = latestPeerStates
                                    .filter { it.key != myUid && it.value.alive && (localFaceTemplates[it.key] ?: it.value.faceTemplate).isNotBlank() }
                                    .mapValues { localFaceTemplates[it.key] ?: it.value.faceTemplate }
                                val bodyBoost = if (liveBodySig.isBlank()) emptyMap() else candidates.keys.associateWith {
                                    bodySignatureSimilarity(liveBodySig, latestPeerStates[it]?.bodyIdSignature ?: "").toFloat()
                                }
                                val livingOpponents = latestRoomMembers.filter { uid ->
                                    uid != myUid && (latestPeerStates[uid]?.alive ?: true)
                                }
                                val singleOpponentUid = if (livingOpponents.size == 1) livingOpponents.first() else null
                                val landmarkTypes = listOf(
                                    FaceLandmark.LEFT_EYE, FaceLandmark.RIGHT_EYE, FaceLandmark.NOSE_BASE,
                                    FaceLandmark.MOUTH_LEFT, FaceLandmark.MOUTH_RIGHT, FaceLandmark.MOUTH_BOTTOM,
                                    FaceLandmark.LEFT_CHEEK, FaceLandmark.RIGHT_CHEEK
                                )

                                val markers = faces.map { face ->
                                    val tmpl = FaceIdentity.template(face)
                                    val match = if (tmpl != null) FaceIdentity.identify(tmpl, candidates, bodyBoost) else null
                                    val resolvedUid = match?.uid ?: singleOpponentUid
                                    val isVerified = match != null
                                    val peer = resolvedUid?.let { latestPeerStates[it] }
                                    val box = face.boundingBox
                                    val lmPts = landmarkTypes.mapNotNull { type ->
                                        face.getLandmark(type)?.position?.let { pt ->
                                            (pt.x / imgW).coerceIn(0f, 1f) to (pt.y / imgH).coerceIn(0f, 1f)
                                        }
                                    }
                                    fun contourPts(type: Int) = face.getContour(type)?.points.orEmpty().map { pt ->
                                        (pt.x / imgW).coerceIn(0f, 1f) to (pt.y / imgH).coerceIn(0f, 1f)
                                    }
                                    TrackedFaceMarker(
                                        uid = resolvedUid,
                                        displayName = peer?.displayName ?: if (resolvedUid != null) "خصم" else "غير معروف",
                                        isVerifiedMatch = isVerified,
                                        confidence = match?.confidence ?: 0f,
                                        hp = peer?.hp ?: 100L,
                                        maxHp = peer?.maxHp ?: 100L,
                                        alive = peer?.alive ?: true,
                                        shieldActive = peer?.shieldActive ?: false,
                                        healingActive = peer?.healingActive ?: false,
                                        left = (box.left.toFloat() / imgW).coerceIn(0f, 1f),
                                        top = (box.top.toFloat() / imgH).coerceIn(0f, 1f),
                                        right = (box.right.toFloat() / imgW).coerceIn(0f, 1f),
                                        bottom = (box.bottom.toFloat() / imgH).coerceIn(0f, 1f),
                                        imageAspect = imgAspect,
                                        landmarks = lmPts,
                                        faceOvalPoints = contourPts(FaceContour.FACE),
                                        leftEyePoints = contourPts(FaceContour.LEFT_EYE),
                                        rightEyePoints = contourPts(FaceContour.RIGHT_EYE),
                                        mouthPoints = contourPts(FaceContour.UPPER_LIP_TOP) + contourPts(FaceContour.LOWER_LIP_BOTTOM).reversed()
                                    )
                                }
                                if (markers.isNotEmpty()) {
                                    trackedFaces = markers
                                    lastFaceSeenAtMs = System.currentTimeMillis()
                                }

                                val best = faces.mapNotNull { face ->
                                    FaceIdentity.template(face)?.let { t ->
                                        FaceIdentity.identify(t, candidates, bodyBoost)?.let { m -> m to t }
                                    }
                                }.maxByOrNull { it.first.confidence }
                                if (best != null) {
                                    faceVotes.add(best.first.uid)
                                    while (faceVotes.size > 5) faceVotes.removeAt(0)
                                    if (faceVotes.count { it == best.first.uid } >= 3) {
                                        identifiedUid = best.first.uid
                                        identifiedConfidence = best.first.confidence
                                        lastFaceMatchAt = System.currentTimeMillis()
                                        if (best.first.confidence >= 0.78f) {
                                            candidates[best.first.uid]?.let {
                                                localFaceTemplates[best.first.uid] = FaceIdentity.blend(it, best.second, 0.05f)
                                            }
                                        }
                                    }
                                    val myTemplate = latestPeerStates[myUid]?.faceTemplate ?: ""
                                    if (!selfTemplateUpdated && myTemplate.isNotBlank()) {
                                        val selfMatch = FaceIdentity.identify(best.second, mapOf(myUid to myTemplate))
                                        if (selfMatch != null && selfMatch.distance < 0.05f && selfMatch.confidence > 0.70f) {
                                            selfTemplateUpdated = true
                                            onFaceTemplateUpdated(FaceIdentity.blend(myTemplate, best.second, 0.05f))
                                        }
                                    }
                                } else {
                                    faceVotes.add("")
                                    while (faceVotes.size > 5) faceVotes.removeAt(0)
                                    if (System.currentTimeMillis() - lastFaceMatchAt > 2500L) identifiedUid = null
                                }
                            }
                            .addOnCompleteListener { proxy.close() }
                    }
                }
            }
    }

    val context = LocalContext.current
    val proControls = remember(context) { ProControlsPrefs.load(context) }
    val isTeamMode = TeamUtils.isTeamMode(room)
    val myTeam = TeamUtils.teamForMember(room, myUid)
    val scope = rememberCoroutineScope()
    val (hasCamera, requestCamera) = rememberCameraPermissionState()
    val orientationEngine = remember { SpatialOrientationEngine(context) }
    val soundFx = remember { SoundFxEngine(context) }

    // Weapon state declared before gyro effect so ADS drives Pro Gyro sensitivity
    val baseWeapon = remember(initialWeaponId) { WeaponArsenal.byId(initialWeaponId) }
    val currentWeapon = remember(baseWeapon, loadout) { loadout.applyTo(baseWeapon) }
    var isAds by remember { mutableStateOf(false) }

    LaunchedEffect(invertGyro, sensitivity, soundEnabled, hapticsEnabled, isAds, proControls.adsGyroSensitivity) {
        orientationEngine.invertPitch = invertGyro
        orientationEngine.sensitivity = if (isAds) sensitivity * proControls.adsGyroSensitivity else sensitivity
        soundFx.soundEnabled = soundEnabled
        soundFx.hapticsEnabled = hapticsEnabled
    }

    DisposableEffect(Unit) {
        orientationEngine.start()
        onDispose { orientationEngine.stop() }
    }

    val orientation by orientationEngine.orientation.collectAsStateWithLifecycle()

    // Player live combat stats
    var myHp by remember { mutableIntStateOf(100) }
    var alive by remember { mutableStateOf(true) }
    var respawnSec by remember { mutableIntStateOf(0) }
    var kills by remember { mutableLongStateOf(0L) }
    var deaths by remember { mutableLongStateOf(0L) }
    var matchScore by remember { mutableLongStateOf(0L) }
    var matchPoints by remember { mutableLongStateOf(0L) } // top scoreboard: +1 per kill
    var shotsFired by remember { mutableIntStateOf(0) }
    var shotsHit by remember { mutableIntStateOf(0) }
    var headshotCount by remember { mutableIntStateOf(0) }
    var totalDamageDealt by remember { mutableIntStateOf(0) }
    var currentStreak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var streakBannerText by remember { mutableStateOf<String?>(null) }
    var empReady by remember { mutableStateOf(false) }
    var outcomeRecorded by remember { mutableStateOf(false) }
    var damageFlash by remember { mutableFloatStateOf(0f) }
    var damageDirDeg by remember { mutableFloatStateOf(0f) }
    var damageDirAlpha by remember { mutableFloatStateOf(0f) }
    var shakeIntensity by remember { mutableFloatStateOf(0f) }
    var lastAttackerLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(streakBannerText) {
        if (streakBannerText != null) {
            delay(2800L)
            streakBannerText = null
        }
    }

    // Tactical Gadgets: Flashbang & Energy Shield
    var flashCooldownSec by remember { mutableIntStateOf(0) }
    var blindOverlayAlpha by remember { mutableFloatStateOf(0f) }; var flashBlindStartedAtMs by remember { mutableLongStateOf(0L) }
    var sendFlashPulseAlpha by remember { mutableFloatStateOf(0f) }
    var shieldActiveMs by remember { mutableLongStateOf(0L) }
    var shieldCooldownSec by remember { mutableIntStateOf(0) }; var shieldHp by remember { mutableIntStateOf(0) }; var shieldVisualAlpha by remember { mutableFloatStateOf(0f) }
    val isShieldActive = shieldActiveMs > 0L && shieldHp > 0

    // Quick Tactical Emotes
    var showEmoteBar by remember { mutableStateOf(false) }
    var myQuickEmote by remember { mutableStateOf("") }
    var myEmoteAtMs by remember { mutableStateOf(0L) }
    var lastSeenEmoteTimestamps by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }

    // Strict 7-second healing fire lock
    var healRemainingSec by remember { mutableIntStateOf(0) }
    var healEndsAtMs by remember { mutableStateOf(0L) }
    val isHealingLocked = healRemainingSec > 0

    var ammo by remember(currentWeapon.id) { mutableIntStateOf(currentWeapon.magazineSize) }
    var isReloading by remember { mutableStateOf(false) }
    var isAutoFiring by remember { mutableStateOf(false) }
    var lastShotAt by remember { mutableStateOf(0L) }
    var recoilAmount by remember { mutableFloatStateOf(0f) }
    var muzzleFlash by remember { mutableFloatStateOf(0f) }
    var tracerAlpha by remember { mutableFloatStateOf(0f) }
    var hitMarker by remember { mutableFloatStateOf(0f) }
    var isHeadshotHit by remember { mutableStateOf(false) }
    var showHeadshotBanner by remember { mutableStateOf(false) }

    val killFeed = remember { mutableStateListOf<KillFeedEntry>() }

    // Opponents positioned in real 3D angles around the arena (never glued to screen!)
    val opponents = remember(peerStates, myUid, room.memberUids) {
        room.memberUids.filter { it != myUid }.mapIndexed { idx, uid ->
            val state = peerStates[uid] ?: RoomPlayerState(userId = uid, displayName = "خصم ${idx + 1}")
            val baseYaw = SpatialOrientationEngine.normalizeAngleDeg(idx * 55f - 20f)
            val anchorYaw = SpatialOrientationEngine.normalizeAngleDeg(baseYaw + (state.yawDeg.toFloat() * 0.35f))
            Triple(uid, state, anchorYaw)
        }
    }

    // Play ping when an opponent sends a fresh emote
    LaunchedEffect(peerStates) {
        val updated = lastSeenEmoteTimestamps.toMutableMap()
        peerStates.forEach { (uid, st) ->
            if (uid != myUid && st.quickEmote.isNotBlank() && st.emoteAtEpochMs > (updated[uid] ?: 0L)) {
                updated[uid] = st.emoteAtEpochMs
                if (System.currentTimeMillis() - st.emoteAtEpochMs < 8000L) {
                    soundFx.playEmotePing()
                }
            }
        }
        lastSeenEmoteTimestamps = updated
    }

    // Process incoming real-time hits & FLASH events from opponents
    LaunchedEffect(incomingHits) {
        for (hit in incomingHits) {
            if (hit.id.isNotBlank()) {
                onConsumeHit(hit.id)
                if (alive && room.status == RoomStatus.PLAYING.name) {
                    val attackerEntry = opponents.firstOrNull { it.first == hit.attackerUid }
                    if (attackerEntry != null) {
                        val relYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, attackerEntry.third)
                        damageDirDeg = relYaw - 90f
                        damageDirAlpha = 1f
                    } else {
                        damageDirDeg = -90f
                        damageDirAlpha = 0.8f
                    }

                    if (hit.hitZone == "FLASH") {
                        flashBlindStartedAtMs = System.currentTimeMillis(); blindOverlayAlpha = flashBlindAlpha(0L)
                        shakeIntensity = 10f
                        lastAttackerLabel = "⚡ ${hit.attackerName} أعمى رؤيتك!"
                        soundFx.playFlashbang()
                    } else {
                        val rawDmg = hit.damage.toInt()
                        val shieldUp = shieldActiveMs > 0L && shieldHp > 0; val absorbed = if (shieldUp) minOf(shieldHp, rawDmg) else 0; if (absorbed > 0) { shieldHp -= absorbed; if (shieldHp <= 0) { shieldHp = 0; shieldActiveMs = 0L } }; val effectiveDmg = rawDmg - absorbed
                        myHp = (myHp - effectiveDmg).coerceAtLeast(0)
                        damageFlash = if (absorbed > 0) 0.45f else 1f
                        shakeIntensity = if (absorbed > 0) 5f else 13f
                        lastAttackerLabel = if (absorbed > 0) {
                            "${hit.attackerName} -$effectiveDmg (درع)"
                        } else {
                            "${hit.attackerName} -$effectiveDmg"
                        }
                        soundFx.playDamageTaken()
                        if (myHp <= 0) {
                            alive = false
                            deaths += 1L
                            currentStreak = 0
                            respawnSec = 3; shieldActiveMs = 0L; shieldHp = 0
                            healRemainingSec = 0
                            healEndsAtMs = 0L
                            killFeed.add(
                                KillFeedEntry(
                                    id = System.currentTimeMillis(),
                                    killer = hit.attackerName,
                                    victim = "أنت",
                                    weaponTag = hit.weaponId,
                                    isHeadshot = hit.hitZone == "HEAD"
                                )
                            )
                            if (killFeed.size > 4) killFeed.removeAt(0)
                        }
                    }
                }
            }
        }
    }

    // Respawn timer
    LaunchedEffect(alive) {
        if (!alive) {
            while (respawnSec > 0) {
                delay(1000L)
                respawnSec -= 1
            }
            myHp = 100
            alive = true
            lastAttackerLabel = null
        }
    }

    // 7-second healing lock countdown
    LaunchedEffect(isHealingLocked) {
        if (isHealingLocked) {
            soundFx.playHealStart()
            while (healRemainingSec > 0 && alive) {
                delay(1000L)
                healRemainingSec = (healRemainingSec - 1).coerceAtLeast(0)
                myHp = (myHp + 13).coerceAtMost(100)
            }
            if (alive) {
                myHp = 100
                healEndsAtMs = 0L
                soundFx.playHealComplete()
            }
        }
    }

    // Gadget cooldown ticker (1s)
    LaunchedEffect(room.roomCode) {
        while (true) {
            delay(1000L)
            if (flashCooldownSec > 0) flashCooldownSec -= 1
            if (shieldCooldownSec > 0) shieldCooldownSec -= 1
        }
    }

    // Headshot banner auto-hide
    LaunchedEffect(showHeadshotBanner) {
        if (showHeadshotBanner) {
            delay(850L)
            showHeadshotBanner = false
        }
    }

    // Periodic smooth telemetry sync (low bandwidth, fast feel)
    LaunchedEffect(room.roomCode) {
        while (true) {
            delay(450L)
            onSyncTelemetry(
                myHp.toLong(),
                alive,
                isHealingLocked,
                healEndsAtMs,
                orientation.yawDeg.toDouble(),
                orientation.pitchDeg.toDouble(),
                kills,
                deaths,
                matchPoints,
                (shieldActiveMs > 0L && shieldHp > 0),
                myQuickEmote,
                myEmoteAtMs
            )
        }
    }

    // Smooth visual decay loop (50ms)
    LaunchedEffect(Unit) {
        var lastTick = System.currentTimeMillis()
        while (true) {
            delay(50L)
            val now = System.currentTimeMillis()
            val dt = now - lastTick
            lastTick = now

            if (recoilAmount > 0f) recoilAmount = (recoilAmount - 0.15f).coerceAtLeast(0f)
            if (muzzleFlash > 0f) muzzleFlash = (muzzleFlash - 0.26f).coerceAtLeast(0f)
            if (tracerAlpha > 0f) tracerAlpha = (tracerAlpha - 0.22f).coerceAtLeast(0f)
            if (hitMarker > 0f) hitMarker = (hitMarker - 0.18f).coerceAtLeast(0f)
            if (damageFlash > 0f) damageFlash = (damageFlash - 0.10f).coerceAtLeast(0f)
            if (damageDirAlpha > 0f) damageDirAlpha = (damageDirAlpha - 0.06f).coerceAtLeast(0f)
            if (sendFlashPulseAlpha > 0f) sendFlashPulseAlpha = (sendFlashPulseAlpha - 0.12f).coerceAtLeast(0f)
            if (blindOverlayAlpha > 0f) blindOverlayAlpha = flashBlindAlpha(System.currentTimeMillis() - flashBlindStartedAtMs) // exactly 3s, see FlashBlind.kt
            if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - 2.2f).coerceAtLeast(0f)
            if (shieldActiveMs > 0L) { shieldActiveMs = (shieldActiveMs - dt).coerceAtLeast(0L); if (shieldActiveMs == 0L) shieldHp = 0 }; val shieldTargetAlpha = if (shieldActiveMs > 0L && shieldHp > 0) 1f else 0f; val shieldFadeStep = (dt / 350f).coerceIn(0f, 1f); shieldVisualAlpha = if (shieldVisualAlpha < shieldTargetAlpha) minOf(shieldTargetAlpha, shieldVisualAlpha + shieldFadeStep) else maxOf(shieldTargetAlpha, shieldVisualAlpha - shieldFadeStep)
            if (trackedFaces.isNotEmpty() && now - lastFaceSeenAtMs > 650L) {
                trackedFaces = emptyList()
            }
            if (optimisticPeerHp.isNotEmpty()) {
                val pruned = optimisticPeerHp.filterValues { now < it.second }
                if (pruned.size != optimisticPeerHp.size) optimisticPeerHp = pruned
            }
        }
    }

    val fovHalf = if (isAds) 42f / currentWeapon.adsZoom else 42f

    // Sync live tracked face markers with latest authoritative or optimistic HP & status
    val nowForHud = System.currentTimeMillis()
    val displayTrackedFaces = remember(trackedFaces, peerStates, optimisticPeerHp, nowForHud) {
        trackedFaces.map { marker ->
            val uid = marker.uid
            val peer = uid?.let { peerStates[it] }
            val optEntry = uid?.let { optimisticPeerHp[it] }?.takeIf { nowForHud < it.second }
            if (peer != null) {
                marker.copy(
                    displayName = peer.displayName,
                    hp = optEntry?.first ?: peer.hp,
                    maxHp = peer.maxHp,
                    alive = peer.alive,
                    shieldActive = peer.shieldActive,
                    healingActive = peer.healingActive
                )
            } else if (optEntry != null) {
                marker.copy(hp = optEntry.first)
            } else {
                marker
            }
        }
    }
    val liveTrackedOpponentUids = remember(displayTrackedFaces) {
        displayTrackedFaces.mapNotNull { it.uid }.toSet()
    }

    // Determine if center crosshair is locked onto a live detected face first,
    // then fall back seamlessly to spatial OpponentBodyCard targeting.
    var lockedTarget: Triple<RoomPlayerState, Boolean, Float>? = null
    for (face in displayTrackedFaces) {
        val faceUid = face.uid ?: continue
        if (TeamUtils.isTeammate(room, myUid, faceUid)) continue
        val peer = opponents.firstOrNull { it.first == faceUid }?.second
            ?: RoomPlayerState(userId = faceUid, displayName = face.displayName, hp = face.hp, maxHp = face.maxHp, alive = face.alive, shieldActive = face.shieldActive)
        if (!peer.alive) continue
        if (isCrosshairInsideFace(face, cameraViewW, cameraViewH)) {
            lockedTarget = Triple(peer, true, 0f)
            break
        }
    }
    if (lockedTarget == null) {
        for ((_, peer, anchorYaw) in opponents) {
            if (!peer.alive || TeamUtils.isTeammate(room, myUid, peer.userId)) continue
            val dYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, anchorYaw)
            val dPitch = (peer.pitchDeg.toFloat() * 0.25f) - orientation.pitchDeg
            if (abs(dYaw) <= 9.5f && abs(dPitch) <= 22f) {
                val headBounds = peer.bodyBounds.split(",").mapNotNull { it.toFloatOrNull() }.takeIf { it.size >= 8 }
                val isHeadshot = if (headBounds != null) {
                    val headCx = (headBounds[4] + headBounds[6]) / 2f
                    val headCy = (headBounds[5] + headBounds[7]) / 2f
                    val headHalfW = (headBounds[6] - headBounds[4]) / 2f
                    val headHalfH = (headBounds[7] - headBounds[5]) / 2f
                    abs(dYaw - (headCx - 0.5f) * 18f) <= headHalfW * 18f + 2f && abs(dPitch + (0.5f - headCy) * 28f) <= headHalfH * 28f + 1.5f
                } else dPitch <= -6.5f || (dPitch <= -4.5f && abs(dYaw) <= 3.2f)
                lockedTarget = Triple(peer, isHeadshot, dYaw)
                break
            }
        }
    }

    fun triggerReload() {
        if (isReloading || ammo >= currentWeapon.magazineSize) return
        isReloading = true
        soundFx.playReload()
        scope.launch {
            delay(currentWeapon.reloadTimeMs)
            ammo = currentWeapon.magazineSize
            isReloading = false
        }
    }

    fun triggerFlashbang() {
        if (!alive || flashCooldownSec > 0 || room.status != RoomStatus.PLAYING.name) return
        flashCooldownSec = 16
        sendFlashPulseAlpha = 0.45f
        shakeIntensity = 7f
        soundFx.playFlashbang()
        opponents.forEach { (uid, peer, _) ->
            if (peer.alive && !TeamUtils.isTeammate(room, myUid, uid)) {
                onFireFlashbang(uid, currentWeapon.id)
            }
        }
    }

    fun triggerEmpStreak() {
        if (!alive || !empReady || room.status != RoomStatus.PLAYING.name) return
        empReady = false
        sendFlashPulseAlpha = 0.65f
        shakeIntensity = 11f
        soundFx.playFlashbang()
        streakBannerText = "⚡ تم إطلاق نبضة EMP على جميع الخصوم!"
        opponents.forEach { (uid, peer, _) ->
            if (peer.alive && !TeamUtils.isTeammate(room, myUid, uid)) {
                onFireFlashbang(uid, "EMP")
            }
        }
    }

    fun triggerShield() {
        if (!alive || shieldCooldownSec > 0 || isShieldActive || room.status != RoomStatus.PLAYING.name) return
        shieldActiveMs = 4500L; shieldHp = 60
        shieldCooldownSec = 18
        soundFx.playShieldActivate()
        onSyncTelemetry(
            myHp.toLong(),
            alive,
            isHealingLocked,
            healEndsAtMs,
            orientation.yawDeg.toDouble(),
            orientation.pitchDeg.toDouble(),
            kills,
            deaths,
            matchPoints,
            true,
            myQuickEmote,
            myEmoteAtMs
        )
    }

    fun sendQuickEmote(text: String) {
        val now = System.currentTimeMillis()
        myQuickEmote = text
        myEmoteAtMs = now
        showEmoteBar = false
        soundFx.playEmotePing()
        onSyncTelemetry(
            myHp.toLong(),
            alive,
            isHealingLocked,
            healEndsAtMs,
            orientation.yawDeg.toDouble(),
            orientation.pitchDeg.toDouble(),
            kills,
            deaths,
            matchPoints,
            (shieldActiveMs > 0L && shieldHp > 0),
            text,
            now
        )
    }

    fun fireShot() {
        if (!alive || isReloading || isHealingLocked || room.status != RoomStatus.PLAYING.name) return
        val now = System.currentTimeMillis()
        if (now - lastShotAt < currentWeapon.fireRateMs) return
        if (ammo <= 0) {
            triggerReload()
            return
        }
        lastShotAt = now
        ammo = (ammo - 1).coerceAtLeast(0)
        shotsFired += 1
        recoilAmount = (recoilAmount + currentWeapon.recoilKick * 0.42f).coerceAtMost(1f)
        muzzleFlash = 1f
        tracerAlpha = 1f
        shakeIntensity = (currentWeapon.recoilKick * 7.2f).coerceIn(2.5f, 10.5f)
        soundFx.playShot(currentWeapon.category)

        val targetHit = lockedTarget
        if (targetHit != null) {
            val (peer, isHeadshot, _) = targetHit
            val rawDmg = (currentWeapon.damage * (if (isHeadshot) currentWeapon.headshotMultiplier else 1f))
                .roundToInt()
                .coerceIn(5, 140)
            shotsHit += 1
            totalDamageDealt += rawDmg
            hitMarker = 1f
            isHeadshotHit = isHeadshot
            soundFx.playHitMarker(isHeadshot)
            onFireHit(peer.userId, currentWeapon.id, isHeadshot, rawDmg.toLong())
            matchScore += if (isHeadshot) 35L else 15L
            if (isHeadshot) {
                headshotCount += 1
                showHeadshotBanner = true
                soundFx.playHeadshotKill()
            }
            val estDmg = if (peer.shieldActive) (rawDmg - 60).coerceAtLeast(0) else rawDmg
            val prevHp = optimisticPeerHp[peer.userId]?.takeIf { now < it.second }?.first ?: peer.hp
            val nextHp = (prevHp - estDmg).coerceAtLeast(0L)
            optimisticPeerHp = optimisticPeerHp + (peer.userId to (nextHp to (now + 950L)))
            lastDamagePop = peer.userId to "-$estDmg"
            val lastKillAt = lastKillSentAt[peer.userId] ?: 0L
            if (nextHp <= 0L && now - lastKillAt > 2500L) {
                lastKillSentAt = lastKillSentAt + (peer.userId to now)
                kills += 1
                matchPoints += 1L
                matchScore += 100L
                currentStreak += 1
                if (currentStreak > bestStreak) bestStreak = currentStreak
                if (currentStreak == 3) {
                    shieldActiveMs = 5000L
                    shieldHp = 60
                    streakBannerText = "🔥 سلسلة 3! تم تفعيل درع سريع!"
                    soundFx.playShieldActivate()
                } else if (currentStreak == 5) {
                    empReady = true
                    streakBannerText = "⚡ سلسلة 5! نبضة EMP جاهزة!"
                    soundFx.playHeadshotKill()
                }
                killFeed.add(
                    KillFeedEntry(
                        id = now,
                        killer = "أنت",
                        victim = peer.displayName,
                        weaponTag = currentWeapon.name,
                        isHeadshot = isHeadshot
                    )
                )
                if (killFeed.size > 4) killFeed.removeAt(0)
                if (kills >= room.targetKills) {
                    val myName = peerStates[myUid]?.displayName ?: "بطل mido vr"
                    onFinishMatch(myUid, myName)
                }
            }
        } else {
            isHeadshotHit = false
        }
        if (ammo <= 0) triggerReload()
    }

    LaunchedEffect(isAutoFiring, isHealingLocked, isReloading, alive) {
        while (isAutoFiring && !isHealingLocked && !isReloading && alive) {
            fireShot()
            if (currentWeapon.fireMode == FireMode.SEMI) break
            delay(currentWeapon.fireRateMs.coerceAtLeast(50L))
        }
    }

    // Optional Pro Auto-Fire when locked onto opponent face or body
    val hasPvpLockNow = lockedTarget != null
    LaunchedEffect(proControls.autoFireOnLock, hasPvpLockNow, isHealingLocked, isReloading, alive, room.status) {
        if (!proControls.autoFireOnLock) return@LaunchedEffect
        while (room.status == RoomStatus.PLAYING.name && alive && !isHealingLocked && !isReloading && lockedTarget != null) {
            fireShot()
            delay(currentWeapon.fireRateMs.coerceAtLeast(100L))
        }
    }

    val matchFinished = room.status == RoomStatus.FINISHED.name
    LaunchedEffect(matchFinished) {
        if (matchFinished && !outcomeRecorded) {
            outcomeRecorded = true
            onRecordOutcome(kills, deaths, room.winnerUid == myUid)
        }
    }

    val radarSweep by rememberInfiniteTransition(label = "pvp_radar").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )

    val shakeX = if (shakeIntensity > 0.3f) ((Random.nextFloat() - 0.5f) * shakeIntensity * 2f).roundToInt() else 0
    val shakeY = if (shakeIntensity > 0.3f) ((Random.nextFloat() - 0.5f) * shakeIntensity * 2f).roundToInt() else 0

    val radarBlips = opponents.filter { it.second.alive }.map { (uid, peer, anchorYaw) ->
        val isMate = TeamUtils.isTeammate(room, myUid, uid)
        RadarBlip(
            relYawDeg = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, anchorYaw),
            color = when {
                isMate -> EmeraldHeal
                peer.shieldActive -> ElectricCyan
                else -> CrimsonAlert
            },
            sizePx = if (currentStreak >= 3) 8f else 6.5f
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .offset { IntOffset(shakeX, shakeY) }
            .then(
                if (shieldVisualAlpha > 0.01f) Modifier.border(4.dp, ElectricCyan.copy(alpha = 0.72f * shieldVisualAlpha))
                else Modifier
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    orientationEngine.applyManualDrag(
                        deltaXDeg = -dragAmount.x * 0.14f,
                        deltaYDeg = dragAmount.y * 0.12f
                    )
                }
            }
    ) {
        if (hasCamera) {
            LiveCameraBackground(modifier = Modifier.fillMaxSize(), imageAnalysis = faceAnalysis)
        } else {
            CameraPermissionGateBanner(onRequestPermission = requestCamera)
        }

        // Spatial Opponent Body Targets
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            val density = LocalDensity.current

            opponents.forEach { (_, peer, anchorYaw) ->
                if (peer.userId in liveTrackedOpponentUids) return@forEach
                val dYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, anchorYaw)
                val dPitch = (peer.pitchDeg.toFloat() * 0.25f) - orientation.pitchDeg
                if (abs(dYaw) <= fovHalf * 1.15f) {
                    val px = widthPx / 2f + (dYaw / fovHalf) * (widthPx / 2f)
                    val py = heightPx / 2f - (dPitch / (fovHalf * 0.65f)) * (heightPx / 2f)
                    val targetW = (138f * (if (isAds) 1.25f else 1f)).dp
                    val targetH = (242f * (if (isAds) 1.25f else 1f)).dp
                    val wPx = with(density) { targetW.toPx() }
                    val hPx = with(density) { targetH.toPx() }

                    OpponentBodyCard(
                        peer = peer,
                        isLocked = lockedTarget?.first?.userId == peer.userId, isIdentified = identifiedUid == peer.userId,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (px - wPx / 2f).roundToInt(),
                                    (py - hPx / 2f).roundToInt()
                                )
                            }
                            .size(targetW, targetH)
                    )
                } else {
                    val onLeft = dYaw < 0f
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(if (onLeft) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onLeft) Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(peer.displayName.take(8), style = MaterialTheme.typography.labelSmall, color = Color.White)
                            if (!onLeft) Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Live AR face tracking brackets, contour outlines, landmark dots & HP bar
        LiveFaceTargetOverlay(
            faces = displayTrackedFaces,
            lockedUid = lockedTarget?.first?.userId,
            lastDamagePop = lastDamagePop,
            onViewportMeasured = { w, h ->
                cameraViewW = w
                cameraViewH = h
            },
            modifier = Modifier.fillMaxSize()
        )

        // First-person weapon & crosshair + laser + tracers
        FirstPersonWeaponAndReticle(
            weapon = currentWeapon,
            recoilAmount = recoilAmount,
            muzzleFlashAlpha = muzzleFlash,
            hitMarkerAlpha = hitMarker,
            isTargetLocked = lockedTarget != null,
            isHeadshotLocked = lockedTarget?.second == true,
            isAdsActive = isAds,
            isReloading = isReloading,
            isHealingLocked = isHealingLocked,
            loadout = loadout,
            tracerAlpha = tracerAlpha,
            isHeadshotHit = isHeadshotHit,
            modifier = Modifier.fillMaxSize()
        )

        DamageDirectionArc(
            angleDeg = damageDirDeg,
            alpha = damageDirAlpha,
            modifier = Modifier.fillMaxSize()
        )

        HeadshotBanner(
            visible = showHeadshotBanner,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-68).dp)
        )

        if (damageFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CrimsonAlert.copy(alpha = damageFlash * 0.42f))
            )
        }

        if (shieldVisualAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.22f * shieldVisualAlpha))))
            )
        }

        if (sendFlashPulseAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WarningAmber.copy(alpha = sendFlashPulseAlpha * 0.5f))
            )
        }

        // Blinded by opponent's Flashbang (~3s smooth fade)
        if (blindOverlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = blindOverlayAlpha.coerceIn(0f, 1f)))
            )
        }

        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = TacticalSurface.copy(alpha = 0.88f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                ) {
                    IconButton(onClick = onLeave) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave", tint = Color.White)
                    }
                }

                Surface(
                    color = TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isShieldActive -> ElectricCyan
                            isHealingLocked -> EmeraldHeal
                            myHp <= 30 -> CrimsonAlert
                            else -> ElectricCyan
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).width(130.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (isShieldActive) "SHIELD $shieldHp (${(shieldActiveMs / 1000L) + 1}s)" else "HP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isShieldActive) ElectricCyan else TextSecondary
                            )
                            Text(
                                "$myHp%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isHealingLocked) EmeraldHeal else Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { myHp / 100f },
                            color = if (isHealingLocked) EmeraldHeal else if (myHp <= 30) CrimsonAlert else ElectricCyan,
                            trackColor = VoidNavy,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))); if (isShieldActive) LinearProgressIndicator(progress = { shieldHp / 60f }, color = ElectricCyan, trackColor = VoidNavy, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Room Scoreboard chip
            Surface(
                color = TacticalSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("الغرفة", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(room.roomCode, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("إقصاءاتك", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("$kills/${room.targetKills}", style = MaterialTheme.typography.labelMedium, color = GoldRank)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("وفيات", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("$deaths", style = MaterialTheme.typography.labelMedium, color = CrimsonAlert)
                        }
                        if (isTeamMode) {
                            val alphaKills = room.memberUids
                                .filter { TeamUtils.teamForMember(room, it) == TeamSide.ALPHA }
                                .sumOf { if (it == myUid) kills else (peerStates[it]?.kills ?: 0L) }
                            val bravoKills = room.memberUids
                                .filter { TeamUtils.teamForMember(room, it) == TeamSide.BRAVO }
                                .sumOf { if (it == myUid) kills else (peerStates[it]?.kills ?: 0L) }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الفرق (${myTeam.arabicLabel})", style = MaterialTheme.typography.labelSmall, color = myTeam.color)
                                Text(
                                    "أزرق $alphaKills - $bravoKills أحمر",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("النقاط", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                room.memberUids.map { uid -> peerStates[uid] ?: RoomPlayerState(userId = uid, displayName = if (uid == myUid) "أنت" else "خصم") }
                                    .sortedByDescending { if (it.userId == myUid) matchPoints else it.score }
                                    .forEach { player ->
                                        Text("${player.displayName}: ${if (player.userId == myUid) matchPoints else player.score}", style = MaterialTheme.typography.labelSmall, color = if (player.userId == myUid) ElectricCyan else Color.White)
                                    }
                            }
                        }
                }
            }

            CircularMiniRadar(
                blips = radarBlips,
                sweepAngleDeg = radarSweep
            )
        }

        // Kill feed strip under radar
        if (killFeed.isNotEmpty() && !matchFinished) {
            KillFeedStrip(
                entries = killFeed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 92.dp, end = 14.dp)
            )
        }

        streakBannerText?.let { sb ->
            Surface(
                color = GoldRank.copy(alpha = 0.25f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, GoldRank),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 148.dp)
            ) {
                Text(
                    sb,
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldRank,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        val identifiedState = identifiedUid?.let { peerStates[it] }; if (identifiedState != null) { Surface(modifier = Modifier.align(Alignment.TopCenter).padding(top = 108.dp), shape = RoundedCornerShape(12.dp), color = Color(0xCC0B2A1A), border = BorderStroke(1.dp, Color(0xFF35E0A1))) { Text("🎯 تم التعرف: ${identifiedState.displayName} • HP ${identifiedState.hp.coerceAtLeast(0)} • ${(identifiedConfidence * 100).roundToInt()}%", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) } }; lastAttackerLabel?.let { lbl ->
            Surface(
                color = CrimsonAlert.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp)
            ) {
                Text(lbl, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            }
        }

        // Quick Tactical Emotes popup strip
        if (showEmoteBar && !matchFinished) {
            Surface(
                color = TacticalSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldRank.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 78.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickEmotes.all.forEach { emote ->
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable { sendQuickEmote(emote) }
                        ) {
                            Text(
                                emote,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Healing 7-second fire-lock indicator
        if (isHealingLocked && alive) {
            Surface(
                color = EmeraldHeal.copy(alpha = 0.22f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, EmeraldHeal),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldHeal)
                    Text(
                        "${stringResource(R.string.healing_locked)} (${healRemainingSec}s)",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldHeal
                    )
                }
            }
        }

        // Left controls: Gadgets (Flashbang + Shield + EMP Streak) + 7s Heal Lock button + Reload + Emotes
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 18.dp, bottom = 18.dp)
                .alpha(proControls.hudOpacity),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (empReady) {
                Surface(
                    color = GoldRank.copy(alpha = 0.30f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, GoldRank),
                    modifier = Modifier.clickable { triggerEmpStreak() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = "EMP", tint = GoldRank, modifier = Modifier.size(18.dp))
                        Text("إطلاق EMP (سلسلة 5)", style = MaterialTheme.typography.labelSmall, color = GoldRank, fontWeight = FontWeight.Bold)
                    }
                }
            }
            // Tactical Gadgets row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = if (flashCooldownSec > 0) VoidNavy.copy(alpha = 0.72f) else TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (flashCooldownSec > 0) Color.Gray else WarningAmber)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(enabled = flashCooldownSec == 0 && alive) { triggerFlashbang() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("pvp_flash_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.FlashOn,
                            contentDescription = "Flashbang",
                            tint = if (flashCooldownSec > 0) Color.Gray else WarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (flashCooldownSec > 0) "${flashCooldownSec}s" else "فلاش",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    color = if (isShieldActive) ElectricCyan.copy(alpha = 0.35f)
                    else if (shieldCooldownSec > 0) VoidNavy.copy(alpha = 0.72f)
                    else TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (shieldCooldownSec > 0 && !isShieldActive) Color.Gray else ElectricCyan)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(enabled = shieldCooldownSec == 0 && !isShieldActive && alive) { triggerShield() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("pvp_shield_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = "Energy Shield",
                            tint = if (isShieldActive) Color.White else if (shieldCooldownSec > 0) Color.Gray else ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            when {
                                isShieldActive -> "${(shieldActiveMs / 1000L) + 1}s"
                                shieldCooldownSec > 0 -> "${shieldCooldownSec}s"
                                else -> "درع"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Surface(
                color = if (isHealingLocked) EmeraldHeal.copy(alpha = 0.4f) else TacticalSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, EmeraldHeal)
            ) {
                Row(
                    modifier = Modifier
                        .clickable(enabled = !isHealingLocked && alive && myHp < 100) {
                            healRemainingSec = 7
                            healEndsAtMs = System.currentTimeMillis() + 7000L
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("pvp_heal_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Healing, contentDescription = "Heal", tint = EmeraldHeal)
                    Text(
                        if (isHealingLocked) "مغلق ${healRemainingSec}s" else "${stringResource(R.string.heal_button)} (7ث)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, currentWeapon.accentColor.copy(alpha = 0.5f))
                ) {
                    IconButton(onClick = { triggerReload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                }
                Surface(
                    color = if (showEmoteBar) GoldRank.copy(alpha = 0.25f) else TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldRank.copy(alpha = 0.6f))
                ) {
                    IconButton(onClick = { showEmoteBar = !showEmoteBar }) {
                        Icon(Icons.Default.TagFaces, contentDescription = "Emotes", tint = GoldRank)
                    }
                }
            }
        }

        // Right controls: Ammo + ADS + Fire Trigger
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 20.dp, bottom = 18.dp)
                .alpha(proControls.hudOpacity),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = TacticalSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, currentWeapon.accentColor.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(currentWeapon.name, style = MaterialTheme.typography.labelSmall, color = currentWeapon.accentColor)
                    Text(
                        if (isReloading) "RELOAD..." else "$ammo/${currentWeapon.magazineSize}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = if (isAds) ElectricCyan else TacticalSurface.copy(alpha = 0.88f),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, ElectricCyan)
                ) {
                    IconButton(onClick = { isAds = !isAds }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "ADS", tint = if (isAds) VoidNavy else ElectricCyan)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                if (isHealingLocked || !alive) {
                                    listOf(Color.Gray.copy(alpha = 0.45f), VoidNavy.copy(alpha = 0.85f))
                                } else {
                                    listOf(CrimsonAlert, Color(0xFFB91C1C))
                                }
                            )
                        )
                        .pointerInput(isHealingLocked, alive, currentWeapon.id) {
                            detectTapGestures(
                                onPress = {
                                    if (!isHealingLocked && alive) {
                                        isAutoFiring = true
                                        fireShot()
                                        tryAwaitRelease()
                                        isAutoFiring = false
                                    }
                                }
                            )
                        }
                        .testTag("pvp_fire_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isHealingLocked) "${healRemainingSec}s" else stringResource(R.string.fire_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Respawn Overlay
        if (!alive && !matchFinished) {
            Box(
                modifier = Modifier.fillMaxSize().background(CrimsonAlert.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = TacticalSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, CrimsonAlert)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("تم إقصاؤك!", style = MaterialTheme.typography.headlineMedium, color = CrimsonAlert)
                        Text("إعادة الظهور خلال $respawnSec ثوانٍ", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }
        }

        // Match Finished Overlay with Victory Snapshot Card + Share + Quick Rematch
        if (matchFinished) {
            val won = room.winnerUid == myUid
            val accuracyPct = if (shotsFired > 0) ((shotsHit * 100f) / shotsFired).roundToInt() else 0
            val titleText = if (won) "انتصار ساحق!" else "انتهت المواجهة"
            Box(
                modifier = Modifier.fillMaxSize().background(VoidNavy.copy(alpha = 0.86f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = TacticalSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, if (won) GoldRank else CrimsonAlert),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            titleText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (won) GoldRank else ElectricCyan
                        )
                        Text(
                            "الفائز: ${room.winnerName.ifBlank { "بطل الساحة" }}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        VictoryStatsRow(
                            stats = listOf(
                                SnapshotStat("إقصاء", "$kills", GoldRank),
                                SnapshotStat("وفيات", "$deaths", CrimsonAlert),
                                SnapshotStat("الرأس", "$headshotCount", WarningAmber),
                                SnapshotStat("الدقة", "$accuracyPct%", EmeraldHeal),
                                SnapshotStat("أعلى سلسلة", "$bestStreak", ElectricCyan)
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onLeave) {
                                Text("العودة للوبي")
                            }
                            OutlinedButton(
                                onClick = {
                                    VictorySnapshotSharer.shareCard(
                                        context = context,
                                        title = titleText,
                                        subtitle = "الغرفة ${room.roomCode} • ${room.winnerName}",
                                        stats = listOf(
                                            "إقصاء" to "$kills",
                                            "هيدشوت" to "$headshotCount",
                                            "الدقة" to "$accuracyPct%",
                                            "الضرر" to "$totalDamageDealt"
                                        ),
                                        accentHex = if (won) 0xFFFFD54F.toInt() else 0xFF00E5FF.toInt()
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة", color = ElectricCyan)
                            }
                            Button(
                                onClick = onRematch,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldRank, contentColor = VoidNavy),
                                modifier = Modifier.testTag("pvp_rematch_button")
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("إعادة المباراة", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpponentBodyCard(
    peer: RoomPlayerState,
    isLocked: Boolean, isIdentified: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bodyBmp = remember(peer.bodyPhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(peer.bodyPhotoBase64) }
    val faceBmp = remember(peer.bodyPhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(hideFaceInBodyPhoto(peer.bodyPhotoBase64)) }
    val hpFrac = (peer.hp.toFloat() / peer.maxHp.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
    val showEmote = peer.quickEmote.isNotBlank() && (System.currentTimeMillis() - peer.emoteAtEpochMs) < 7000L
    val frameColor = when {
        !peer.alive -> Color.Gray
        peer.shieldActive -> ElectricCyan
        peer.healingActive -> EmeraldHeal
        isLocked -> CrimsonAlert
        else -> ElectricCyan
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (showEmote) {
            Surface(
                color = GoldRank,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(bottom = 3.dp)
            ) {
                Text(
                    peer.quickEmote,
                    style = MaterialTheme.typography.labelSmall,
                    color = VoidNavy,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        // Floating name + HP bar
        Surface(
            color = VoidNavy.copy(alpha = 0.85f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, frameColor)
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isIdentified) "🎯 " + peer.displayName else peer.displayName, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                LinearProgressIndicator(
                    progress = { hpFrac },
                    color = if (peer.healingActive) EmeraldHeal else CrimsonAlert,
                    trackColor = VoidNavy,
                    modifier = Modifier.width(86.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // Body photo target frame
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(TacticalSurface.copy(alpha = 0.65f))
                .border(if (isLocked || peer.shieldActive) 3.dp else 1.5.dp, frameColor, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (bodyBmp != null) {
                Image(
                    bitmap = bodyBmp,
                    contentDescription = peer.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = peer.displayName,
                    tint = frameColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(86.dp)
                )
            }

            if (peer.shieldActive && peer.alive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ElectricCyan.copy(alpha = 0.16f))
                )
                Surface(
                    color = ElectricCyan.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Default.Shield, null, tint = VoidNavy, modifier = Modifier.size(12.dp))
                        Text("درع", style = MaterialTheme.typography.labelSmall, color = VoidNavy, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Face avatar badge at top head zone (headshot zone cue)
            if (faceBmp != null) {
                Image(
                    bitmap = faceBmp,
                    contentDescription = "Face",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, frameColor, CircleShape)
                )
            }

            if (peer.healingActive) {
                Surface(
                    color = EmeraldHeal.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp)
                ) {
                    Text("يشحن الدم", style = MaterialTheme.typography.labelSmall, color = VoidNavy, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
            if (!peer.alive) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("أُقصي", style = MaterialTheme.typography.titleMedium, color = WarningAmber)
                }
            }
        }
    }
}
