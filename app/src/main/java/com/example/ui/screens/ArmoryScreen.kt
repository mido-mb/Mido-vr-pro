package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.data.AttachmentCatalog
import com.example.data.AttachmentSlot
import com.example.data.GunsmithLoadout
import com.example.data.WeaponCatalog
import com.example.data.WeaponDefinition
import com.example.ui.components.WeaponPreview
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArmoryScreen(
    equippedWeaponId: String,
    loadout: GunsmithLoadout,
    totalKills: Int,
    onEquipWeapon: (String) -> Unit,
    onSaveGunsmith: (GunsmithLoadout) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedId by remember(equippedWeaponId) { mutableStateOf(equippedWeaponId) }
    var activeTab by remember { mutableStateOf("weapons") }
    var savedWeaponId by remember { mutableStateOf<String?>(null) }
    var customizationSaved by remember { mutableStateOf(false) }
    val inspected = WeaponCatalog.byId(inspectedId)
    var draftLoadout by remember(loadout, inspectedId) { mutableStateOf(loadout) }

    LaunchedEffect(draftLoadout, inspectedId) {
        customizationSaved = false
    }

    // Double-tap a weapon to equip it straight away.
    fun equipWeapon(weapon: WeaponDefinition) {
        inspectedId = weapon.id
        savedWeaponId = null
        onEquipWeapon(weapon.id)
    }

    // Save the customization (attachments) for the inspected weapon and equip it.
    fun saveCustomization() {
        onSaveGunsmith(draftLoadout)
        onEquipWeapon(inspected.id)
        savedWeaponId = inspected.id
        customizationSaved = true
    }

    Row(modifier = modifier.fillMaxSize().background(VoidNavy).padding(20.dp)) {
        // Left panel: weapon list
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
                    items(WeaponCatalog.weapons, key = { it.id }) { weapon ->
                        WeaponListItem(
                            weapon = weapon,
                            isEquipped = weapon.id == equippedWeaponId,
                            isInspected = weapon.id == inspectedId,
                            totalKills = totalKills,
                            onClick = {
                                inspectedId = weapon.id
                                savedWeaponId = null
                            },
                            onDoubleClick = { equipWeapon(weapon) }
                        )
                    }
                }
            } else {
                GunsmithPanel(
                    loadout = draftLoadout,
                    totalKills = totalKills,
                    onLoadoutChange = { draftLoadout = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Right panel: inspect + equip, save customization below
        Column(
            modifier = Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(TacticalSurface, RoundedCornerShape(20.dp))
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = { equipWeapon(inspected) }
                    )
                    .testTag("armory_weapon_preview"),
                contentAlignment = Alignment.Center
            ) {
                WeaponPreview(
                    weaponId = inspected.id,
                    loadout = draftLoadout,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(inspected.nameAr, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(inspected.nameEn + " • " + inspected.categoryAr, color = ElectricCyan, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "انقر مرتين على السلاح لتجهيزه",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(16.dp))
            StatRow("الضرر", inspected.damage)
            StatRow("معدل الإطلاق", inspected.fireRate)
            StatRow("الدقة", inspected.accuracy)
            StatRow("المدى", inspected.range)
            StatRow("التحكم", inspected.control)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                inspected.descriptionAr,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { equipWeapon(inspected) },
                enabled = inspected.id != equippedWeaponId,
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
                    if (inspected.id == equippedWeaponId) "✓ مجهّز حاليًا" else "تجهيز السلاح",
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
            if (savedWeaponId == inspected.id) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "تم حفظ اختيارك وتجهيز السلاح.",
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
    weapon: WeaponDefinition,
    isEquipped: Boolean,
    isInspected: Boolean,
    totalKills: Int,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit
) {
    val unlocked = totalKills >= weapon.unlockKills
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
            Text(weapon.icon, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(weapon.nameAr, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    weapon.nameEn + " • " + weapon.categoryAr,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                if (!unlocked) {
                    Text(
                        "يُفتح عند " + weapon.unlockKills + " قتلة",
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
            } else if (!unlocked) {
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
            progress = { value / 100f },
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
    totalKills: Int,
    onLoadoutChange: (GunsmithLoadout) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        items(AttachmentSlot.values().toList(), key = { it.name }) { slot ->
            Column {
                Text(slot.labelAr, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AttachmentCatalog.forSlot(slot), key = { it.id }) { attachment ->
                        val unlocked = totalKills >= attachment.unlockKills
                        FilterChip(
                            selected = loadout.selectedFor(slot) == attachment.id,
                            enabled = unlocked,
                            onClick = { onLoadoutChange(loadout.withSelection(slot, attachment.id)) },
                            label = {
                                Text(
                                    if (unlocked) attachment.nameAr
                                    else attachment.nameAr + " 🔒" + attachment.unlockKills
                                )
                            },
                            modifier = Modifier.testTag("attachment_" + attachment.id)
                        )
                    }
                }
            }
        }
    }
}
