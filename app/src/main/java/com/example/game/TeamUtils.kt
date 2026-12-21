package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.GameRoom
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan

enum class TeamSide(val arabicLabel: String, val color: Color) {
    ALPHA("أزرق", ElectricCyan),
    BRAVO("أحمر", CrimsonAlert)
}

object TeamUtils {
    /**
     * Enables deterministic 2v2 team mode whenever a room holds 3+ players
     * (so every client sees identical teams without altering Firestore rules).
     */
    fun isTeamMode(room: GameRoom): Boolean =
        room.maxPlayers >= 4L && room.memberUids.size >= 3

    fun teamForMember(room: GameRoom, uid: String): TeamSide {
        val idx = room.memberUids.indexOf(uid)
        return if (idx >= 0 && idx % 2 == 1) TeamSide.BRAVO else TeamSide.ALPHA
    }

    fun isTeammate(room: GameRoom, myUid: String, otherUid: String): Boolean {
        if (!isTeamMode(room) || myUid == otherUid) return false
        return teamForMember(room, myUid) == teamForMember(room, otherUid)
    }
}
