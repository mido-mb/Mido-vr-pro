package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.LegendViolet
import com.example.ui.theme.SilverRank

enum class WeaponSkin(
    val arabicLabel: String,
    val bodyTint: Color,
    val accentOverride: Color?,
    val requiredPoints: Long = 0L
) {
    DEFAULT("أصلي", Color(0xFF1A2535), null, 0L),
    CYBER_CYAN("سايبر أزرق", Color(0xFF0A2442), ElectricCyan, 0L),
    NEON_GOLD("ذهبي ملكي", Color(0xFF2B2210), GoldRank, 250L),
    CRIMSON_FURY("الغضب الأحمر", Color(0xFF2E1019), CrimsonAlert, 500L),
    EMERALD_GHOST("الشبح الأخضر", Color(0xFF0B2922), EmeraldHeal, 800L),
    VIOLET_PULSE("نبض البنفسج", Color(0xFF221438), LegendViolet, 1200L);

    companion object {
        fun safeValueOf(raw: String?): WeaponSkin =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

enum class WeaponOptic(
    val arabicLabel: String,
    val bonusAdsZoom: Float,
    val bonusAccuracy: Int
) {
    STANDARD("قياسي", 0f, 0),
    RED_DOT("نقطة حمراء", 0.22f, 5),
    HOLO("هولوغرافيك", 0.35f, 8),
    ZOOM_2X("منظار 2x", 0.65f, 12);

    companion object {
        fun safeValueOf(raw: String?): WeaponOptic =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class WeaponBarrel(
    val arabicLabel: String,
    val damageBonus: Int,
    val recoilMultiplier: Float,
    val silenced: Boolean
) {
    STANDARD("قياسي", 0, 1.0f, false),
    SUPPRESSOR("كاتم صوت", -1, 0.72f, true),
    EXTENDED("سبطانة ممتدة", 6, 0.92f, false);

    companion object {
        fun safeValueOf(raw: String?): WeaponBarrel =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class WeaponLaser(
    val arabicLabel: String,
    val beamColor: Color?,
    val spreadMultiplier: Float
) {
    OFF("بدون ليزر", null, 1.0f),
    CYAN("ليزر أزرق", ElectricCyan, 0.72f),
    CRIMSON("ليزر أحمر", CrimsonAlert, 0.68f),
    EMERALD("ليزر أخضر", EmeraldHeal, 0.72f);

    companion object {
        fun safeValueOf(raw: String?): WeaponLaser =
            entries.firstOrNull { it.name == raw } ?: OFF
    }
}

data class GunsmithLoadout(
    val skin: WeaponSkin = WeaponSkin.DEFAULT,
    val optic: WeaponOptic = WeaponOptic.STANDARD,
    val barrel: WeaponBarrel = WeaponBarrel.STANDARD,
    val laser: WeaponLaser = WeaponLaser.OFF,
    val upgradeLevel: Int = 0
) {
    fun applyTo(base: WeaponSpec): WeaponSpec {
        val accent = skin.accentOverride ?: base.accentColor
        return base.copy(
            damage = if (base.category == WeaponCategory.SNIPER) (base.damageAtUpgradeLevel(upgradeLevel) + barrel.damageBonus).coerceAtLeast(1) else (base.damageAtUpgradeLevel(upgradeLevel) + barrel.damageBonus).coerceIn(5, 10),
            recoilKick = (base.recoilKick * barrel.recoilMultiplier).coerceAtLeast(0.18f),
            spreadDeg = (base.spreadDeg * laser.spreadMultiplier).coerceAtLeast(0.08f),
            adsZoom = (base.adsZoom + optic.bonusAdsZoom).coerceAtMost(3.2f),
            accuracyStat = (base.accuracyStat + optic.bonusAccuracy).coerceAtMost(100),
            accentColor = accent,
            muzzleColor = if (barrel.silenced) ElectricCyan.copy(alpha = 0.65f) else base.muzzleColor
        )
    }
}

enum class DroneGameMode(val arabicLabel: String, val subtitle: String) {
    WAVES("الموجات", "موجات متصاعدة بدون نهاية"),
    BLITZ_60("تحدي 60ث", "اقضِ على أكبر عدد قبل الوقت"),
    SNIPER_ONLY("قناص فقط", "AWP مع مضاعفة نقاط الرأس"),
    BOSS_RAID("غارة الزعيم", "زعيم ضخم بأجزاء ضعف ومراحل")
}

object QuickEmotes {
    val all = listOf("جاهز!", "احذر!", "كفو!", "هاجم!", "ممتاز!", "اشحن!")
}
