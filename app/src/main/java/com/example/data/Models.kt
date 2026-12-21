package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RankTier(val arabicLabel: String, val minPoints: Int) {
    BRONZE("برونزي", 0),
    SILVER("فضي", 500),
    GOLD("ذهبي", 1500),
    PLATINUM("بلاتيني", 3500),
    DIAMOND("ماسي", 7000),
    LEGEND("أسطوري", 12000);

    companion object {
        fun fromPoints(points: Long): RankTier =
            entries.lastOrNull { points >= it.minPoints } ?: BRONZE

        fun safeValueOf(raw: String?): RankTier =
            entries.firstOrNull { it.name == raw } ?: BRONZE
    }
}

enum class RoomStatus {
    WAITING,
    PLAYING,
    FINISHED;

    companion object {
        fun safeValueOf(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class MapPreset(val arabicLabel: String) {
    AR_ARENA("ساحة الواقع المعزز"),
    NIGHT_GRID("الشبكة الليلية"),
    AURORA_DUNES("كثبان الشفق"),
    HARBOR_MIST("ضباب الميناء"),
    CYBER_WALL("الجدار السيبراني");

    companion object {
        fun safeValueOf(raw: String?): MapPreset =
            entries.firstOrNull { it.name == raw } ?: AR_ARENA
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "لاعب جديد",
    val selectedWeaponId: String = "m4_viper",
    val bodyPhotoBase64: String = "",
    val bodyIdSignature: String = "",
    val bodyBounds: String = "",
    val facePhotoBase64: String = "", val faceTemplate: String = "", val faceRegisteredAt: Long = 0L,
    val totalPoints: Long = 0L,
    val droneHighScore: Long = 0L,
    val pvpKills: Long = 0L,
    val pvpDeaths: Long = 0L,
    val pvpWins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val invertGyro: Boolean = false,
    val sensitivity: Double = 1.0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val weaponSkin: String = "DEFAULT",
    val weaponOptic: String = "STANDARD",
    val weaponBarrel: String = "STANDARD",
    val weaponLaser: String = "OFF",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
/** Public profile: shared identity and stats only. Never contains self photos. */
data class PublicProfile(
    @DocumentId val userId: String = "",
    val displayName: String = "",
    val bodyIdSignature: String = "",
    val points: Long = 0L,
    val rankTier: String = RankTier.BRONZE.name,
    val totalKills: Long = 0L,
    val totalDeaths: Long = 0L,
    val totalWins: Long = 0L,
    val selectedWeaponId: String = "pistol",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val rankTier: String = RankTier.BRONZE.name,
    val totalPoints: Long = 0L,
    val droneHighScore: Long = 0L,
    val pvpKills: Long = 0L,
    val pvpWins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val favoriteWeapon: String = "m4_viper",
    val publicEntry: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val status: String = RoomStatus.WAITING.name,
    val maxPlayers: Long = 4L,
    val memberUids: List<String> = emptyList(),
    val mapPreset: String = MapPreset.AR_ARENA.name,
    val targetKills: Long = 5L,
    val winnerUid: String = "",
    val winnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayerState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomCode: String = "",
    val displayName: String = "",
    val bodyPhotoBase64: String = "",
    val bodyIdSignature: String = "",
    val bodyBounds: String = "",
    val weaponId: String = "m4_viper",
    val hp: Long = 100L,
    val maxHp: Long = 100L,
    val alive: Boolean = true,
    val healingActive: Boolean = false,
    val healEndsAtEpochMs: Long = 0L,
    val shieldActive: Boolean = false,
    val faceTemplate: String = "", val quickEmote: String = "",
    val emoteAtEpochMs: Long = 0L,
    val yawDeg: Double = 0.0,
    val pitchDeg: Double = 0.0,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val score: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomHitEvent(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val attackerUid: String = "",
    val attackerName: String = "",
    val targetUid: String = "",
    val weaponId: String = "m4_viper",
    val hitZone: String = "BODY",
    val damage: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppVersionConfig(
    @DocumentId val id: String = "",
    val latestVersionCode: Long = 1L,
    val minRequiredVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val changelog: String = "",
    val updateUrl: String = "",
    val mandatory: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
