package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BrightSkyBlue
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.LegendViolet
import com.example.ui.theme.NeonAzure
import com.example.ui.theme.SilverRank
import com.example.ui.theme.WarningAmber

enum class WeaponCategory(val arabicLabel: String) {
    PISTOL("مسدس"),
    SMG("رشاش خفيف"),
    ASSAULT("بندقية هجومية"),
    SHOTGUN("شوزن"),
    LMG("رشاش ثقيل"),
    SNIPER("قناص"),
    PLASMA("طاقة بلازما")
}

enum class FireMode(val arabicLabel: String) {
    AUTO("آلي"),
    SEMI("نصف آلي"),
    BURST("دفعات"),
    SHOTGUN("انتشار")
}

enum class WeaponSilhouette {
    PISTOL,
    HEAVY_PISTOL,
    SMG_SILENCED,
    SMG_COMPACT,
    ASSAULT_MODERN,
    ASSAULT_CLASSIC,
    BATTLE_RIFLE,
    SHOTGUN_PUMP,
    SHOTGUN_TACTICAL,
    LMG_BELT,
    SNIPER_BOLT,
    PLASMA_BLASTER
}

data class WeaponSpec(
    val id: String,
    val name: String,
    val arabicName: String,
    val category: WeaponCategory,
    val fireMode: FireMode,
    val silhouette: WeaponSilhouette,
    val damage: Int,
    val headshotMultiplier: Float,
    val fireRateMs: Long,
    val magazineSize: Int,
    val reloadTimeMs: Long,
    val recoilKick: Float,
    val spreadDeg: Float,
    val adsZoom: Float,
    val pellets: Int = 1,
    val accuracyStat: Int,
    val mobilityStat: Int,
    val accentColor: Color,
    val muzzleColor: Color,
    val unlockPoints: Int = 0
) {
    // Normal weapons: base 5, +1 per upgrade level, max 10. Snipers stay at 30.
    fun damageAtUpgradeLevel(upgradeLevel: Int): Int =
        if (category == WeaponCategory.SNIPER) 30
        else (5 + upgradeLevel.coerceIn(0, 5)).coerceAtMost(10)
}

object WeaponArsenal {
    val all: List<WeaponSpec> = listOf(
        WeaponSpec(
            id = "mido_plasma_x1",
            name = "Mido Plasma X1",
            arabicName = "ميدو بلازما X1",
            category = WeaponCategory.PLASMA,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.PLASMA_BLASTER,
            damage = 5,
            headshotMultiplier = 1.9f,
            fireRateMs = 135L,
            magazineSize = 28,
            reloadTimeMs = 1550L,
            recoilKick = 0.45f,
            spreadDeg = 0.6f,
            adsZoom = 1.45f,
            accuracyStat = 96,
            mobilityStat = 84,
            accentColor = ElectricCyan,
            muzzleColor = ElectricCyan,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "m4_viper",
            name = "M4A1 Viper",
            arabicName = "إم 4 فايبر",
            category = WeaponCategory.ASSAULT,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.ASSAULT_MODERN,
            damage = 5,
            headshotMultiplier = 1.75f,
            fireRateMs = 105L,
            magazineSize = 30,
            reloadTimeMs = 1650L,
            recoilKick = 0.55f,
            spreadDeg = 1.1f,
            adsZoom = 1.35f,
            accuracyStat = 88,
            mobilityStat = 78,
            accentColor = BrightSkyBlue,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "ak_storm",
            name = "AK-47 Storm",
            arabicName = "كلاشنكوف ستورم",
            category = WeaponCategory.ASSAULT,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.ASSAULT_CLASSIC,
            damage = 5,
            headshotMultiplier = 1.85f,
            fireRateMs = 128L,
            magazineSize = 30,
            reloadTimeMs = 1900L,
            recoilKick = 0.92f,
            spreadDeg = 1.8f,
            adsZoom = 1.3f,
            accuracyStat = 76,
            mobilityStat = 72,
            accentColor = WarningAmber,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "scar_h_marksman",
            name = "SCAR-H Titan",
            arabicName = "سكار-إتش تيتان",
            category = WeaponCategory.ASSAULT,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.BATTLE_RIFLE,
            damage = 5,
            headshotMultiplier = 1.85f,
            fireRateMs = 155L,
            magazineSize = 24,
            reloadTimeMs = 1950L,
            recoilKick = 0.85f,
            spreadDeg = 1.2f,
            adsZoom = 1.55f,
            accuracyStat = 86,
            mobilityStat = 69,
            accentColor = GoldRank,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "mp5_sd",
            name = "MP5-SD Stealth",
            arabicName = "إم بي 5 كاتم",
            category = WeaponCategory.SMG,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.SMG_SILENCED,
            damage = 5,
            headshotMultiplier = 1.6f,
            fireRateMs = 82L,
            magazineSize = 35,
            reloadTimeMs = 1400L,
            recoilKick = 0.34f,
            spreadDeg = 1.35f,
            adsZoom = 1.22f,
            accuracyStat = 84,
            mobilityStat = 92,
            accentColor = EmeraldHeal,
            muzzleColor = ElectricCyan,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "vector_45",
            name = "Vector .45 ACP",
            arabicName = "فيكتور السريع",
            category = WeaponCategory.SMG,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.SMG_COMPACT,
            damage = 5,
            headshotMultiplier = 1.55f,
            fireRateMs = 64L,
            magazineSize = 32,
            reloadTimeMs = 1350L,
            recoilKick = 0.38f,
            spreadDeg = 1.7f,
            adsZoom = 1.2f,
            accuracyStat = 80,
            mobilityStat = 95,
            accentColor = NeonAzure,
            muzzleColor = BrightSkyBlue,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "glock_19x",
            name = "Glock-19X Tac",
            arabicName = "جلوك 19X تكتيكي",
            category = WeaponCategory.PISTOL,
            fireMode = FireMode.SEMI,
            silhouette = WeaponSilhouette.PISTOL,
            damage = 5,
            headshotMultiplier = 1.75f,
            fireRateMs = 150L,
            magazineSize = 18,
            reloadTimeMs = 1100L,
            recoilKick = 0.42f,
            spreadDeg = 1.15f,
            adsZoom = 1.15f,
            accuracyStat = 85,
            mobilityStat = 99,
            accentColor = SilverRank,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "deagle_50",
            name = "Desert Eagle .50",
            arabicName = "ديزرت إيغل .50",
            category = WeaponCategory.PISTOL,
            fireMode = FireMode.SEMI,
            silhouette = WeaponSilhouette.HEAVY_PISTOL,
            damage = 5,
            headshotMultiplier = 2.0f,
            fireRateMs = 310L,
            magazineSize = 8,
            reloadTimeMs = 1450L,
            recoilKick = 1.28f,
            spreadDeg = 1.4f,
            adsZoom = 1.25f,
            accuracyStat = 78,
            mobilityStat = 90,
            accentColor = GoldRank,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "m870_breacher",
            name = "M870 Breacher",
            arabicName = "شوزن M870",
            category = WeaponCategory.SHOTGUN,
            fireMode = FireMode.SHOTGUN,
            silhouette = WeaponSilhouette.SHOTGUN_PUMP,
            damage = 5,
            headshotMultiplier = 1.5f,
            fireRateMs = 680L,
            magazineSize = 8,
            reloadTimeMs = 2100L,
            recoilKick = 1.45f,
            spreadDeg = 4.6f,
            adsZoom = 1.12f,
            pellets = 6,
            accuracyStat = 58,
            mobilityStat = 70,
            accentColor = CrimsonAlert,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "spas_12",
            name = "SPAS-12 Combat",
            arabicName = "سباس 12 القتالي",
            category = WeaponCategory.SHOTGUN,
            fireMode = FireMode.SHOTGUN,
            silhouette = WeaponSilhouette.SHOTGUN_TACTICAL,
            damage = 5,
            headshotMultiplier = 1.45f,
            fireRateMs = 420L,
            magazineSize = 10,
            reloadTimeMs = 2200L,
            recoilKick = 1.25f,
            spreadDeg = 4.1f,
            adsZoom = 1.15f,
            pellets = 6,
            accuracyStat = 64,
            mobilityStat = 68,
            accentColor = CrimsonAlert,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "m249_saw",
            name = "M249 SAW LMG",
            arabicName = "إم 249 الرشاش الثقيل",
            category = WeaponCategory.LMG,
            fireMode = FireMode.AUTO,
            silhouette = WeaponSilhouette.LMG_BELT,
            damage = 5,
            headshotMultiplier = 1.65f,
            fireRateMs = 112L,
            magazineSize = 75,
            reloadTimeMs = 2650L,
            recoilKick = 0.72f,
            spreadDeg = 2.0f,
            adsZoom = 1.25f,
            accuracyStat = 74,
            mobilityStat = 54,
            accentColor = WarningAmber,
            muzzleColor = WarningAmber,
            unlockPoints = 0
        ),
        WeaponSpec(
            id = "awp_arctic",
            name = "AWP Arctic",
            arabicName = "قناصة AWP الجليدية",
            category = WeaponCategory.SNIPER,
            fireMode = FireMode.SEMI,
            silhouette = WeaponSilhouette.SNIPER_BOLT,
            damage = 30,
            headshotMultiplier = 1.7f,
            fireRateMs = 1050L,
            magazineSize = 6,
            reloadTimeMs = 2300L,
            recoilKick = 1.65f,
            spreadDeg = 0.12f,
            adsZoom = 2.4f,
            accuracyStat = 99,
            mobilityStat = 58,
            accentColor = LegendViolet,
            muzzleColor = ElectricCyan,
            unlockPoints = 0
        ),
        WeaponSpec(id="aurora_pulse", name="Aurora Pulse", arabicName="Aurora Pulse", category=WeaponCategory.PLASMA, fireMode=FireMode.AUTO, silhouette=WeaponSilhouette.PLASMA_BLASTER, damage=5, headshotMultiplier=1.8f, fireRateMs=150L, magazineSize=28, reloadTimeMs=1500L, recoilKick=0.35f, spreadDeg=0.12f, adsZoom=1.4f, accuracyStat=97, mobilityStat=86, accentColor=Color(0xFF69F0AE), muzzleColor=Color(0xFF69F0AE), unlockPoints=2400),
        WeaponSpec(id="dune_viper", name="Dune Viper", arabicName="Dune Viper", category=WeaponCategory.SNIPER, fireMode=FireMode.SEMI, silhouette=WeaponSilhouette.SNIPER_BOLT, damage=30, headshotMultiplier=2.4f, fireRateMs=1100L, magazineSize=8, reloadTimeMs=2200L, recoilKick=0.9f, spreadDeg=0.05f, adsZoom=3.2f, accuracyStat=99, mobilityStat=62, accentColor=Color(0xFFFFD54F), muzzleColor=Color(0xFFFFD54F), unlockPoints=3600),
        WeaponSpec(id="harbor_wave", name="Harbor Wave", arabicName="Harbor Wave", category=WeaponCategory.SHOTGUN, fireMode=FireMode.SHOTGUN, silhouette=WeaponSilhouette.SHOTGUN_TACTICAL, damage=5, headshotMultiplier=1.4f, fireRateMs=520L, magazineSize=18, reloadTimeMs=1900L, recoilKick=0.7f, spreadDeg=1.8f, adsZoom=1.15f, pellets=6, accuracyStat=78, mobilityStat=80, accentColor=Color(0xFF40C4FF), muzzleColor=Color(0xFF40C4FF), unlockPoints=1900)

    )

    fun byId(id: String): WeaponSpec =
        all.firstOrNull { it.id == id } ?: all.first()
}


data class ShieldSpec(val id: String, val name: String, val description: String, val capacity: Int, val rechargePerSecond: Int, val color: Color, val price: Int)

val shieldCatalog: List<ShieldSpec> = listOf(
    ShieldSpec("aegis_bloom", "Aegis Bloom", "Original balanced energy shield.", 60, 8, Color(0xFF69F0AE), 1200),
    ShieldSpec("solar_ward", "Solar Ward", "Original high-capacity shield with slower recharge.", 100, 5, Color(0xFFFFD54F), 2200),
    ShieldSpec("tide_guard", "Tide Guard", "Original fast-recharge shield for mobile play.", 45, 14, Color(0xFF40C4FF), 1600)
)
