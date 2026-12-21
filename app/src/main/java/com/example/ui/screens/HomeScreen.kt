package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext; import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImageUtils
import com.example.data.RankTier
import com.example.data.UserProfile
import com.example.game.DroneGameMode
import com.example.game.GunsmithLoadout
import com.example.game.WeaponArsenal
import com.example.game.WeaponBarrel
import com.example.game.WeaponLaser
import com.example.game.WeaponOptic
import com.example.game.WeaponSkin
import com.example.ui.components.RankBadge
import com.example.ui.components.RankProgressStrip
import com.example.ui.components.WeaponSilhouettePreview
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun HomeScreen(
    profile: UserProfile,
    claimedMissions: Set<String>,
    onClaimMission: (missionId: String, rewardPts: Long, label: String) -> Unit,
    onPlayDrones: (DroneGameMode) -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val loadout = remember(profile.weaponSkin, profile.weaponOptic, profile.weaponBarrel, profile.weaponLaser) {
        GunsmithLoadout(
            skin = WeaponSkin.safeValueOf(profile.weaponSkin),
            optic = WeaponOptic.safeValueOf(profile.weaponOptic),
            barrel = WeaponBarrel.safeValueOf(profile.weaponBarrel),
            laser = WeaponLaser.safeValueOf(profile.weaponLaser)
        )
    }
    val activeWeapon = remember(profile.selectedWeaponId, loadout) {
        loadout.applyTo(WeaponArsenal.byId(profile.selectedWeaponId))
    }
    val rank = remember(profile.totalPoints) { RankTier.fromPoints(profile.totalPoints) }
    val faceBitmap = remember(profile.facePhotoBase64) {
        ImageUtils.decodeBase64ToImageBitmap(profile.facePhotoBase64)
    }
    var selectedDroneMode by remember { mutableStateOf(DroneGameMode.WAVES) }; val todayKey = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }; val daySeed = remember { java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) }; val dailyScoreTarget = 400L + (daySeed % 4) * 200L; val dailyMatchesTarget = 2L + (daySeed % 3); val dailyPvpTarget = 1L + (daySeed % 3); val dailyContext = LocalContext.current; val dailyPrefs = remember { dailyContext.getSharedPreferences("mido_daily", android.content.Context.MODE_PRIVATE) }; val dailyBase = remember(todayKey) { if (!dailyPrefs.contains(todayKey + "_matches")) { dailyPrefs.edit().putLong(todayKey + "_matches", profile.matchesPlayed).putLong(todayKey + "_pvp", profile.pvpKills).apply() }; Pair(dailyPrefs.getLong(todayKey + "_matches", profile.matchesPlayed), dailyPrefs.getLong(todayKey + "_pvp", profile.pvpKills)) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VoidNavy.copy(alpha = 0.86f),
                            VoidNavy.copy(alpha = 0.72f),
                            VoidNavy.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Player Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onOpenSettings() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(VoidNavy)
                                .border(1.5.dp, ElectricCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (faceBitmap != null) {
                                Image(faceBitmap, profile.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Default.Person, null, tint = ElectricCyan)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.width(196.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                                RankBadge(tier = rank, compact = true)
                            }
                            RankProgressStrip(totalPoints = profile.totalPoints, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                // Active Weapon Quick Chip with live skin/attachments preview
                Surface(
                    color = TacticalSurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, activeWeapon.accentColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clickable { onOpenArmory() }
                        .testTag("home_weapon_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WeaponSilhouettePreview(
                            weapon = activeWeapon,
                            loadout = loadout,
                            modifier = Modifier.size(width = 76.dp, height = 34.dp)
                        )
                        Column {
                            Text(activeWeapon.arabicName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Text("DMG ${activeWeapon.damage} • ${loadout.skin.arabicLabel}", style = MaterialTheme.typography.labelSmall, color = activeWeapon.accentColor)
                        }
                        Icon(Icons.Default.Tune, contentDescription = "Armory", tint = activeWeapon.accentColor)
                    }
                }
            }

            // Dual Game Mode Hero Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ModeHeroCard(
                    title = stringResource(R.string.mode_drone_title),
                    subtitle = selectedDroneMode.subtitle,
                    badge = "أعلى نتيجة: ${profile.droneHighScore}",
                    bannerRes = R.drawable.img_drone_mode_banner,
                    accent = ElectricCyan,
                    icon = Icons.Default.Radar,
                    buttonLabel = "ابدأ ${selectedDroneMode.arabicLabel}",
                    testTag = "play_drone_mode_card",
                    onClick = { onPlayDrones(selectedDroneMode) },
                    extraHeader = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            DroneGameMode.entries.forEach { m ->
                                FilterChip(
                                    selected = selectedDroneMode == m,
                                    onClick = { selectedDroneMode = m },
                                    label = { Text(m.arabicLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )

                ModeHeroCard(
                    title = stringResource(R.string.mode_pvp_title),
                    subtitle = stringResource(R.string.mode_pvp_sub),
                    badge = "إقصاءات: ${profile.pvpKills} • فوز: ${profile.pvpWins}",
                    bannerRes = R.drawable.img_pvp_mode_banner,
                    accent = CrimsonAlert,
                    icon = Icons.Default.Groups,
                    buttonLabel = "دخول الغرف",
                    testTag = "play_pvp_mode_card",
                    onClick = onOpenMultiplayer,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Daily Missions Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MissionPill(
                    title = "يومي: دمر الدرونات ($dailyScoreTarget+)",
                    reward = 150L,
                    done = profile.droneHighScore >= dailyScoreTarget,
                    claimed = ("daily_" + todayKey + "_drone") in claimedMissions,
                    color = ElectricCyan,
                    onClaim = { onClaimMission(("daily_" + todayKey + "_drone"), 150L, "تحدي الدرونات") },
                    modifier = Modifier.weight(1f)
                )
                MissionPill(
                    title = "يومي: العب $dailyMatchesTarget مباريات",
                    reward = 200L,
                    done = profile.matchesPlayed - dailyBase.first >= dailyMatchesTarget,
                    claimed = ("daily_" + todayKey + "_matches") in claimedMissions,
                    color = GoldRank,
                    onClaim = { onClaimMission(("daily_" + todayKey + "_matches"), 200L, "مهمة المثابرة") },
                    modifier = Modifier.weight(1f)
                )
                MissionPill(
                    title = "يومي: حقق $dailyPvpTarget إقصاء PvP",
                    reward = 250L,
                    done = profile.pvpKills - dailyBase.second >= dailyPvpTarget,
                    claimed = ("daily_" + todayKey + "_pvp") in claimedMissions,
                    color = EmeraldHeal,
                    onClaim = { onClaimMission(("daily_" + todayKey + "_pvp"), 250L, "أول إقصاء أونلاين") },
                    modifier = Modifier.weight(1f)
                )
            }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MissionPill(title = "Aurora Patrol 1500+", reward = 300L, done = profile.droneHighScore >= 1500L, claimed = "aurora_patrol" in claimedMissions, color = ElectricCyan, onClaim = { onClaimMission("aurora_patrol", 300L, "Aurora Patrol") }, modifier = Modifier.weight(1f))
            MissionPill(title = "Harbor League 10", reward = 350L, done = profile.matchesPlayed >= 10L, claimed = "harbor_league" in claimedMissions, color = GoldRank, onClaim = { onClaimMission("harbor_league", 350L, "Harbor League") }, modifier = Modifier.weight(1f))
            MissionPill(title = "Dune Duelist 5", reward = 400L, done = profile.pvpKills >= 5L, claimed = "dune_duelist" in claimedMissions, color = EmeraldHeal, onClaim = { onClaimMission("dune_duelist", 400L, "Dune Duelist") }, modifier = Modifier.weight(1f))
        }
        }
    }
}

@Composable
private fun ModeHeroCard(
    title: String,
    subtitle: String,
    badge: String,
    bannerRes: Int,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit,
    extraHeader: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        color = TacticalSurface,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = bannerRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                VoidNavy.copy(alpha = 0.35f),
                                VoidNavy.copy(alpha = 0.72f),
                                VoidNavy.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VoidNavy.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.MilitaryTech, null, tint = accent, modifier = Modifier.size(14.dp))
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                extraHeader?.invoke()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(2.dp))
                Surface(color = accent, shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = VoidNavy, modifier = Modifier.size(20.dp))
                        Text(buttonLabel, style = MaterialTheme.typography.labelLarge, color = VoidNavy, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionPill(
    title: String,
    reward: Long,
    done: Boolean,
    claimed: Boolean,
    color: Color,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (done && !claimed) color.copy(alpha = 0.22f) else TacticalSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (done && !claimed) color else color.copy(alpha = 0.28f)),
        modifier = modifier.clickable(enabled = done && !claimed, onClick = onClaim)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.CardGiftcard, null, tint = if (claimed) TextSecondary else color, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
            }
            Text(
                text = when {
                    claimed -> "تم ✓"
                    done -> "استلام +$reward"
                    else -> "+$reward"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (claimed) TextSecondary else color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
