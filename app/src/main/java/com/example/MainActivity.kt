package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import android.content.Context
import com.example.data.GameRepository
import com.example.data.MapPreset
import com.example.data.RankTier
import com.example.data.RoomStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.game.DroneGameMode
import com.example.game.GunsmithLoadout
import com.example.game.WeaponBarrel
import com.example.game.WeaponLaser
import com.example.game.WeaponOptic
import com.example.game.WeaponSkin
import com.example.ui.GameViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import com.example.data.AppVersionConfig; import com.example.data.ForcedUpdateChecker; import com.example.ui.components.UpdateScreen
import com.example.ui.screens.ArmoryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DroneArenaScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MultiplayerLobbyScreen
import com.example.ui.screens.PvpArenaScreen
import com.example.ui.screens.SettingsScreen; import com.example.ui.screens.FaceRegistrationScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidoVrTheme
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppScreen {
    HOME,
    ARMORY,
    LEADERBOARD,
    SETTINGS,
    DRONE_ARENA, FACE_REGISTRATION,
    PVP_LOBBY,
    PVP_ARENA
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Support both standard and flipped/reverse landscape ("الهاتف مقلوب")
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        // Immersive game mode bars
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())

        setContent {
            MidoVrTheme {
                MidoStudioSplashGate { MidoVrRoot() }
            }
        }
    }
}

@Composable
private fun MidoVrRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var entryUpdateConfig by remember { mutableStateOf<AppVersionConfig?>(null) }; var entryUpdateDismissed by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { entryUpdateConfig = runCatching { ForcedUpdateChecker.fetchForcedUpdateConfig() }.getOrNull() }; val user = currentUser; val entryCfg = entryUpdateConfig
    if (entryCfg != null && !entryUpdateDismissed) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { UpdateScreen(config = entryCfg, isMandatory = entryCfg.mandatory, onDismiss = { entryUpdateDismissed = true }) } } else if (user == null) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            val viewModel: GameViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        GameViewModel(
                            repository = GameRepository(db),
                            currentUserId = user.uid,
                            initialGoogleName = user.displayName ?: "MidoPlayer",
                            userEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            AuthenticatedAppShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun AuthenticatedAppShell(viewModel: GameViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val peerStates by viewModel.peerStates.collectAsStateWithLifecycle()
    val incomingHits by viewModel.incomingHits.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val updateConfig by viewModel.updateConfig.collectAsStateWithLifecycle()
    val isMandatoryUpdate by viewModel.isMandatoryUpdate.collectAsStateWithLifecycle()
    val showOptionalUpdate by viewModel.showOptionalUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
    val updateCheckStatusText by viewModel.updateCheckStatusText.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }; var facePromptShown by remember { mutableStateOf(false) }
    var selectedDroneMode by remember { mutableStateOf(DroneGameMode.WAVES) }
    val todayKey = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    val prefs = remember(context) { context.getSharedPreferences("mido_vr_daily", Context.MODE_PRIVATE) }
    var claimedMissions by remember(todayKey) {
        mutableStateOf(prefs.getStringSet("claimed_$todayKey", emptySet())?.toSet().orEmpty())
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Auto-enter PvP Arena when host starts the match
    LaunchedEffect(activeRoom?.status) {
        if (activeRoom?.status == RoomStatus.PLAYING.name && currentScreen == AppScreen.PVP_LOBBY) {
            currentScreen = AppScreen.PVP_ARENA
        }
    }

    val profile = (profileState as? UiState.Success)?.data
        ?: UserProfile(userId = viewModel.currentUserId, displayName = "لاعب mido vr")

    val currentLoadout = remember(
        profile.weaponSkin,
        profile.weaponOptic,
        profile.weaponBarrel,
        profile.weaponLaser, profile.totalPoints
    ) {
        GunsmithLoadout(
            skin = WeaponSkin.safeValueOf(profile.weaponSkin),
            optic = WeaponOptic.safeValueOf(profile.weaponOptic),
            barrel = WeaponBarrel.safeValueOf(profile.weaponBarrel),
            laser = WeaponLaser.safeValueOf(profile.weaponLaser),
            upgradeLevel = RankTier.fromPoints(profile.totalPoints).ordinal
        )
    }

    val inFullScreenArena = currentScreen == AppScreen.DRONE_ARENA || currentScreen == AppScreen.PVP_ARENA

    // Keep true physical LTR for 3D shooting HUD, RTL for Arabic menus
    val dir = if (inFullScreenArena) LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        if (profileState is UiState.Loading) {
            Box(
                modifier = Modifier.fillMaxSize().background(VoidNavy),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else if (inFullScreenArena) {
            when (currentScreen) {
                AppScreen.DRONE_ARENA -> {
                    DroneArenaScreen(
                        initialWeaponId = profile.selectedWeaponId,
                        gameMode = selectedDroneMode,
                        loadout = currentLoadout,
                        invertGyro = profile.invertGyro,
                        sensitivity = profile.sensitivity.toFloat(),
                        soundEnabled = profile.soundEnabled,
                        hapticsEnabled = profile.hapticsEnabled,
                        onScoreSubmitted = { viewModel.recordDroneScore(it) },
                        onHeadshotBonus = { viewModel.claimMissionBonus(25L, "إصابة رأس") },
                        onBack = { currentScreen = AppScreen.HOME }
                    )
                }
                AppScreen.PVP_ARENA -> {
                    val room = activeRoom
                    if (room != null) {
                        PvpArenaScreen(
                            room = room,
                            myUid = viewModel.currentUserId,
                            initialWeaponId = profile.selectedWeaponId,
                            loadout = currentLoadout,
                            invertGyro = profile.invertGyro,
                            sensitivity = profile.sensitivity.toFloat(),
                            soundEnabled = profile.soundEnabled,
                            hapticsEnabled = profile.hapticsEnabled,
                            peerStates = peerStates,
                            incomingHits = incomingHits,
                            onSyncTelemetry = { hp, alive, healing, healEnds, yaw, pitch, k, d, sc, shield, emote, emoteAt ->
                                viewModel.syncMyTelemetry(hp, alive, healing, healEnds, yaw, pitch, k, d, sc, shield, emote, emoteAt)
                            },
                            onFireHit = { targetUid, weaponId, isHeadshot, dmg ->
                                viewModel.firePvpHit(targetUid, weaponId, isHeadshot, dmg)
                            },
                            onFireFlashbang = { targetUid, weaponId ->
                                viewModel.fireFlashbang(targetUid, weaponId)
                            },
                            onConsumeHit = { viewModel.consumeHit(it) }, onFaceTemplateUpdated = { viewModel.updateFaceTemplateGradually(it) },
                            onFinishMatch = { wUid, wName -> viewModel.finishActiveMatch(wUid, wName) },
                            onRecordOutcome = { k, d, won -> viewModel.recordPvpResult(k, d, won) },
                            onRematch = {
                                val preset = MapPreset.entries.firstOrNull { it.name == room.mapPreset } ?: MapPreset.AR_ARENA
                                val goal = room.targetKills.coerceIn(3L, 30L)
                                val maxP = room.maxPlayers.coerceIn(2L, 8L)
                                viewModel.createMultiplayerRoom(preset, goal, maxP) {
                                    currentScreen = AppScreen.PVP_LOBBY
                                }
                            },
                            onLeave = {
                                viewModel.leaveActiveRoom()
                                currentScreen = AppScreen.HOME
                            }
                        )
                    } else {
                        currentScreen = AppScreen.PVP_LOBBY
                    }
                }
                else -> Unit
            }
        } else {
            Scaffold(
                containerColor = VoidNavy,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Canonical Landscape Navigation Rail
                    NavigationRail(
                        containerColor = DeepNavy,
                        header = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_mido_vr_logo),
                                contentDescription = "mido vr",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, ElectricCyan, CircleShape)
                            )
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        RailItem(
                            selected = currentScreen == AppScreen.HOME || currentScreen == AppScreen.PVP_LOBBY,
                            label = stringResource(R.string.nav_home),
                            icon = Icons.Default.Home,
                            onClick = { currentScreen = AppScreen.HOME }
                        )
                        RailItem(
                            selected = currentScreen == AppScreen.ARMORY,
                            label = stringResource(R.string.nav_armory),
                            icon = Icons.Default.Tune,
                            onClick = { currentScreen = AppScreen.ARMORY }
                        )
                        RailItem(
                            selected = currentScreen == AppScreen.LEADERBOARD,
                            label = stringResource(R.string.nav_leaderboard),
                            icon = Icons.Default.EmojiEvents,
                            onClick = { currentScreen = AppScreen.LEADERBOARD }
                        )
                        RailItem(
                            selected = currentScreen == AppScreen.SETTINGS,
                            label = stringResource(R.string.nav_settings),
                            icon = Icons.Default.Settings,
                            onClick = { currentScreen = AppScreen.SETTINGS }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentScreen) {
                            AppScreen.FACE_REGISTRATION -> FaceRegistrationScreen(onComplete = { photo, template -> viewModel.saveFaceRegistration(photo, template); currentScreen = AppScreen.HOME }, onSkip = { currentScreen = AppScreen.HOME }, isUpdate = profile.faceTemplate.isNotBlank()); AppScreen.HOME -> HomeScreen(
                                profile = profile,
                                claimedMissions = claimedMissions,
                                onClaimMission = { missionId, rewardPts, label ->
                                    if (missionId !in claimedMissions) {
                                        val updated = claimedMissions + missionId
                                        claimedMissions = updated
                                        prefs.edit().putStringSet("claimed_$todayKey", updated).apply()
                                        viewModel.claimMissionBonus(rewardPts, label)
                                    }
                                },
                                onPlayDrones = { mode ->
                                    selectedDroneMode = mode
                                    currentScreen = AppScreen.DRONE_ARENA
                                },
                                onOpenMultiplayer = { currentScreen = AppScreen.PVP_LOBBY },
                                onOpenArmory = { currentScreen = AppScreen.ARMORY },
                                onOpenSettings = { currentScreen = AppScreen.SETTINGS }
                            )
                            AppScreen.ARMORY -> ArmoryScreen(
                                equippedWeaponId = profile.selectedWeaponId,
                                currentLoadout = currentLoadout,
                                playerTotalPoints = profile.totalPoints,
                                onEquipWeapon = { viewModel.selectWeapon(it) },
                                onSaveGunsmith = { loadout ->
                                    viewModel.saveGunsmith(
                                        skin = loadout.skin.name,
                                        optic = loadout.optic.name,
                                        barrel = loadout.barrel.name,
                                        laser = loadout.laser.name
                                    )
                                }
                            )
                            AppScreen.LEADERBOARD -> LeaderboardScreen(
                                currentUserId = viewModel.currentUserId,
                                leaderboardState = leaderboardState
                            )
                            AppScreen.SETTINGS -> SettingsScreen(
                                profile = profile,
                                isAdminOwner = viewModel.isAdminOwner,
                                isBusy = isBusy,
                                onSaveSettings = { name, invert, sens, snd, hap ->
                                    viewModel.saveSettings(name, profile.selectedWeaponId, invert, sens, snd, hap)
                                },
                                onSaveBodyPhoto = { viewModel.saveBodyPhoto(it) },
                                onSaveFacePhoto = { viewModel.saveFacePhoto(it) }, onRegisterFace = { currentScreen = AppScreen.FACE_REGISTRATION }, onDeleteFaceRegistration = { viewModel.deleteFaceRegistration() },
                                onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                                isCheckingUpdates = isCheckingUpdates,
                                updateCheckStatus = updateCheckStatusText,
                                onPublishUpdate = { code, name, log, url, mand ->
                                    viewModel.publishForcedUpdate(code, name, log, url, mand)
                                },
                                onSignOut = {
                                    signOutUser(credentialManager, scope) {
                                        currentScreen = AppScreen.HOME
                                    }
                                }
                            )
                            AppScreen.PVP_LOBBY -> MultiplayerLobbyScreen(
                                myUid = viewModel.currentUserId,
                                profile = profile,
                                activeRoom = activeRoom,
                                peerStates = peerStates,
                                isBusy = isBusy,
                                onCreateRoom = { map, goal, max ->
                                    viewModel.createMultiplayerRoom(map, goal, max) {}
                                },
                                onJoinRoom = { code ->
                                    viewModel.joinMultiplayerRoom(code) {}
                                },
                                onStartMatch = { viewModel.startActiveMatch() },
                                onSendLobbyEmote = { emote ->
                                    viewModel.syncMyTelemetry(
                                        hp = 100L,
                                        alive = true,
                                        healingActive = false,
                                        healEndsAtEpochMs = 0L,
                                        yawDeg = 0.0,
                                        pitchDeg = 0.0,
                                        kills = 0L,
                                        deaths = 0L,
                                        score = 0L,
                                        shieldActive = false,
                                        quickEmote = emote,
                                        emoteAtEpochMs = System.currentTimeMillis()
                                    )
                                },
                                onLeaveRoom = { viewModel.leaveActiveRoom() },
                                onOpenSettingsForPhoto = { currentScreen = AppScreen.SETTINGS },
                                onBack = { currentScreen = AppScreen.HOME }
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }

        // Mandatory or Optional In-App Update Blocker
        val cfg = updateConfig
        if (cfg != null && (isMandatoryUpdate || showOptionalUpdate)) {
            UpdateScreen(
                config = cfg,
                isMandatory = isMandatoryUpdate,
                onDismiss = { viewModel.dismissOptionalUpdate() }
            )
        }
    }
}

@Composable
private fun MidoStudioSplashGate(content: @Composable () -> Unit) {
    var showStudioLogo by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1400L)
        showStudioLogo = false
    }
    if (showStudioLogo) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.mido_studio_logo),
                contentDescription = "MIDO STUDIO",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(320.dp).padding(24.dp)
            )
        }
    } else {
        content()
    }
}

@Composable
private fun RailItem(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = VoidNavy,
            selectedTextColor = ElectricCyan,
            indicatorColor = ElectricCyan,
            unselectedIconColor = TextSecondary,
            unselectedTextColor = TextSecondary
        )
    )
}
