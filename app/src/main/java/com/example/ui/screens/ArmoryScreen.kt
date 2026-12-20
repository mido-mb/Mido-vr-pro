package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.GunsmithLoadout
import com.example.game.WeaponArsenal
import com.example.game.WeaponBarrel
import com.example.game.WeaponCategory
import com.example.game.WeaponLaser
import com.example.game.WeaponOptic
import com.example.game.WeaponSkin
import com.example.ui.components.WeaponSilhouettePreview
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun ArmoryScreen(
    equippedWeaponId: String,
    currentLoadout: GunsmithLoadout,
    playerTotalPoints: Long,
    onEquipWeapon: (String) -> Unit,
    onSaveGunsmith: (GunsmithLoadout) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<WeaponCategory?>(null) }
    var inspectedId by remember(equippedWeaponId) { mutableStateOf(equippedWeaponId) }
    var showGunsmithTab by remember { mutableStateOf(false) }; var savedWeaponId by remember { mutableStateOf<String?>(null) }

    var draftSkin by remember(currentLoadout.skin) { mutableStateOf(currentLoadout.skin) }
    var draftOptic by remember(currentLoadout.optic) { mutableStateOf(currentLoadout.optic) }
    var draftBarrel by remember(currentLoadout.barrel) { mutableStateOf(currentLoadout.barrel) }
    var draftLaser by remember(currentLoadout.laser) { mutableStateOf(currentLoadout.laser) }

    val draftLoadout = remember(draftSkin, draftOptic, draftBarrel, draftLaser) {
        GunsmithLoadout(draftSkin, draftOptic, draftBarrel, draftLaser)
    }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == null) WeaponArsenal.all
        else WeaponArsenal.all.filter { it.category == selectedCategory }
    }
    val inspectedBase = remember(inspectedId) { WeaponArsenal.byId(inspectedId) }
    val inspected = remember(inspectedBase, draftLoadout) { draftLoadout.applyTo(inspectedBase) }
    val isEquipped = inspectedBase.id == equippedWeaponId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("الترسانة والتعديل", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                FilterChip(
                    selected = !showGunsmithTab,
                    onClick = { showGunsmithTab = false },
                    label = { Text("الأسلحة (${WeaponArsenal.all.size})") }
                )
                FilterChip(
                    selected = showGunsmithTab,
                    onClick = { showGunsmithTab = true },
                    label = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Build, null, modifier = Modifier.height(14.dp))
                            Text("السكنات والملحقات")
                        }
                    }
                )
            }
            if (!showGunsmithTab) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("الكل") }
                        )
                    }
                    items(WeaponCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.arabicLabel) }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Panel: Weapons list OR Gunsmith Attachment selectors
            if (!showGunsmithTab) {
                LazyColumn(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { weapon ->
                        val selected = weapon.id == inspectedBase.id
                        val equipped = weapon.id == equippedWeaponId
                        Surface(
                            color = if (selected) weapon.accentColor.copy(alpha = 0.16f) else TacticalSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) weapon.accentColor else Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { inspectedId = weapon.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(weapon.arabicName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${weapon.name} • ${weapon.fireMode.arabicLabel}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (equipped) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Equipped", tint = EmeraldHeal)
                                } else {
                                    Text("DMG ${weapon.damage}", style = MaterialTheme.typography.labelMedium, color = weapon.accentColor)
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("السكنات (حسب نقاطك: $playerTotalPoints)", style = MaterialTheme.typography.titleMedium, color = GoldRank)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WeaponSkin.entries) { skin ->
                            val unlocked = playerTotalPoints >= skin.requiredPoints
                            FilterChip(
                                selected = draftSkin == skin,
                                onClick = { if (unlocked) draftSkin = skin },
                                enabled = unlocked,
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (!unlocked) Icon(Icons.Default.Lock, null, modifier = Modifier.height(14.dp))
                                        Text(if (unlocked) skin.arabicLabel else "${skin.arabicLabel} (${skin.requiredPoints})")
                                    }
                                }
                            )
                        }
                    }

                    Text("المنظار (Optic)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WeaponOptic.entries) { optic ->
                            FilterChip(
                                selected = draftOptic == optic,
                                onClick = { draftOptic = optic },
                                label = { Text(optic.arabicLabel) }
                            )
                        }
                    }

                    Text("السبطانة / الكاتم (Barrel)", style = MaterialTheme.typography.titleMedium, color = EmeraldHeal)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WeaponBarrel.entries) { barrel ->
                            FilterChip(
                                selected = draftBarrel == barrel,
                                onClick = { draftBarrel = barrel },
                                label = { Text(barrel.arabicLabel) }
                            )
                        }
                    }

                    Text("ليزر التصويب (Laser Sight)", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFB020))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WeaponLaser.entries) { laser ->
                            FilterChip(
                                selected = draftLaser == laser,
                                onClick = { draftLaser = laser },
                                label = { Text(laser.arabicLabel) }
                            )
                        }
                    }
                }
            }

            // Right: Live Preview + Stats + Action
            Surface(
                color = TacticalSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, inspected.accentColor.copy(alpha = 0.55f)),
                modifier = Modifier.weight(1.25f).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                "${inspected.category.arabicLabel} • ${draftSkin.arabicLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = inspected.accentColor
                            )
                            Text(inspected.arabicName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(
                                "${draftOptic.arabicLabel} | ${draftBarrel.arabicLabel} | ${draftLaser.arabicLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            color = inspected.accentColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, inspected.accentColor)
                        ) {
                            Text(
                                "${inspected.magazineSize} طلقة • ${inspected.fireMode.arabicLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = inspected.accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(VoidNavy.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        WeaponSilhouettePreview(
                            weapon = inspected,
                            loadout = draftLoadout,
                            modifier = Modifier.fillMaxWidth(0.86f).height(86.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBarRow("الضرر", (inspected.damage * inspected.pellets).coerceAtMost(100), inspected.accentColor)
                        StatBarRow("الدقة", inspected.accuracyStat, ElectricCyan)
                        StatBarRow("سرعة الإطلاق", ((1200L - inspected.fireRateMs).coerceIn(100L, 1100L) / 11f).toInt(), EmeraldHeal)
                        StatBarRow("التقريب ADS", ((inspected.adsZoom / 3.0f) * 100).toInt().coerceIn(20, 100), GoldRank)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (showGunsmithTab) {
                            Button(
                                onClick = { onSaveGunsmith(draftLoadout) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldRank, contentColor = VoidNavy),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_gunsmith_button")
                            ) {
                                Text("حفظ السكن والملحقات", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onEquipWeapon(inspectedBase.id) },
                                enabled = !isEquipped,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isEquipped) EmeraldHeal else inspected.accentColor,
                                    contentColor = VoidNavy
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("equip_weapon_button")
                            ) {
                                Text(
                                    if (isEquipped) "مجهّز حالياً ✓" else "تجهيز هذا السلاح", fontWeight = FontWeight.Bold) }; Button(onClick = { onEquipWeapon(inspectedBase.id); onSaveGunsmith(draftLoadout); savedWeaponId = inspectedBase.id }, colors = ButtonDefaults.buttonColors(containerColor = GoldRank, contentColor = VoidNavy), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp).testTag("save_weapon_button")) { Text(if (savedWeaponId == inspectedBase.id) "تم الحفظ ✓" else "💾 حفظ الاختيار", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBarRow(label: String, percent: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.width(92.dp))
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = VoidNavy,
            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp))
        )
        Text("$percent", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.width(34.dp))
    }
}
