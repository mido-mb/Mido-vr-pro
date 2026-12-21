package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RankTier
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldRank
import com.example.ui.theme.LegendViolet
import com.example.ui.theme.SilverRank
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

fun RankTier.accentColor(): Color = when (this) {
    RankTier.BRONZE -> BronzeRank
    RankTier.SILVER -> SilverRank
    RankTier.GOLD -> GoldRank
    RankTier.PLATINUM -> Color(0xFF67E8F9)
    RankTier.DIAMOND -> ElectricCyan
    RankTier.LEGEND -> LegendViolet
}

fun RankTier.badgeIcon(): ImageVector = when (this) {
    RankTier.BRONZE -> Icons.Default.Shield
    RankTier.SILVER -> Icons.Default.MilitaryTech
    RankTier.GOLD -> Icons.Default.Star
    RankTier.PLATINUM -> Icons.Default.WorkspacePremium
    RankTier.DIAMOND -> Icons.Default.Diamond
    RankTier.LEGEND -> Icons.Default.WorkspacePremium
}

fun RankTier.nextTier(): RankTier? {
    val idx = ordinal
    return RankTier.entries.getOrNull(idx + 1)
}

@Composable
fun RankBadge(
    tier: RankTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = tier.accentColor()
    Surface(
        color = accent.copy(alpha = 0.18f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.78f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = tier.badgeIcon(),
                contentDescription = tier.arabicLabel,
                tint = accent,
                modifier = Modifier.size(if (compact) 12.dp else 15.dp)
            )
            Text(
                text = tier.arabicLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun RankProgressStrip(
    totalPoints: Long,
    modifier: Modifier = Modifier
) {
    val current = RankTier.fromPoints(totalPoints)
    val next = current.nextTier()
    val accent = current.accentColor()
    val progress = if (next == null) {
        1f
    } else {
        val span = (next.minPoints - current.minPoints).coerceAtLeast(1)
        ((totalPoints - current.minPoints).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (next != null) "التقدم نحو ${next.arabicLabel}" else "أعلى رتبة!",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = if (next != null) "${(next.minPoints - totalPoints).coerceAtLeast(0)} نقطة متبقية" else "$totalPoints نقطة",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = VoidNavy,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}
