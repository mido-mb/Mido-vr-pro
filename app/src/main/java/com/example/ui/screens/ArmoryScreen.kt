package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.WeaponBarrel
import com.example.game.GunsmithLoadout
import com.example.game.WeaponLaser
import com.example.game.WeaponOptic
import com.example.game.WeaponArsenal
import com.example.game.WeaponSkin
import com.example.game.WeaponSpec
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArmoryScreen(
    equippedWeaponId: String,
    currentLoadout: GunsmithLoadout,
    playerTotalPoints: Long,
    onEquipWeapon: (String) -> Unit,
    onSaveGunsmith: (GunsmithLoadout) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedId by remember(equippedWeaponId) { mutableStateOf(equippedWeaponId) }
    var activeTab by remember { mutableStateOf("weapons") }
    var customizationSaved by remember { mutableStateOf(false) }
    val inspected = WeaponArsenal.byId(inspectedId)
    var draftLoadout by remember(currentLoadout, inspectedId) { mutableStateOf(currentLoadout) }

    LaunchedEffect(draftLoadout, inspectedId) {
        customizationSaved = false
    }

    fun isUnlocked(weapon: WeaponSpec): Boolean =
        playerTotalPoints >= weapon.unlockPoints.toLong()

    // Double-tap a weapon to equip it straight away.
    fun equipWeapon(weapon: WeaponSpec) {
        inspectedId = weapon.id
        if (isUnlocked(weapon)) {
            onEquipWeapon(weapon.id)
        }
    }

    // Save the customization for the inspected weapon and equip it.
    fun saveCustomization() {
        onSaveGunsmith(draftLoadout)
        if (isUnlocked(inspected)) {
            onEquipWeapon(inspected.id)
        }
        customizationSaved = true
    }

    Row(modifier = modifier.fillMaxSize().background(VoidNavy).padding(20.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Text("الأسلحة", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text("اختر سلاحك. انقر مرتين على أي سلاح لتجهيزه فورًا.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = activeTab == "weapons",
                    onClick = { activeTab = "weapons" },
                    label = { Text("الأسلحة") },
                    modifier = Modifier.testTag("armory_tab_weapons")
                )
                FilterChip(
                    selected = activeTab == "gunsmith",
                    onClick = { activeTab = "gunsmith" },
                    label = { Text("ورشة التعديل") },
                    leadingIcon = { Icon(Icons.Default.Build, contentDescription = null) },
                    modifier = Modifier.testTag("armory_tab_gunsmith")
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (activeTab == "weapons") {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(WeaponArsenal.all, key = { it.id }) { weapon ->
                        WeaponListItem(
                            weapon = weapon,
                            isEquipped = weapon.id == equippedWeaponId,
                            isInspected = weapon.id == inspectedId,
                            isUnlocked = isUnlocked(weapon),
                            onClick = { inspectedId = weapon.id },
                            onDoubleClick = { equipWeapon(weapon) }
                        )
                    }
                }
            } else {
                GunsmithPanel(
                    loadout = draftLoadout,
                    playerTotalPoints = playerTotalPoints,
                    onLoadoutChange = { draftLoadout = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        Column(
            modifier = Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(TacticalSurface, RoundedCornerShape(20.dp))
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = { equipWeapon(inspected) }
                    )
                    .testTag("armory_weapon_preview"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(inspected.name, style = MaterialTheme.typography.headlineMedium, color = inspected.accentColor, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(inspected.category.arabicLabel + " • " + inspected.fireMode.arabicLabel, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("انقر مرتين على السلاح لتجهيزه", color = ElectricCyan, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(inspected.arabicName, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(inspected.name + " • " + inspected.category.arabicLabel, color = ElectricCyan, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(16.dp))
            StatRow("الضرر", inspected.damage)
            StatRow("الدقة", inspected.accuracyStat)
            StatRow("الحركة", inspected.mobilityStat)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "المخزن: " + inspected.magazineSize + " • إعادة التلقيم: " + inspected.reloadTimeMs + "ms",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
            if (!isUnlocked(inspected)) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "يُفتح عند " + inspected.unlockPoints + " نقطة",
                    color = CrimsonAlert,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { equipWeapon(inspected) },
                enabled = inspected.id != equippedWeaponId && isUnlocked(inspected),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("equip_weapon_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color.Black,
                    disabledContainerColor = Color(0xFF1E3A3A),
                    disabledContentColor = ElectricCyan
                )
            ) {
                Text(
                    when {
                        inspected.id == equippedWeaponId -> "✓ مجهّز حاليًا"
                        !isUnlocked(inspected) -> "🔒 مقفل"
                        else -> "تجهيز السلاح"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            // Save customization, below the equip button, always visible.
            Button(
                onClick = { saveCustomization() },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_customization_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (customizationSaved) Color(0xFF00E676) else TacticalSurface,
                    contentColor = if (customizationSaved) Color.Black else Color.White
                ),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))
            ) {
                Text(
                    if (customizationSaved) "✓ تم حفظ التخصيص" else "💾 حفظ التخصيص",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (customizationSaved) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "تم حفظ تخصيصك وتجهيز السلاح.",
                    color = ElectricCyan,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeaponListItem(
    weapon: WeaponSpec,
    isEquipped: Boolean,
    isInspected: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onDoubleClick = onDoubleClick)
            .testTag("weapon_item_" + weapon.id),
        shape = RoundedCornerShape(16.dp),
        color = if (isInspected) Color(0xFF12303A) else TacticalSurface,
        border = BorderStroke(
            1.dp,
            when {
                isEquipped -> ElectricCyan
                isInspected -> ElectricCyan.copy(alpha = 0.55f)
                else -> Color.White.copy(alpha = 0.10f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(weapon.arabicName, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    weapon.name + " • " + weapon.category.arabicLabel,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                if (!isUnlocked) {
                    Text(
                        "يُفتح عند " + weapon.unlockPoints + " نقطة",
                        color = CrimsonAlert,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (!isEquipped) {
                    Text(
                        "انقر مرتين للتجهيز",
                        color = ElectricCyan.copy(alpha = 0.80f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (isEquipped) {
                Icon(Icons.Default.CheckCircle, contentDescription = "مجهّز", tint = ElectricCyan)
            } else if (!isUnlocked) {
                Icon(Icons.Default.Lock, contentDescription = "مقفل", tint = TextSecondary)
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(110.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0, 100) / 100f },
            modifier = Modifier.weight(1f).height(8.dp),
            color = ElectricCyan,
            trackColor = Color.White.copy(alpha = 0.12f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(value.toString(), color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GunsmithPanel(
    loadout: GunsmithLoadout,
    playerTotalPoints: Long,
    onLoadoutChange: (GunsmithLoadout) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            AttachmentSection("المظهر") {
                items(WeaponSkin.values().toList(), key = { it.name }) { skin ->
                    val unlocked = playerTotalPoints >= skin.requiredPoints
                    FilterChip(
                        selected = loadout.skin == skin,
                        enabled = unlocked,
                        onClick = { onLoadoutChange(loadout.copy(skin = skin)) },
                        label = { Text(if (unlocked) skin.arabicLabel else skin.arabicLabel + " 🔒" + skin.requiredPoints) },
                        modifier = Modifier.testTag("skin_" + skin.name)
                    )
                }
            }
        }
        item {
            AttachmentSection("المنظار") {
                items(WeaponOptic.values().toList(), key = { it.name }) { optic ->
                    FilterChip(
                        selected = loadout.optic == optic,
                        onClick = { onLoadoutChange(loadout.copy(optic = optic)) },
                        label = { Text(optic.arabicLabel) },
                        modifier = Modifier.testTag("optic_" + optic.name)
                    )
                }
            }
        }
        item {
            AttachmentSection("السبطانة") {
                items(WeaponBarrel.values().toList(), key = { it.name }) { barrel ->
                    FilterChip(
                        selected = loadout.barrel == barrel,
                        onClick = { onLoadoutChange(loadout.copy(barrel = barrel)) },
                        label = { Text(barrel.arabicLabel) },
                        modifier = Modifier.testTag("barrel_" + barrel.name)
                    )
                }
            }
        }
        item {
            AttachmentSection("الليزر") {
                items(WeaponLaser.values().toList(), key = { it.name }) { laser ->
                    FilterChip(
                        selected = loadout.laser == laser,
                        onClick = { onLoadoutChange(loadout.copy(laser = laser)) },
                        label = { Text(laser.arabicLabel) },
                        modifier = Modifier.testTag("laser_" + laser.name)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentSection(
    title: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Column {
        Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}
