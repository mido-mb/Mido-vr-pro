package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth, private val appContext: Context? = null
) {
    constructor(context: Context) : this(db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)), appContext = context.applicationContext)

    private val weaponPrefs get() = appContext?.getSharedPreferences("mido_weapon_choice", Context.MODE_PRIVATE); fun savedWeaponId(): String? = weaponPrefs?.getString("selectedWeaponId", null)?.takeIf { it.isNotBlank() }; private fun persistWeaponIdLocally(weaponId: String) { weaponPrefs?.edit()?.putString("selectedWeaponId", weaponId)?.apply() }; private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // -------------------------------------------------------------------------
    // User Profile & Preferences
    // -------------------------------------------------------------------------

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) { val profile = snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE); val savedWeapon = savedWeaponId(); if (profile != null && savedWeapon != null) profile.copy(selectedWeaponId = savedWeapon) else profile } else null
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    suspend fun ensureUserProfile(defaultName: String): Result<UserProfile> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                syncLeaderboardEntry(existing.copy(userId = uid))
                Result.success(existing.copy(userId = uid))
            } else {
                val safeName = sanitizeDisplayName(defaultName)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "selectedWeaponId" to "mido_plasma_x1",
                    "totalPoints" to 0L,
                    "droneHighScore" to 0L,
                    "pvpKills" to 0L,
                    "pvpDeaths" to 0L,
                    "pvpWins" to 0L,
                    "matchesPlayed" to 0L,
                    "invertGyro" to false,
                    "sensitivity" to 1.0,
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val created = UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    selectedWeaponId = "mido_plasma_x1"
                )
                syncLeaderboardEntry(created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        displayName: String,
        selectedWeaponId: String,
        invertGyro: Boolean,
        sensitivity: Double,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        currentProfile: UserProfile
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val safeName = sanitizeDisplayName(displayName)
            val safeSens = sensitivity.coerceIn(0.3, 3.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "selectedWeaponId" to selectedWeaponId.take(30),
                    "invertGyro" to invertGyro,
                    "sensitivity" to safeSens,
                    "soundEnabled" to soundEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(
                currentProfile.copy(
                    userId = uid,
                    displayName = safeName,
                    selectedWeaponId = selectedWeaponId.take(30)
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSelectedWeapon(weaponId: String, currentProfile: UserProfile): Result<Unit> { persistWeaponIdLocally(weaponId.take(30));
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val safeWeapon = weaponId.take(30)
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedWeaponId" to safeWeapon,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(currentProfile.copy(userId = uid, selectedWeaponId = safeWeapon))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGunsmithLoadout(
        skin: String,
        optic: String,
        barrel: String,
        laser: String
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "weaponSkin" to skin.take(30),
                    "weaponOptic" to optic.take(30),
                    "weaponBarrel" to barrel.take(30),
                    "weaponLaser" to laser.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardBonusPoints(bonus: Long, profile: UserProfile): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val newTotal = (profile.totalPoints + bonus.coerceIn(10L, 1000L)).coerceAtLeast(0L)
            db.collection("users").document(uid).update(
                mapOf(
                    "totalPoints" to newTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(profile.copy(userId = uid, totalPoints = newTotal))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBodyPhoto(base64: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            require(base64.length <= 220000) { "Body photo too large; please retake." }
            val identification = identifyBodyPhoto(base64)
            db.collection("users").document(uid).update(
                mapOf(
                    "bodyPhotoBase64" to hideFaceInBodyPhoto(base64, identification.bounds),
                    "bodyIdSignature" to identification.signature.take(32),
                    "bodyBounds" to identification.bounds.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching { db.collection("users").document(uid).get().await().toObject(UserProfile::class.java)?.let { syncLeaderboardEntry(it.copy(userId = uid)) } }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFaceRegistration(photoBase64: String, template: String): Result<Unit> { return try { val uid = requireUserId(); db.collection("users").document(uid).update(mapOf("facePhotoBase64" to photoBase64.take(220000), "faceTemplate" to template.take(12000), "faceRegisteredAt" to System.currentTimeMillis(), "updatedAt" to FieldValue.serverTimestamp())).await(); Result.success(Unit) } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) } } suspend fun deleteFaceRegistration(): Result<Unit> { return try { val uid = requireUserId(); db.collection("users").document(uid).update(mapOf("facePhotoBase64" to "", "faceTemplate" to "", "faceRegisteredAt" to 0L, "updatedAt" to FieldValue.serverTimestamp())).await(); Result.success(Unit) } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) } } suspend fun updateFaceTemplate(template: String): Result<Unit> { return try { val uid = requireUserId(); db.collection("users").document(uid).update(mapOf("faceTemplate" to template.take(12000), "updatedAt" to FieldValue.serverTimestamp())).await(); Result.success(Unit) } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) } } suspend fun updateFacePhoto(base64: String, currentProfile: UserProfile): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            require(base64.length <= 120000) { "Face photo too large; please retake." }
            db.collection("users").document(uid).update(
                mapOf(
                    "facePhotoBase64" to base64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(currentProfile.copy(userId = uid, facePhotoBase64 = ""))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDroneRun(score: Long, profile: UserProfile): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val earnedPoints = (score / 4L).coerceAtLeast(10L)
            val newTotal = (profile.totalPoints + earnedPoints).coerceAtLeast(0L)
            val newHigh = maxOf(profile.droneHighScore, score)
            val newMatches = profile.matchesPlayed + 1L
            db.collection("users").document(uid).update(
                mapOf(
                    "totalPoints" to newTotal,
                    "droneHighScore" to newHigh,
                    "matchesPlayed" to newMatches,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(
                profile.copy(
                    userId = uid,
                    totalPoints = newTotal,
                    droneHighScore = newHigh,
                    matchesPlayed = newMatches
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPvpOutcome(
        kills: Long,
        deaths: Long,
        won: Boolean,
        profile: UserProfile
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val earned = kills * 80L + (if (won) 220L else 40L)
            val newTotal = profile.totalPoints + earned
            val newKills = profile.pvpKills + kills
            val newDeaths = profile.pvpDeaths + deaths
            val newWins = profile.pvpWins + (if (won) 1L else 0L)
            val newMatches = profile.matchesPlayed + 1L
            db.collection("users").document(uid).update(
                mapOf(
                    "totalPoints" to newTotal,
                    "pvpKills" to newKills,
                    "pvpDeaths" to newDeaths,
                    "pvpWins" to newWins,
                    "matchesPlayed" to newMatches,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(
                profile.copy(
                    userId = uid,
                    totalPoints = newTotal,
                    pvpKills = newKills,
                    pvpDeaths = newDeaths,
                    pvpWins = newWins,
                    matchesPlayed = newMatches
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Leaderboard
    // -------------------------------------------------------------------------

    private suspend fun syncLeaderboardEntry(profile: UserProfile) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = db.collection("leaderboard").document(uid)
        val payload = mapOf(
            "userId" to uid,
            "displayName" to sanitizeDisplayName(profile.displayName),
            "rankTier" to RankTier.fromPoints(profile.totalPoints).name,
            "totalPoints" to profile.totalPoints,
            "droneHighScore" to profile.droneHighScore,
            "pvpKills" to profile.pvpKills,
            "pvpWins" to profile.pvpWins,
            "matchesPlayed" to profile.matchesPlayed,
            "favoriteWeapon" to profile.selectedWeaponId.ifBlank { "mido_plasma_x1" }.take(30),
            "publicEntry" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        try {
            docRef.set(payload).await()
            // Public mirror for the website: display name + score ONLY.
            runCatching {
                db.collection("publicLeaderboard").document(uid).set(
                    mapOf(
                        "displayName" to sanitizeDisplayName(profile.displayName),
                        "totalPoints" to profile.totalPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        db.collection("publicProfiles").document(uid).set(
            mapOf(
                "userId" to uid,
                "displayName" to profile.displayName.ifBlank { "Player" }.take(30),
                "bodyIdSignature" to profile.bodyIdSignature.take(32),
                "points" to profile.totalPoints,
                "rankTier" to RankTier.fromPoints(profile.totalPoints).name,
                "totalKills" to profile.pvpKills,
                "totalDeaths" to profile.pvpDeaths,
                "totalWins" to profile.pvpWins,
                "selectedWeaponId" to profile.selectedWeaponId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "leaderboard/$uid")
        }
    }

    fun observePublicProfile(userId: String): Flow<PublicProfile?> =
        db.collection("publicProfiles").document(userId).snapshots().map { snapshot ->
            snapshot.toObject(PublicProfile::class.java)?.copy(userId = snapshot.id)
        }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereEqualTo("publicEntry", true)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.totalPoints }
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "leaderboard")
                }
                throw error
            }

    // -------------------------------------------------------------------------
    // Multiplayer Rooms & Real-Time PvP
    // -------------------------------------------------------------------------

    suspend fun createRoom(
        mapPreset: MapPreset,
        targetKills: Long,
        maxPlayers: Long,
        profile: UserProfile
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            path = "rooms/$code"
            val roomPayload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "status" to RoomStatus.WAITING.name,
                "maxPlayers" to maxPlayers.coerceIn(2L, 8L),
                "memberUids" to listOf(uid),
                "mapPreset" to mapPreset.name,
                "targetKills" to targetKills.coerceIn(3L, 30L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(roomPayload).await()
            upsertMyPlayerState(
                roomCode = code,
                profile = profile,
                hp = 100L,
                alive = true,
                healingActive = false,
                healEndsAtEpochMs = 0L,
                yawDeg = 0.0,
                pitchDeg = 0.0,
                kills = 0L,
                deaths = 0L,
                score = 0L
            )
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomCodeRaw: String, profile: UserProfile): Result<GameRoom> {
        val code = roomCodeRaw.trim().uppercase().filter { it.isLetterOrDigit() }
        if (code.length < 4 || code.length > 12) {
            return Result.failure(IllegalArgumentException("كود الغرفة غير صالح"))
        }
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("لم يتم العثور على غرفة بهذا الكود"))
            }
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("بيانات الغرفة غير متوفرة"))
            if (room.status != RoomStatus.WAITING.name && uid !in room.memberUids) {
                return Result.failure(IllegalStateException("المواجهة قد بدأت بالفعل"))
            }
            if (uid !in room.memberUids && room.memberUids.size >= room.maxPlayers) {
                return Result.failure(IllegalStateException("الغرفة ممتلئة"))
            }
            val updatedMembers = (room.memberUids + uid).distinct()
            if (uid !in room.memberUids) {
                docRef.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            upsertMyPlayerState(
                roomCode = code,
                profile = profile,
                hp = 100L,
                alive = true,
                healingActive = false,
                healEndsAtEpochMs = 0L,
                yawDeg = 0.0,
                pitchDeg = 0.0,
                kills = 0L,
                deaths = 0L,
                score = 0L
            )
            Result.success(room.copy(memberUids = updatedMembers))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> =
        db.collection("rooms").document(roomCode)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.GET, "rooms/$roomCode")
                throw error
            }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> =
        db.collection("rooms")
            .whereArrayContains("memberUids", userId)
            .limit(20)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status != RoomStatus.FINISHED.name }
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "rooms")
                }
                throw error
            }

    suspend fun startRoomMatch(roomCode: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to RoomStatus.PLAYING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishRoomMatch(
        roomCode: String,
        winnerUid: String,
        winnerName: String
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to RoomStatus.FINISHED.name,
                    "winnerUid" to winnerUid.take(128),
                    "winnerName" to sanitizeDisplayName(winnerName),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String, currentMembers: List<String>): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val remaining = currentMembers.filter { it != uid }
            if (remaining.isNotEmpty()) {
                db.collection("rooms").document(roomCode).update(
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertMyPlayerState(
        roomCode: String,
        profile: UserProfile,
        hp: Long,
        alive: Boolean,
        healingActive: Boolean,
        healEndsAtEpochMs: Long,
        yawDeg: Double,
        pitchDeg: Double,
        kills: Long,
        deaths: Long,
        score: Long,
        shieldActive: Boolean = false,
        quickEmote: String = "",
        emoteAtEpochMs: Long = 0L
    ): Result<Unit> {
        var path = "rooms/$roomCode/players/unknown"
        return try {
            val uid = requireUserId()
            path = "rooms/$roomCode/players/$uid"
            val payload = mapOf(
                "userId" to uid,
                "roomCode" to roomCode,
                "displayName" to sanitizeDisplayName(profile.displayName),
                "bodyPhotoBase64" to hideFaceInBodyPhoto(profile.bodyPhotoBase64, profile.bodyBounds),
                "bodyIdSignature" to profile.bodyIdSignature.take(32),
                "bodyBounds" to profile.bodyBounds.take(120),
                "weaponId" to profile.selectedWeaponId.ifBlank { "mido_plasma_x1" }.take(30),
                "hp" to hp.coerceIn(0L, 100L),
                "maxHp" to 100L,
                "alive" to alive,
                "healingActive" to healingActive,
                "healEndsAtEpochMs" to healEndsAtEpochMs.coerceAtLeast(0L),
                "shieldActive" to shieldActive,
                "quickEmote" to quickEmote.take(24).takeIf { it.isNotBlank() },
                "emoteAtEpochMs" to emoteAtEpochMs.coerceAtLeast(0L),
                "yawDeg" to yawDeg.coerceIn(-360.0, 360.0),
                "pitchDeg" to pitchDeg.coerceIn(-180.0, 180.0),
                "kills" to kills.coerceIn(0L, 500L),
                "deaths" to deaths.coerceIn(0L, 500L),
                "score" to score.coerceIn(0L, 1000000L),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("rooms").document(roomCode)
                .collection("players").document(uid)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePeerPlayerState(roomCode: String, peerUid: String): Flow<RoomPlayerState?> =
        db.collection("rooms").document(roomCode)
            .collection("players").document(peerUid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(RoomPlayerState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsError = error.findFirestoreException()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.GET, "rooms/$roomCode/players/$peerUid")
                emit(null)
            }

    suspend fun sendHitEvent(
        roomCode: String,
        targetUid: String,
        attackerName: String,
        weaponId: String,
        hitZone: String,
        damage: Long
    ): Result<Unit> {
        val path = "rooms/$roomCode/hits"
        return try {
            val uid = requireUserId()
            if (uid == targetUid) return Result.success(Unit)
            val safeZone = when (hitZone) {
                "HEAD" -> "HEAD"
                "FLASH" -> "FLASH"
                else -> "BODY"
            }
            val docRef = db.collection("rooms").document(roomCode).collection("hits").document()
            docRef.set(
                mapOf(
                    "roomCode" to roomCode,
                    "attackerUid" to uid,
                    "attackerName" to sanitizeDisplayName(attackerName),
                    "targetUid" to targetUid,
                    "weaponId" to weaponId.take(30),
                    "hitZone" to safeZone,
                    "damage" to damage.coerceIn(0L, 150L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeIncomingHits(roomCode: String, myUid: String): Flow<List<RoomHitEvent>> =
        flow {
            if (myUid.isBlank()) return@flow
            emitAll(
                db.collection("rooms").document(roomCode).collection("hits")
                    .whereEqualTo("targetUid", myUid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(RoomHitEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catch { error ->
                        val fsError = error.findFirestoreException()
                        if (fsError == null && error is CancellationException) throw error
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "rooms/$roomCode/hits")
                        emit(emptyList())
                    }
            )
        }

    suspend fun deleteHitEvent(roomCode: String, hitId: String): Result<Unit> {
        val path = "rooms/$roomCode/hits/$hitId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).collection("hits").document(hitId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Forced In-App Update Configuration
    // -------------------------------------------------------------------------

    suspend fun fetchAppVersionConfig(): Result<AppVersionConfig?> { ForcedUpdateChecker.fetchForcedUpdateConfig()?.let { return Result.success(it) };
        val path = "app_config/version"
        return try {
            requireUserId()
            val snap = db.collection("app_config").document("version").get().await()
            val config = if (snap.exists()) {
                snap.toObject(AppVersionConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun publishAppUpdate(
        latestVersionCode: Long,
        minRequiredVersionCode: Long,
        latestVersionName: String,
        changelog: String,
        updateUrl: String,
        mandatory: Boolean
    ): Result<Unit> {
        val path = "app_config/version"
        return try {
            requireUserId()
            db.collection("app_config").document("version").set(
                mapOf(
                    "latestVersionCode" to latestVersionCode.coerceAtLeast(1L),
                    "minRequiredVersionCode" to minRequiredVersionCode.coerceAtLeast(1L),
                    "latestVersionName" to latestVersionName.trim().take(30).ifBlank { "1.0" },
                    "changelog" to changelog.trim().take(1000).ifBlank { "تحسينات عامة وإصلاحات" },
                    "updateUrl" to updateUrl.trim().take(500),
                    "mandatory" to mandatory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val ROOM_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()

        fun generateRoomCode(): String =
            buildString {
                repeat(6) { append(ROOM_CHARS[random.nextInt(ROOM_CHARS.length)]) }
            }

        fun sanitizeDisplayName(raw: String): String {
            val cleaned = raw.trim().take(30)
            return if (cleaned.length < 2) "MidoPlayer" else cleaned
        }

        private fun Throwable.findFirestoreException(): FirebaseFirestoreException? =
            generateSequence(this) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
    }
}
