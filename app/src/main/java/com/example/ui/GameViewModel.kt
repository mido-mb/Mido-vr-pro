package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppVersionConfig
import com.example.data.GameRepository
import com.example.data.GameRoom
import com.example.data.LeaderboardEntry
import com.example.data.MapPreset
import com.example.data.RoomHitEvent
import com.example.data.RoomPlayerState
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    private val initialGoogleName: String,
    val userEmail: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _updateConfig = MutableStateFlow<AppVersionConfig?>(null)
    val updateConfig: StateFlow<AppVersionConfig?> = _updateConfig.asStateFlow()

    private val _showOptionalUpdate = MutableStateFlow(false)
    val showOptionalUpdate: StateFlow<Boolean> = _showOptionalUpdate.asStateFlow()

    private val _isMandatoryUpdate = MutableStateFlow(false)
    val isMandatoryUpdate: StateFlow<Boolean> = _isMandatoryUpdate.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _updateCheckStatusText = MutableStateFlow<String?>(null)
    val updateCheckStatusText: StateFlow<String?> = _updateCheckStatusText.asStateFlow()

    val isAdminOwner: Boolean
        get() = userEmail.equals("mido11mb@gmail.com", ignoreCase = true)

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = error.findFirestoreError()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Profile observe failed", fsError ?: error)
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "تعذر تحميل الملف الشخصي"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = error.findFirestoreError()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Leaderboard observe failed", fsError ?: error)
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "تعذر تحميل لوحة الصدارة"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> = repository.observeMyRooms(currentUserId)
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = error.findFirestoreError()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Rooms observe failed", fsError ?: error)
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "تعذر تحميل الغرف"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Active multiplayer room session
    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _activeRoom = MutableStateFlow<GameRoom?>(null)
    val activeRoom: StateFlow<GameRoom?> = _activeRoom.asStateFlow()

    private val _peerStates = MutableStateFlow<Map<String, RoomPlayerState>>(emptyMap())
    val peerStates: StateFlow<Map<String, RoomPlayerState>> = _peerStates.asStateFlow()

    private val _incomingHits = MutableStateFlow<List<RoomHitEvent>>(emptyList())
    val incomingHits: StateFlow<List<RoomHitEvent>> = _incomingHits.asStateFlow()

    private var roomJob: Job? = null
    private var hitsJob: Job? = null
    private val peerJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialGoogleName)
            checkForUpdates(silent = true); viewModelScope.launch { while (true) { kotlinx.coroutines.delay(15 * 60 * 1000L); checkForUpdates(silent = true) } }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun dismissOptionalUpdate() {
        _showOptionalUpdate.value = false
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _isCheckingUpdates.value = true
                _updateCheckStatusText.value = "جارٍ التحقق من آخر إصدار..."
            }
            val result = repository.fetchAppVersionConfig()
            _isCheckingUpdates.value = false
            result.onSuccess { cfg ->
                _updateConfig.value = cfg
                if (cfg != null) {
                    val currentCode = BuildConfig.VERSION_CODE.toLong()
                    val mandatoryNow = currentCode < cfg.minRequiredVersionCode ||
                        (cfg.mandatory && currentCode < cfg.latestVersionCode)
                    val optionalNow = !mandatoryNow && currentCode < cfg.latestVersionCode
                    _isMandatoryUpdate.value = mandatoryNow
                    _showOptionalUpdate.value = optionalNow
                    if (mandatoryNow || optionalNow) {
                        _updateCheckStatusText.value = "يتوفر إصدار جديد: v${cfg.latestVersionName}"
                    } else {
                        _updateCheckStatusText.value = "أنت على أحدث إصدار (v${BuildConfig.VERSION_NAME}) ✓"
                        if (!silent) {
                            _statusMessage.value = "أنت تستخدم أحدث إصدار (${BuildConfig.VERSION_NAME})"
                        }
                    }
                } else {
                    _updateCheckStatusText.value = "أنت على أحدث إصدار (v${BuildConfig.VERSION_NAME}) ✓"
                    if (!silent) {
                        _statusMessage.value = "لا توجد تحديثات أحدث حالياً"
                    }
                }
            }.onFailure { err ->
                _updateCheckStatusText.value = "تعذر الاتصال بخادم التحديثات"
                if (!silent) {
                    _statusMessage.value = err.localizedMessage ?: "تعذر التحقق من التحديثات"
                }
            }
        }
    }

    fun publishForcedUpdate(
        versionCode: Long,
        versionName: String,
        changelog: String,
        updateUrl: String,
        mandatory: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val minReq = if (mandatory) versionCode else BuildConfig.VERSION_CODE.toLong()
            val result = repository.publishAppUpdate(
                latestVersionCode = versionCode,
                minRequiredVersionCode = minReq,
                latestVersionName = versionName,
                changelog = changelog,
                updateUrl = updateUrl,
                mandatory = mandatory
            )
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "تم نشر التحديث بنجاح للجميع"; checkForUpdates(silent = true)
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "فشل نشر التحديث"
            }
        }
    }

    fun selectWeapon(weaponId: String) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.updateSelectedWeapon(weaponId, current)
                .onSuccess { _statusMessage.value = "تم تجهيز السلاح بنجاح" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حفظ السلاح" }
        }
    }

    fun saveGunsmith(skin: String, optic: String, barrel: String, laser: String) {
        viewModelScope.launch {
            repository.updateGunsmithLoadout(skin, optic, barrel, laser)
                .onSuccess { _statusMessage.value = "تم حفظ الملحقات والسكن بنجاح" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حفظ التعديل" }
        }
    }

    fun claimMissionBonus(points: Long, missionLabel: String) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.awardBonusPoints(points, current)
                .onSuccess { _statusMessage.value = "مبروك! حصلت على +$points نقطة ($missionLabel)" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "تعذر استلام المكافأة" }
        }
    }

    fun saveSettings(
        displayName: String,
        selectedWeaponId: String,
        invertGyro: Boolean,
        sensitivity: Double,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfileSettings(
                displayName = displayName,
                selectedWeaponId = selectedWeaponId,
                invertGyro = invertGyro,
                sensitivity = sensitivity,
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
                currentProfile = current
            ).onSuccess {
                _statusMessage.value = "تم حفظ الإعدادات بنجاح"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "فشل حفظ الإعدادات"
            }
            _isBusy.value = false
        }
    }

    fun saveBodyPhoto(base64: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateBodyPhoto(base64)
                .onSuccess { _statusMessage.value = "تم حفظ صورة جسمك بنجاح" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حفظ صورة الجسم" }
            _isBusy.value = false
        }
    }

    fun saveFaceRegistration(photoBase64: String, template: String) { viewModelScope.launch { repository.saveFaceRegistration(photoBase64, template).onSuccess { _statusMessage.value = "تم تسجيل وجهك بنجاح" }.onFailure { _statusMessage.value = it.localizedMessage ?: "فشل تسجيل الوجه" } } } fun deleteFaceRegistration() { viewModelScope.launch { repository.deleteFaceRegistration().onSuccess { _statusMessage.value = "تم حذف تسجيل الوجه" }.onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حذف تسجيل الوجه" } } } fun updateFaceTemplateGradually(template: String) { viewModelScope.launch { repository.updateFaceTemplate(template) } } fun saveFacePhoto(base64: String) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateFacePhoto(base64, current)
                .onSuccess { _statusMessage.value = "تم حفظ صورة وجهك بنجاح" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حفظ صورة الوجه" }
            _isBusy.value = false
        }
    }

    fun recordDroneScore(score: Long) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.recordDroneRun(score, current)
        }
    }

    fun recordPvpResult(kills: Long, deaths: Long, won: Boolean) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.recordPvpOutcome(kills, deaths, won, current)
        }
    }

    // -------------------------------------------------------------------------
    // Multiplayer Session Controls
    // -------------------------------------------------------------------------

    fun createMultiplayerRoom(
        mapPreset: MapPreset,
        targetKills: Long,
        maxPlayers: Long,
        onRoomReady: (String) -> Unit
    ) {
        val current = (profileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = initialGoogleName
        )
        viewModelScope.launch {
            _isBusy.value = true
            repository.createRoom(mapPreset, targetKills, maxPlayers, current)
                .onSuccess { code ->
                    attachToRoom(code)
                    onRoomReady(code)
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر إنشاء الغرفة"
                }
            _isBusy.value = false
        }
    }

    fun joinMultiplayerRoom(code: String, onRoomReady: (String) -> Unit) {
        val current = (profileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = initialGoogleName
        )
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoom(code, current)
                .onSuccess { room ->
                    attachToRoom(room.roomCode)
                    onRoomReady(room.roomCode)
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر الدخول للغرفة"
                }
            _isBusy.value = false
        }
    }

    fun attachToRoom(roomCode: String) {
        if (_activeRoomCode.value == roomCode && roomJob?.isActive == true) return
        detachRoomListeners()
        _activeRoomCode.value = roomCode

        roomJob = viewModelScope.launch {
            repository.observeRoom(roomCode)
                .catch { emit(null) }
                .collect { room ->
                    _activeRoom.value = room
                    if (room != null) {
                        syncPeerListeners(roomCode, room.memberUids)
                    }
                }
        }

        hitsJob = viewModelScope.launch {
            repository.observeIncomingHits(roomCode, currentUserId)
                .catch { emit(emptyList()) }
                .collect { hits ->
                    _incomingHits.value = hits
                }
        }
    }

    private fun syncPeerListeners(roomCode: String, memberUids: List<String>) {
        val wanted = memberUids.toSet()
        // Cancel removed peers
        val toRemove = peerJobs.keys - wanted
        toRemove.forEach { uid ->
            peerJobs.remove(uid)?.cancel()
            _peerStates.value = _peerStates.value - uid
        }
        // Start listeners for new peers (including self to mirror lobby nicely)
        wanted.forEach { uid ->
            if (!peerJobs.containsKey(uid)) {
                peerJobs[uid] = viewModelScope.launch {
                    repository.observePeerPlayerState(roomCode, uid)
                        .catch { emit(null) }
                        .collect { state ->
                            if (state != null) {
                                _peerStates.value = _peerStates.value + (uid to state)
                            }
                        }
                }
            }
        }
    }

    fun startActiveMatch() {
        val code = _activeRoomCode.value ?: return
        viewModelScope.launch {
            repository.startRoomMatch(code)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل بدء المباراة" }
        }
    }

    fun leaveActiveRoom() {
        val code = _activeRoomCode.value
        val members = _activeRoom.value?.memberUids.orEmpty()
        detachRoomListeners()
        _activeRoomCode.value = null
        _activeRoom.value = null
        _peerStates.value = emptyMap()
        _incomingHits.value = emptyList()
        if (code != null) {
            viewModelScope.launch {
                repository.leaveRoom(code, members)
            }
        }
    }

    fun syncMyTelemetry(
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
    ) {
        val code = _activeRoomCode.value ?: return
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.upsertMyPlayerState(
                roomCode = code,
                profile = current,
                hp = hp,
                alive = alive,
                healingActive = healingActive,
                healEndsAtEpochMs = healEndsAtEpochMs,
                yawDeg = yawDeg,
                pitchDeg = pitchDeg,
                kills = kills,
                deaths = deaths,
                score = score,
                shieldActive = shieldActive,
                quickEmote = quickEmote,
                emoteAtEpochMs = emoteAtEpochMs
            )
        }
    }

    fun firePvpHit(targetUid: String, weaponId: String, isHeadshot: Boolean, damage: Long) {
        val code = _activeRoomCode.value ?: return
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendHitEvent(
                roomCode = code,
                targetUid = targetUid,
                attackerName = current.displayName,
                weaponId = weaponId,
                hitZone = if (isHeadshot) "HEAD" else "BODY",
                damage = damage
            )
        }
    }

    fun fireFlashbang(targetUid: String, weaponId: String) {
        val code = _activeRoomCode.value ?: return
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendHitEvent(
                roomCode = code,
                targetUid = targetUid,
                attackerName = current.displayName,
                weaponId = weaponId,
                hitZone = "FLASH",
                damage = 0L
            )
        }
    }

    fun consumeHit(hitId: String) {
        val code = _activeRoomCode.value ?: return
        viewModelScope.launch {
            repository.deleteHitEvent(code, hitId)
        }
    }

    fun finishActiveMatch(winnerUid: String, winnerName: String) {
        val code = _activeRoomCode.value ?: return
        viewModelScope.launch {
            repository.finishRoomMatch(code, winnerUid, winnerName)
        }
    }

    private fun detachRoomListeners() {
        roomJob?.cancel()
        hitsJob?.cancel()
        peerJobs.values.forEach { it.cancel() }
        peerJobs.clear()
    }

    override fun onCleared() {
        super.onCleared()
        detachRoomListeners()
    }

    private fun Throwable.findFirestoreError(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "GameViewModel"
    }
}
