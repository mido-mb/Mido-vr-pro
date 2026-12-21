package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.DroneGameMode
import com.example.game.FireMode
import com.example.game.GunsmithLoadout
import com.example.game.ProControlsPrefs
import com.example.game.SoundFxEngine
import com.example.game.SpatialOrientationEngine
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin; import kotlin.math.tan
import kotlin.random.Random

private data class WallDrone(
    val id: Int,
    val relYawDeg: Float,
    val relPitchDeg: Float,
    val hp: Int,
    val maxHp: Int,
    val scale: Float,
    val kind: String, // SCOUT, HEAVY, BOSS
    val accent: Color,
    val hitFlash: Float = 0f,
    val stunnedMs: Long = 0L,
    val attackCooldownMs: Long = 3500L, val velYawDeg: Float = 3.2f, val velPitchDeg: Float = 1.6f, val strafePhase: Float = 0f
)

private data class ExplosionBurst(
    val id: Long,
    val x: Float,
    val y: Float,
    val progress: Float,
    val color: Color
)

@Composable
fun DroneArenaScreen(
    initialWeaponId: String,
    gameMode: DroneGameMode = DroneGameMode.WAVES,
    loadout: GunsmithLoadout = GunsmithLoadout(),
    invertGyro: Boolean,
    sensitivity: Float,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onScoreSubmitted: (Long) -> Unit,
    onHeadshotBonus: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (hasCamera, requestCamera) = rememberCameraPermissionState()

    val proControls = remember(context) { ProControlsPrefs.load(context) }

    val orientationEngine = remember { SpatialOrientationEngine(context) }
    val soundFx = remember { SoundFxEngine(context) }

    // Weapon state (declared early so ADS state drives Pro Gyro sensitivity)
    val effectiveInitialId = if (gameMode == DroneGameMode.SNIPER_ONLY) "awp_arctic" else initialWeaponId
    var baseWeapon by remember(effectiveInitialId) { mutableStateOf(WeaponArsenal.byId(effectiveInitialId)) }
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

    // Gameplay state
    var wallScanned by remember { mutableStateOf(false) }
    var wallAnchorYaw by remember { mutableFloatStateOf(0f) }; var cameraHorizontalFovDeg by remember { mutableFloatStateOf(76f) }
    var wallAnchorPitch by remember { mutableFloatStateOf(0f) }
    var wave by remember { mutableIntStateOf(1) }
    var score by remember { mutableLongStateOf(0L) }
    var destroyedCount by remember { mutableIntStateOf(0) }
    var headshotsCount by remember { mutableIntStateOf(0) }
    var shotsFired by remember { mutableIntStateOf(0) }
    var shotsHit by remember { mutableIntStateOf(0) }
    var totalDamageDealt by remember { mutableIntStateOf(0) }
    var bossesDefeated by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var playerHp by remember { mutableIntStateOf(100) }
    var gameOver by remember { mutableStateOf(false) }
    var damageFlash by remember { mutableFloatStateOf(0f) }
    var damageDirDeg by remember { mutableFloatStateOf(0f) }
    var damageDirAlpha by remember { mutableFloatStateOf(0f) }
    var shakeIntensity by remember { mutableFloatStateOf(0f) }
    var blitzRemainingSec by remember { mutableIntStateOf(60) }

    // Healing 7-second fire-lock mechanic
    var healRemainingSec by remember { mutableIntStateOf(0) }
    val isHealingLocked = healRemainingSec > 0

    // Tactical Gadgets: Flashbang & Energy Shield
    var flashCooldownSec by remember { mutableIntStateOf(0) }
    var flashScreenAlpha by remember { mutableFloatStateOf(0f) }
    var shieldActiveMs by remember { mutableLongStateOf(0L) }
    var shieldCooldownSec by remember { mutableIntStateOf(0) }; var shieldHp by remember { mutableIntStateOf(0) }; var shieldVisualAlpha by remember { mutableFloatStateOf(0f) }
    val isShieldActive = shieldActiveMs > 0L && shieldHp > 0

    var ammo by remember(currentWeapon.id) { mutableIntStateOf(currentWeapon.magazineSize) }
    var isReloading by remember { mutableStateOf(false) }
    var lastShotAt by remember { mutableLongStateOf(0L) }
    var recoilAmount by remember { mutableFloatStateOf(0f) }
    var muzzleFlash by remember { mutableFloatStateOf(0f) }
    var tracerAlpha by remember { mutableFloatStateOf(0f) }
    var hitMarker by remember { mutableFloatStateOf(0f) }
    var isHeadshotHit by remember { mutableStateOf(false) }
    var showHeadshotBanner by remember { mutableStateOf(false) }
    var showWeaponDrawer by remember { mutableStateOf(false) }
    var isAutoFiring by remember { mutableStateOf(false) }

    val drones = remember { mutableStateListOf<WallDrone>() }
    val explosions = remember { mutableStateListOf<ExplosionBurst>() }
    val killFeed = remember { mutableStateListOf<KillFeedEntry>() }

    fun spawnWave(waveNum: Int) {
        drones.clear()
        if (gameMode == DroneGameMode.BOSS_RAID) {
            val bossHp = 260 + waveNum * 120
            val wingHp = 75 + waveNum * 30
            drones.add(
                WallDrone(
                    id = waveNum * 1000,
                    relYawDeg = 0f,
                    relPitchDeg = 2f,
                    hp = bossHp,
                    maxHp = bossHp,
                    scale = 1.65f,
                    kind = "BOSS",
                    accent = CrimsonAlert,
                    velYawDeg = 1.9f,
                    velPitchDeg = 1.0f,
                    strafePhase = 0f,
                    attackCooldownMs = (2800L - waveNum * 180L).coerceAtLeast(1500L)
                )
            )
            // Destructible wing weak-point turrets orbiting the Boss
            listOf(-18f, 18f).forEachIndexed { idx, xOff ->
                drones.add(
                    WallDrone(
                        id = waveNum * 1000 + idx + 1,
                        relYawDeg = xOff,
                        relPitchDeg = -6f,
                        hp = wingHp,
                        maxHp = wingHp,
                        scale = 0.85f,
                        kind = "TURRET",
                        accent = WarningAmber,
                        velYawDeg = if (idx == 0) 2.5f else -2.5f,
                        velPitchDeg = 1.6f,
                        strafePhase = idx * 2.1f,
                        attackCooldownMs = Random.nextLong(2200L, 3800L)
                    )
                )
            }
            return
        }
        val baseCount = if (gameMode == DroneGameMode.BLITZ_60) 6 else 4 + waveNum
        val count = baseCount.coerceAtMost(9)
        repeat(count) { idx ->
            val kind = when {
                gameMode != DroneGameMode.SNIPER_ONLY && waveNum >= 3 && idx == 0 -> "BOSS"
                idx % 3 == 0 -> "HEAVY"
                else -> "SCOUT"
            }
            val maxHp = when (kind) {
                "BOSS" -> 220 + waveNum * 25
                "HEAVY" -> if (gameMode == DroneGameMode.BLITZ_60) 85 else 110 + waveNum * 15
                else -> if (gameMode == DroneGameMode.BLITZ_60) 45 else 55 + waveNum * 8
            }
            val accent = when (kind) {
                "BOSS" -> CrimsonAlert
                "HEAVY" -> WarningAmber
                else -> ElectricCyan
            }
            val spreadYaw = ((idx % 3) - 1) * 19f + Random.nextFloat() * 10f - 5f
            val spreadPitch = ((idx / 3) - 0.8f) * 14f + Random.nextFloat() * 6f - 3f
            drones.add(
                WallDrone(
                    id = waveNum * 100 + idx,
                    relYawDeg = spreadYaw.coerceIn(-36f, 36f),
                    relPitchDeg = spreadPitch.coerceIn(-22f, 22f),
                    hp = maxHp,
                    maxHp = maxHp,
                    scale = when (kind) {
                        "BOSS" -> 1.28f
                        "HEAVY" -> 1.08f
                        else -> 0.9f
                    },
                    kind = kind,
                    accent = accent, velYawDeg = if (idx % 2 == 0) 3.2f else -3.2f, velPitchDeg = if (idx % 3 == 0) 1.8f else -1.4f, strafePhase = idx * 1.37f,
                    attackCooldownMs = if (gameMode == DroneGameMode.BLITZ_60) {
                        Random.nextLong(2200L, 4200L)
                    } else {
                        Random.nextLong(2600L, 5200L)
                    }
                )
            )
        }
    }

    // BLITZ 60-second countdown
    LaunchedEffect(wallScanned, gameOver, gameMode) {
        if (!wallScanned || gameOver || gameMode != DroneGameMode.BLITZ_60) return@LaunchedEffect
        while (blitzRemainingSec > 0 && !gameOver) {
            delay(1000L)
            blitzRemainingSec = (blitzRemainingSec - 1).coerceAtLeast(0)
            if (blitzRemainingSec == 0) {
                gameOver = true
                onScoreSubmitted(score)
            }
        }
    }

    // Gadget cooldown ticker (1s)
    LaunchedEffect(wallScanned, gameOver) {
        if (!wallScanned || gameOver) return@LaunchedEffect
        while (wallScanned && !gameOver) {
            delay(1000L)
            if (flashCooldownSec > 0) flashCooldownSec -= 1
            if (shieldCooldownSec > 0) shieldCooldownSec -= 1
        }
    }

    // Visual decay & drone attack ticker (50ms)
    LaunchedEffect(wallScanned, gameOver) {
        if (!wallScanned || gameOver) return@LaunchedEffect
        var lastTick = System.currentTimeMillis()
        while (wallScanned && !gameOver) {
            delay(50L)
            val now = System.currentTimeMillis()
            val dt = now - lastTick
            lastTick = now

            if (recoilAmount > 0f) recoilAmount = (recoilAmount - 0.14f).coerceAtLeast(0f)
            if (muzzleFlash > 0f) muzzleFlash = (muzzleFlash - 0.28f).coerceAtLeast(0f)
            if (tracerAlpha > 0f) tracerAlpha = (tracerAlpha - 0.22f).coerceAtLeast(0f)
            if (hitMarker > 0f) hitMarker = (hitMarker - 0.16f).coerceAtLeast(0f)
            if (damageFlash > 0f) damageFlash = (damageFlash - 0.08f).coerceAtLeast(0f)
            if (damageDirAlpha > 0f) damageDirAlpha = (damageDirAlpha - 0.06f).coerceAtLeast(0f)
            if (flashScreenAlpha > 0f) flashScreenAlpha = (flashScreenAlpha - 0.12f).coerceAtLeast(0f)
            if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - 2.2f).coerceAtLeast(0f)
            if (shieldActiveMs > 0L) { shieldActiveMs = (shieldActiveMs - dt).coerceAtLeast(0L); if (shieldActiveMs == 0L) shieldHp = 0 }; val shieldTargetAlpha = if (shieldActiveMs > 0L && shieldHp > 0) 1f else 0f; val shieldFadeStep = (dt / 350f).coerceIn(0f, 1f); shieldVisualAlpha = if (shieldVisualAlpha < shieldTargetAlpha) minOf(shieldTargetAlpha, shieldVisualAlpha + shieldFadeStep) else maxOf(shieldTargetAlpha, shieldVisualAlpha - shieldFadeStep)

            // Decay drone hit flash, stun timer, & incoming fire
            for (i in drones.indices) {
                val d = drones[i]
                val newFlash = (d.hitFlash - 0.2f).coerceAtLeast(0f)
                val newStun = (d.stunnedMs - dt).coerceAtLeast(0L)
                var newCd = if (newStun > 0L) d.attackCooldownMs else d.attackCooldownMs - dt

                if (newCd <= 0L && newStun <= 0L) {
                    newCd = Random.nextLong(3200L, 6200L)
                    if (!isHealingLocked || Random.nextFloat() < 0.35f) {
                        val rawDmg = when (d.kind) {
                            "BOSS" -> 14
                            "HEAVY" -> 9
                            else -> 5
                        }
                        val absorbed = if (shieldActiveMs > 0L && shieldHp > 0) minOf(shieldHp, rawDmg) else 0; if (absorbed > 0) { shieldHp -= absorbed; if (shieldHp <= 0) { shieldActiveMs = 0L; shieldHp = 0; shieldVisualAlpha = 0f; soundFx.playDamageTaken() } }; val dmg = rawDmg - absorbed
                        playerHp = (playerHp - dmg).coerceAtLeast(0)
                        if (shieldHp <= 0) shieldActiveMs = 0L; damageFlash = if (absorbed > 0) 0.35f else 0.85f
                        shakeIntensity = if (absorbed > 0) 4f else 12f
                        val worldYaw = SpatialOrientationEngine.normalizeAngleDeg(wallAnchorYaw + d.relYawDeg)
                        val relYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, worldYaw)
                        damageDirDeg = relYaw - 90f
                        damageDirAlpha = 1f
                        soundFx.playDamageTaken()
                        if (playerHp <= 0) {
                            gameOver = true
                            onScoreSubmitted(score)
                        }
                    }
                }
                drones[i] = run { val speedMul = (when (d.kind) { "BOSS" -> 0.55f; "HEAVY" -> 0.8f; else -> 1.35f }) * (1f + wave * 0.06f); val evading = d.hitFlash > 0.25f || d.hp < d.maxHp * 0.3f; val strafe = sin(now / 550.0 + d.strafePhase).toFloat(); var vy = d.velYawDeg * speedMul * (if (evading) 2.1f else 1f); if (d.kind == "BOSS" && !evading) vy += -d.relYawDeg * 0.05f; val vp = d.velPitchDeg * speedMul + strafe * 1.8f; var ny = d.relYawDeg + vy * (dt / 1000f); var np = d.relPitchDeg + vp * (dt / 1000f); var nvy = d.velYawDeg; var nvp = d.velPitchDeg; if (ny > 36f || ny < -36f) { nvy = -d.velYawDeg; ny = ny.coerceIn(-36f, 36f) }; if (np > 20f || np < -20f) { nvp = -d.velPitchDeg; np = np.coerceIn(-20f, 20f) }; d.copy(relYawDeg = if (newStun > 0L) d.relYawDeg else ny, relPitchDeg = if (newStun > 0L) d.relPitchDeg else np, velYawDeg = nvy, velPitchDeg = nvp, hitFlash = newFlash, stunnedMs = newStun, attackCooldownMs = newCd) }
            }

            // Decay explosions
            val expIt = explosions.listIterator()
            while (expIt.hasNext()) {
                val b = expIt.next()
                val next = b.progress + 0.09f
                if (next >= 1f) expIt.remove() else expIt.set(b.copy(progress = next))
            }
        }
    }

    // Headshot banner auto-hide
    LaunchedEffect(showHeadshotBanner) {
        if (showHeadshotBanner) {
            delay(850L)
            showHeadshotBanner = false
        }
    }

    // Healing 7-second countdown with firing lock
    LaunchedEffect(isHealingLocked) {
        if (isHealingLocked) {
            soundFx.playHealStart()
            while (healRemainingSec > 0 && !gameOver) {
                delay(1000L)
                healRemainingSec = (healRemainingSec - 1).coerceAtLeast(0)
                playerHp = (playerHp + 13).coerceAtMost(100)
            }
            if (!gameOver) {
                playerHp = 100
                soundFx.playHealComplete()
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
        if (!wallScanned || gameOver || flashCooldownSec > 0) return
        flashCooldownSec = 14
        flashScreenAlpha = 0.72f
        shakeIntensity = 9f
        soundFx.playFlashbang()
        for (i in drones.indices) {
            val d = drones[i]
            drones[i] = d.copy(stunnedMs = 4500L, hitFlash = 1f, attackCooldownMs = d.attackCooldownMs + 4500L)
        }
    }

    fun triggerShield() {
        if (!wallScanned || gameOver || shieldCooldownSec > 0 || isShieldActive) return
        shieldActiveMs = 6000L; shieldHp = 60
        shieldCooldownSec = 18
        soundFx.playShieldActivate()
    }

    // Determine currently locked drone relative to center reticle
    val fovHalf = (cameraHorizontalFovDeg / 2f).coerceIn(24f, 55f)
    var lockedDroneIndex = -1; var lockedDist = Float.MAX_VALUE
    var lockedIsCrit = false
    if (wallScanned) {
        for (idx in drones.indices) {
            val d = drones[idx]
            val worldYaw = SpatialOrientationEngine.normalizeAngleDeg(wallAnchorYaw + d.relYawDeg)
            val worldPitch = (wallAnchorPitch + d.relPitchDeg).coerceIn(-65f, 65f)
            val dYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, worldYaw)
            val dPitch = worldPitch - orientation.pitchDeg
            val dist = hypot(dYaw, dPitch)
            val hitRadius = 8.8f * d.scale
            if (dist <= hitRadius * 1.18f && dist < lockedDist) { lockedDist = dist;
                lockedDroneIndex = idx
                lockedIsCrit = dist <= 3.7f * d.scale
                // nearest target wins (accurate aim)
            }
        }
    }

    fun fireShot() {
        if (!wallScanned || gameOver || isReloading || isHealingLocked) return
        val now = System.currentTimeMillis()
        if (now - lastShotAt < currentWeapon.fireRateMs) return
        if (ammo <= 0) {
            triggerReload()
            return
        }
        lastShotAt = now
        ammo = (ammo - 1).coerceAtLeast(0)
        shotsFired += 1
        recoilAmount = (recoilAmount + currentWeapon.recoilKick * 0.45f).coerceAtMost(1f)
        muzzleFlash = 1f
        tracerAlpha = 1f
        shakeIntensity = (currentWeapon.recoilKick * 7.5f).coerceIn(2.5f, 11f)
        soundFx.playShot(currentWeapon.category)

        if (lockedDroneIndex in drones.indices) {
            val target = drones[lockedDroneIndex]
            val isCrit = lockedIsCrit
            val hasTurretsUp = target.kind == "BOSS" && drones.any { it.kind == "TURRET" }
            val armorMult = if (hasTurretsUp) 0.55f else 1.0f // Destroy turrets to remove boss armor!
            val totalDmg = (currentWeapon.damage * currentWeapon.pellets *
                (if (isCrit) currentWeapon.headshotMultiplier else 1f) * armorMult).roundToInt().coerceAtLeast(1)

            shotsHit += 1
            totalDamageDealt += totalDmg
            hitMarker = 1f
            isHeadshotHit = isCrit
            soundFx.playHitMarker(isCrit)
            combo += 1
            if (combo > bestCombo) bestCombo = combo

            val newHp = target.hp - totalDmg
            if (newHp <= 0) {
                drones.removeAt(lockedDroneIndex)
                destroyedCount += 1
                var pts = when (target.kind) {
                    "BOSS" -> {
                        bossesDefeated += 1
                        if (gameMode == DroneGameMode.BOSS_RAID) 1000L + wave * 250L else 420L
                    }
                    "TURRET" -> 320L
                    "HEAVY" -> 210L
                    else -> 120L
                } + (combo.coerceAtMost(8) * 15L)

                if (isCrit) {
                    headshotsCount += 1
                    pts += if (gameMode == DroneGameMode.SNIPER_ONLY) 180L else 60L
                    showHeadshotBanner = true
                    soundFx.playHeadshotKill()
                    onHeadshotBonus()
                } else {
                    soundFx.playDroneExplode()
                }

                score += pts
                killFeed.add(
                    KillFeedEntry(
                        id = now,
                        killer = "أنت",
                        victim = target.kind,
                        weaponTag = currentWeapon.name,
                        isHeadshot = isCrit
                    )
                )
                if (killFeed.size > 4) killFeed.removeAt(0)

                explosions.add(ExplosionBurst(now, 0.5f, 0.5f, 0.01f, if (isCrit) GoldRank else target.accent))
                if (drones.isEmpty()) {
                    wave += 1
                    spawnWave(wave)
                }
            } else {
                if (isCrit) {
                    showHeadshotBanner = true
                    soundFx.playHeadshotKill()
                }
                drones[lockedDroneIndex] = target.copy(hp = newHp, hitFlash = 1f)
            }
        } else {
            isHeadshotHit = false
            combo = 0
        }

        if (ammo <= 0) {
            triggerReload()
        }
    }

    // Continuous auto-fire loop while fire button held
    LaunchedEffect(isAutoFiring, currentWeapon.id, isHealingLocked, isReloading, gameOver) {
        while (isAutoFiring && !isHealingLocked && !isReloading && !gameOver) {
            fireShot()
            if (currentWeapon.fireMode == FireMode.SEMI) break // semi-auto: one shot per press
            // Always suspend between shots. Without this delay the AUTO loop
            // spins on the main thread until the magazine is empty and the
            // app freezes/crashes while firing all bullets.
            delay(currentWeapon.fireRateMs.coerceAtLeast(50L))
        }
    }

    // Optional Pro Auto-Fire when crosshair is locked onto a drone
    val isDroneLockedNow = lockedDroneIndex in drones.indices
    LaunchedEffect(proControls.autoFireOnLock, isDroneLockedNow, wallScanned, isHealingLocked, isReloading, gameOver) {
        if (!proControls.autoFireOnLock) return@LaunchedEffect
        while (wallScanned && !gameOver && !isHealingLocked && !isReloading && lockedDroneIndex in drones.indices) {
            fireShot()
            delay(currentWeapon.fireRateMs.coerceAtLeast(95L))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "drone_anim")
    val scanAnim by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "scan_line"
    )
    val radarSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_sweep"
    )

    val shakeX = if (shakeIntensity > 0.3f) ((Random.nextFloat() - 0.5f) * shakeIntensity * 2f).roundToInt() else 0
    val shakeY = if (shakeIntensity > 0.3f) ((Random.nextFloat() - 0.5f) * shakeIntensity * 2f).roundToInt() else 0

    // Radar blips relative to current phone heading
    val radarBlips = drones.map { d ->
        val worldYaw = SpatialOrientationEngine.normalizeAngleDeg(wallAnchorYaw + d.relYawDeg)
        val relYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, worldYaw)
        RadarBlip(
            relYawDeg = relYaw,
            color = if (d.stunnedMs > 0L) Color.White else d.accent,
            sizePx = if (d.kind == "BOSS") 8f else 5.5f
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
        // 1. Live Camera Feed (real AR wall view)
        if (hasCamera) {
            LiveCameraBackground(modifier = Modifier.fillMaxSize(), onHorizontalFovDeg = { cameraHorizontalFovDeg = it })
        } else {
            CameraPermissionGateBanner(onRequestPermission = requestCamera)
        }

        // Subtle tactical vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color.Transparent, VoidNavy.copy(alpha = 0.45f))
                    )
                )
        )

        // 2. Wall Scan Grid Overlay (Phase 1)
        if (!wallScanned) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 56f
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        ElectricCyan.copy(alpha = 0.16f),
                        Offset(x, 0f),
                        Offset(x, size.height),
                        1.5f
                    )
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        ElectricCyan.copy(alpha = 0.16f),
                        Offset(0f, y),
                        Offset(size.width, y),
                        1.5f
                    )
                    y += step
                }
                val beamY = size.height * scanAnim
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.35f), Color.Transparent),
                        startY = beamY - 40f,
                        endY = beamY + 40f
                    ),
                    topLeft = Offset(0f, beamY - 40f),
                    size = Size(size.width, 80f)
                )
                drawLine(ElectricCyan, Offset(0f, beamY), Offset(size.width, beamY), 4f)
            }
        } else {
            // 3. Spatially Anchored Wall Drones (Phase 2)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val density = LocalDensity.current

                val wallDX = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, wallAnchorYaw)
                val wallDY = wallAnchorPitch - orientation.pitchDeg; val focalPx = (widthPx / 2f) / tan(fovHalf * 0.017453292f)
                val wallCenterX = widthPx / 2f + focalPx * tan(wallDX.coerceIn(-80f, 80f) * 0.017453292f)
                val wallCenterY = heightPx / 2f - focalPx * tan(wallDY.coerceIn(-80f, 80f) * 0.017453292f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = ElectricCyan.copy(alpha = 0.28f),
                        topLeft = Offset(wallCenterX - widthPx * 0.36f, wallCenterY - heightPx * 0.28f),
                        size = Size(widthPx * 0.72f, heightPx * 0.56f),
                        style = Stroke(width = 2.5f)
                    )
                    explosions.forEach { burst ->
                        val bx = widthPx * burst.x
                        val by = heightPx * burst.y
                        val r = 20f + burst.progress * 125f
                        drawCircle(
                            color = burst.color.copy(alpha = 1f - burst.progress),
                            radius = r,
                            center = Offset(bx, by),
                            style = Stroke(width = 8f * (1f - burst.progress))
                        )
                    }
                }

                drones.forEachIndexed { idx, drone ->
                    val worldYaw = SpatialOrientationEngine.normalizeAngleDeg(wallAnchorYaw + drone.relYawDeg)
                    val worldPitch = (wallAnchorPitch + drone.relPitchDeg).coerceIn(-65f, 65f)
                    val dYaw = SpatialOrientationEngine.shortestAngleDelta(orientation.yawDeg, worldYaw)
                    val dPitch = worldPitch - orientation.pitchDeg

                    if (abs(dYaw) <= fovHalf * 1.25f && abs(dPitch) <= fovHalf * 0.9f) {
                        val px = widthPx / 2f + focalPx * tan(dYaw.coerceIn(-80f, 80f) * 0.017453292f)
                        val py = heightPx / 2f - focalPx * tan(dPitch.coerceIn(-80f, 80f) * 0.017453292f)
                        val sizeDp = (92f * drone.scale * (if (isAds) 1.25f else 1f)).dp
                        val sizePx = with(density) { sizeDp.toPx() }

                        WallDroneNode(
                            drone = drone,
                            isLocked = idx == lockedDroneIndex,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (px - sizePx / 2f).roundToInt(),
                                        (py - sizePx / 2f).roundToInt()
                                    )
                                }
                                .size(sizeDp)
                        )
                    }
                }
            }
        }

        // 4. First-Person Weapon + Crosshair + Laser + Tracers Overlay
        if (wallScanned && !gameOver) {
            FirstPersonWeaponAndReticle(
                weapon = currentWeapon,
                recoilAmount = recoilAmount,
                muzzleFlashAlpha = muzzleFlash,
                hitMarkerAlpha = hitMarker,
                isTargetLocked = lockedDroneIndex >= 0,
                isHeadshotLocked = lockedIsCrit,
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
        }

        // Headshot Celebration Banner
        HeadshotBanner(
            visible = showHeadshotBanner,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-68).dp)
        )

        // Red damage flash vignette
        if (damageFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CrimsonAlert.copy(alpha = damageFlash * 0.35f))
            )
        }

        // Energy shield inner glow overlay
        if (shieldVisualAlpha > 0.01f && !gameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.22f * shieldVisualAlpha))))
            )
        }

        // Flashbang detonation white flash
        if (flashScreenAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashScreenAlpha))
            )
        }

        // 5. Top Tactical HUD Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = TacticalSurface.copy(alpha = 0.85f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                ) {
                    IconButton(onClick = {
                        if (score > 0L) onScoreSubmitted(score)
                        onBack()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }

                // HP bar + Shield indicator
                Surface(
                    color = TacticalSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isShieldActive -> ElectricCyan
                            isHealingLocked -> EmeraldHeal
                            playerHp <= 30 -> CrimsonAlert
                            else -> ElectricCyan.copy(alpha = 0.4f)
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).width(126.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                if (isShieldActive) "SHIELD $shieldHp (${(shieldActiveMs / 1000L) + 1}s)" else "HP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isShieldActive) ElectricCyan else TextSecondary
                            )
                            Text(
                                "$playerHp%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isHealingLocked) EmeraldHeal else if (playerHp <= 30) CrimsonAlert else Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { playerHp / 100f },
                            color = if (isHealingLocked) EmeraldHeal else if (playerHp <= 30) CrimsonAlert else ElectricCyan,
                            trackColor = VoidNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Center Mode / Wave / Score chip
            Surface(
                color = TacticalSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (gameMode == DroneGameMode.BLITZ_60 && blitzRemainingSec <= 10) CrimsonAlert
                    else ElectricCyan.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (gameMode == DroneGameMode.BLITZ_60) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الوقت", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                "${blitzRemainingSec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (blitzRemainingSec <= 10) CrimsonAlert else ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (gameMode == DroneGameMode.SNIPER_ONLY) "قناص" else "الموجة",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text("$wave", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("الدرونات", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${drones.size}", style = MaterialTheme.typography.labelMedium, color = WarningAmber)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("النقاط", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("$score", style = MaterialTheme.typography.labelMedium, color = GoldRank)
                    }
                }
            }

            // Right top: Recenter + Mini-Radar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (wallScanned) {
                    Surface(
                        color = TacticalSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable {
                                    val (y, p) = orientationEngine.recenter()
                                    wallAnchorYaw = y
                                    wallAnchorPitch = p
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.CenterFocusStrong,
                                contentDescription = "Recenter",
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                stringResource(R.string.rescan_wall),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    CircularMiniRadar(
                        blips = radarBlips,
                        sweepAngleDeg = radarSweep
                    )
                }
            }
        }

        // Kill feed strip under top-right radar
        if (wallScanned && !gameOver && killFeed.isNotEmpty()) {
            KillFeedStrip(
                entries = killFeed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 92.dp, end = 14.dp)
            )
        }

        // Dramatic AR Boss Raid Health Bar
        if (wallScanned && !gameOver && gameMode == DroneGameMode.BOSS_RAID) {
            val activeBoss = drones.firstOrNull { it.kind == "BOSS" }
            if (activeBoss != null) {
                val bossFrac = (activeBoss.hp.toFloat() / activeBoss.maxHp.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                val turretsLeft = drones.count { it.kind == "TURRET" }
                val enraged = bossFrac <= 0.5f
                Surface(
                    color = VoidNavy.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (enraged) CrimsonAlert else WarningAmber),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 66.dp)
                        .width(280.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = when {
                                    enraged -> "🔥 زعيم غاضب Lv.$wave"
                                    turretsLeft > 0 -> "🛡️ زعيم Lv.$wave ($turretsLeft مدافع)"
                                    else -> "⚠️ زعيم Lv.$wave (الدرع مكسور!)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (enraged) CrimsonAlert else GoldRank,
                                fontWeight = FontWeight.Bold
                            )
                            Text("${activeBoss.hp}/${activeBoss.maxHp}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                        LinearProgressIndicator(
                            progress = { bossFrac },
                            color = if (enraged) CrimsonAlert else WarningAmber,
                            trackColor = TacticalSurface,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // 6. Phase 1 Call-To-Action: Scan Wall
        if (!wallScanned && !gameOver) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Radar, contentDescription = null, tint = ElectricCyan)
                        Text(
                            "${gameMode.arabicLabel} • ${stringResource(R.string.scan_wall_prompt)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
                Button(
                    onClick = {
                        val (y, p) = orientationEngine.recenter()
                        wallAnchorYaw = y
                        wallAnchorPitch = p
                        wave = 1
                        score = 0L
                        destroyedCount = 0
                        headshotsCount = 0
                        blitzRemainingSec = 60
                        playerHp = 100
                        flashCooldownSec = 0
                        shieldCooldownSec = 0
                        shieldActiveMs = 0L; shieldHp = 0; shieldVisualAlpha = 0f
                        killFeed.clear()
                        spawnWave(1)
                        wallScanned = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = VoidNavy
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("scan_wall_button")
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scan_wall_action), fontWeight = FontWeight.Bold)
                }
            }
        }

        // 7. Healing 7-second Fire Lock Overlay Pill
        if (isHealingLocked && !gameOver) {
            Surface(
                color = EmeraldHeal.copy(alpha = 0.2f),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Healing, contentDescription = null, tint = EmeraldHeal)
                    Text(
                        "${stringResource(R.string.healing_locked)} (${healRemainingSec}s)",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldHeal
                    )
                }
            }
        }

        // 8. Combat Controls (Left & Right Thumb Ergonomic Landscape HUD)
        if (wallScanned && !gameOver) {
            // Left thumb: Gadgets (Flashbang + Shield) + Heal (7s lock) + Weapon swap + Reload
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 18.dp, bottom = 18.dp)
                    .alpha(proControls.hudOpacity),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tactical Gadgets Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (flashCooldownSec > 0) VoidNavy.copy(alpha = 0.72f) else TacticalSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (flashCooldownSec > 0) Color.Gray else WarningAmber)
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable(enabled = flashCooldownSec == 0) { triggerFlashbang() }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("drone_flash_button"),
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
                                .clickable(enabled = shieldCooldownSec == 0 && !isShieldActive) { triggerShield() }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("drone_shield_button"),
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

                // Heal button (7s lock)
                Surface(
                    color = if (isHealingLocked) EmeraldHeal.copy(alpha = 0.35f) else TacticalSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldHeal)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(enabled = !isHealingLocked && playerHp < 100) {
                                healRemainingSec = 7
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("drone_heal_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Healing, contentDescription = "Heal", tint = EmeraldHeal)
                        Text(
                            if (isHealingLocked) "${healRemainingSec}s" else stringResource(R.string.heal_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    run {
                        Surface(
                            color = TacticalSurface.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.clickable { showWeaponDrawer = !showWeaponDrawer }.padding(horizontal = 14.dp, vertical = 12.dp).testTag("drone_weapon_button"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Change weapon", tint = ElectricCyan); Text("WEAPON", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Surface(
                        color = TacticalSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, currentWeapon.accentColor.copy(alpha = 0.55f))
                    ) {
                        IconButton(onClick = { triggerReload() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                        }
                    }
                }
            }

            // Right thumb: Ammo + ADS + Giant Ergonomic Fire Trigger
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
                    color = TacticalSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, currentWeapon.accentColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            currentWeapon.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = currentWeapon.accentColor
                        )
                        Text(
                            if (isReloading) "RELOAD..." else "$ammo/${currentWeapon.magazineSize}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = if (isAds) ElectricCyan else TacticalSurface.copy(alpha = 0.88f),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, ElectricCyan)
                    ) {
                        IconButton(
                            onClick = { isAds = !isAds },
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                Icons.Default.ZoomIn,
                                contentDescription = "ADS",
                                tint = if (isAds) VoidNavy else ElectricCyan
                            )
                        }
                    }

                    // Ergonomic hold-to-fire trigger
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    if (isHealingLocked) {
                                        listOf(Color.Gray.copy(alpha = 0.45f), VoidNavy.copy(alpha = 0.8f))
                                    } else {
                                        listOf(ElectricCyan, Color(0xFF0284C7))
                                    }
                                )
                            )
                            .pointerInput(isHealingLocked, currentWeapon.id) {
                                detectTapGestures(
                                    onPress = {
                                        if (!isHealingLocked) {
                                            isAutoFiring = true
                                            fireShot()
                                            tryAwaitRelease()
                                            isAutoFiring = false
                                        }
                                    }
                                )
                            }
                            .testTag("drone_fire_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isHealingLocked) "${healRemainingSec}s" else stringResource(R.string.fire_button),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isHealingLocked) Color.White else VoidNavy
                        )
                    }
                }
            }
        }

        // Quick Weapon Swap Drawer
        if (showWeaponDrawer && wallScanned && !gameOver) {
            Surface(
                color = TacticalSurface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
                    .width(240.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("تبديل السلاح السريع", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    WeaponArsenal.all.take(6).forEach { w ->
                        Surface(
                            color = if (w.id == baseWeapon.id) ElectricCyan.copy(alpha = 0.22f) else VoidNavy.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (w.id == baseWeapon.id) ElectricCyan else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    baseWeapon = w
                                    isReloading = false
                                    showWeaponDrawer = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(w.arabicName, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text("DMG ${w.damage}", style = MaterialTheme.typography.labelSmall, color = w.accentColor)
                            }
                        }
                    }
                }
            }
        }

        // 9. Game Over / Victory Snapshot Summary Overlay
        if (gameOver) {
            val accuracyPct = if (shotsFired > 0) ((shotsHit * 100f) / shotsFired).roundToInt() else 0
            val summaryTitle = when {
                gameMode == DroneGameMode.BOSS_RAID && bossesDefeated > 0 -> "انتصار على الزعيم!"
                gameMode == DroneGameMode.BLITZ_60 -> "انتهى وقت التحدي!"
                else -> "انتهت الجولة!"
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidNavy.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = TacticalSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, ElectricCyan),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(summaryTitle, style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                        VictoryStatsRow(
                            stats = listOf(
                                SnapshotStat("النقاط", "$score", GoldRank),
                                SnapshotStat("الدرونات", "$destroyedCount", ElectricCyan),
                                SnapshotStat("الرأس", "$headshotsCount", WarningAmber),
                                SnapshotStat("الدقة", "$accuracyPct%", EmeraldHeal),
                                SnapshotStat("أعلى كومبو", "x$bestCombo", CrimsonAlert)
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onBack) {
                                Text("القائمة الرئيسية")
                            }
                            OutlinedButton(
                                onClick = {
                                    VictorySnapshotSharer.shareCard(
                                        context = context,
                                        title = summaryTitle,
                                        subtitle = gameMode.arabicLabel,
                                        stats = listOf(
                                            "النقاط" to "$score",
                                            "الدرونات" to "$destroyedCount",
                                            "الدقة" to "$accuracyPct%",
                                            "الضرر" to "$totalDamageDealt"
                                        ),
                                        accentHex = 0xFF00E5FF.toInt()
                                    )
                                },
                                border = BorderStroke(1.dp, GoldRank)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = GoldRank, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة", color = GoldRank)
                            }
                            Button(
                                onClick = {
                                    wave = 1
                                    score = 0L
                                    destroyedCount = 0
                                    headshotsCount = 0
                                    shotsFired = 0
                                    shotsHit = 0
                                    totalDamageDealt = 0
                                    bossesDefeated = 0
                                    combo = 0
                                    bestCombo = 0
                                    blitzRemainingSec = 60
                                    playerHp = 100
                                    healRemainingSec = 0
                                    flashCooldownSec = 0
                                    shieldCooldownSec = 0
                                    shieldActiveMs = 0L; shieldHp = 0; shieldVisualAlpha = 0f
                                    killFeed.clear()
                                    gameOver = false
                                    spawnWave(1)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy)
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("العب مجدداً")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallDroneNode(
    drone: WallDrone,
    isLocked: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFraction = (drone.hp.toFloat() / drone.maxHp.toFloat()).coerceIn(0f, 1f)
    val stunned = drone.stunnedMs > 0L
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (stunned) {
            Text(
                "⚡ مشوش",
                style = MaterialTheme.typography.labelSmall,
                color = WarningAmber,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { hpFraction },
            color = if (stunned) WarningAmber else drone.accent,
            trackColor = VoidNavy.copy(alpha = 0.8f),
            modifier = Modifier
                .width(56.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(Modifier.height(4.dp))
        Canvas(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val coreR = size.minDimension * 0.24f
            val armDist = size.minDimension * 0.34f
            val bodyColor = if (drone.hitFlash > 0.2f || stunned) Color.White.copy(alpha = if (stunned) 0.7f else 1f) else Color(0xFF17263B)
            val rimColor = if (isLocked) CrimsonAlert else if (stunned) WarningAmber else drone.accent

            val angles = listOf(45.0, 135.0, 225.0, 315.0)
            angles.forEach { deg ->
                val rad = Math.toRadians(deg)
                val rx = cx + (cos(rad) * armDist).toFloat()
                val ry = cy + (sin(rad) * armDist).toFloat()
                drawLine(Color(0xFF334B69), Offset(cx, cy), Offset(rx, ry), 7f, StrokeCap.Round)
                drawCircle(rimColor.copy(alpha = 0.35f), radius = coreR * 0.65f, center = Offset(rx, ry))
                drawCircle(rimColor, radius = coreR * 0.65f, center = Offset(rx, ry), style = Stroke(2.5f))
            }

            val hex = Path().apply {
                for (i in 0..5) {
                    val a = Math.toRadians(i * 60.0)
                    val px = cx + (cos(a) * coreR * 1.15f).toFloat()
                    val py = cy + (sin(a) * coreR * 1.15f).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(hex, bodyColor)
            drawPath(hex, rimColor, style = Stroke(if (isLocked) 4.5f else 3f))

            drawCircle(rimColor, radius = coreR * 0.56f, center = Offset(cx, cy))
            drawCircle(Color.White, radius = coreR * 0.24f, center = Offset(cx, cy))
        }
    }
}
