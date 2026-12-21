package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ImageUtils
import com.example.data.LeaderboardEntry
import com.example.data.RankTier
import com.example.data.UiState
import com.example.ui.components.RankBadge
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldRank
import com.example.ui.theme.SilverRank
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.data.hideFaceInBodyPhoto
import com.example.data.bodySignature

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0: Total Points, 1: Drone High Score, 2: PvP Kills

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.EmojiEvents, null, tint = GoldRank, modifier = Modifier.size(28.dp))
                Text("لوحة الصدارة العالمية", style = MaterialTheme.typography.headlineMedium, color = GoldRank)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterTab == 0, onClick = { filterTab = 0 }, label = { Text("النقاط") })
                FilterChip(selected = filterTab == 1, onClick = { filterTab = 1 }, label = { Text("الدرونات") })
                FilterChip(selected = filterTab == 2, onClick = { filterTab = 2 }, label = { Text("إقصاءات PvP") })
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(leaderboardState.message, color = CrimsonAlert)
                }
            }
            is UiState.Success -> {
                val sorted = remember(leaderboardState.data, filterTab) {
                    when (filterTab) {
                        1 -> leaderboardState.data.sortedByDescending { it.droneHighScore }
                        2 -> leaderboardState.data.sortedByDescending { it.pvpKills }
                        else -> leaderboardState.data.sortedByDescending { it.totalPoints }
                    }
                }

                if (sorted.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EmojiEvents, null, tint = TextSecondary, modifier = Modifier.size(48.dp))
                            Text("كن أول متصدر في MIDO VR!", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Left Podium (Top 3)
                        Column(
                            modifier = Modifier.weight(0.8f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            sorted.take(3).forEachIndexed { idx, entry ->
                                val podiumColor = when (idx) {
                                    0 -> GoldRank
                                    1 -> SilverRank
                                    else -> BronzeRank
                                }
                                PodiumCard(
                                    rank = idx + 1,
                                    entry = entry,
                                    metricValue = metricFor(entry, filterTab),
                                    color = podiumColor
                                )
                            }
                        }

                        // Right Ranked List
                        LazyColumn(
                            modifier = Modifier.weight(1.2f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(sorted, key = { _, e -> e.userId }) { idx, entry ->
                                val isMe = entry.userId == currentUserId
                                val tier = RankTier.safeValueOf(entry.rankTier)
                                Surface(
                                    color = if (isMe) ElectricCyan.copy(alpha = 0.16f) else TacticalSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (isMe) ElectricCyan else Color.Transparent)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                "#${idx + 1}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (idx == 0) GoldRank else ElectricCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                            AvatarCircle("", 34.dp, ElectricCyan)
                                            Column {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (isMe) "${entry.displayName} (أنت)" else entry.displayName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = Color.White
                                                    )
                                                    RankBadge(tier = tier, compact = true)
                                                }
                                                Text(
                                                    text = "فوز: ${entry.pvpWins} • إقصاءات: ${entry.pvpKills}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                        Text(
                                            metricFor(entry, filterTab),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GoldRank,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun metricFor(entry: LeaderboardEntry, tab: Int): String = when (tab) {
    1 -> "${entry.droneHighScore} درون"
    2 -> "${entry.pvpKills} إقصاء"
    else -> "${entry.totalPoints} نقطة"
}

@Composable
private fun PodiumCard(rank: Int, entry: LeaderboardEntry, metricValue: String, color: Color) {
    Surface(
        color = TacticalSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, color.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = color, shape = CircleShape, modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("$rank", color = VoidNavy, fontWeight = FontWeight.Bold)
                }
            }
            AvatarCircle("", 42.dp, color)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(entry.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RankBadge(tier = RankTier.safeValueOf(entry.rankTier), compact = true)
                    Text(metricValue, style = MaterialTheme.typography.labelMedium, color = color)
                }
            }
        }
    }
}

@Composable
private fun AvatarCircle(base64: String, sizeDp: androidx.compose.ui.unit.Dp, borderColor: Color) {
    val bmp = remember(base64) { ImageUtils.decodeBase64ToImageBitmap(base64) }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(VoidNavy)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Default.Person, null, tint = borderColor, modifier = Modifier.size(sizeDp * 0.55f))
        }
    }
}
