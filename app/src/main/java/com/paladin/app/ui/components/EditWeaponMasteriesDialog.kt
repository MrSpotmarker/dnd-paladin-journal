package com.paladin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paladin.app.model.Item
import com.paladin.app.model.ItemType
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@Composable
fun EditWeaponMasteriesDialog(
    currentMasteries: List<String>,
    inventoryWeapons: List<Item>,
    srdWeapons: List<Item>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var selectedNames by remember(currentMasteries) { mutableStateOf(currentMasteries.toSet()) }

    val availableWeapons = remember(inventoryWeapons, srdWeapons) {
        (inventoryWeapons + srdWeapons)
            .filter { it.type == ItemType.WEAPON }
            .sortedBy { it.mastery == null }
            .distinctBy { it.name.lowercase() }
            .sortedWith(compareBy({ it.mastery == null }, { it.name.lowercase() }))
    }

    val isOverLimit = selectedNames.size > 2

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "⚔️ Waffenmeisterschaften",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaladinGold
                        )
                        Text(
                            text = "Nach jeder Langen Rast austauschbar",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = TextSecondary)
                    }
                }

                // Soft-check box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isOverLimit) HealthRed.copy(alpha = 0.15f)
                            else PaladinGold.copy(alpha = 0.12f)
                        )
                        .border(
                            1.dp,
                            if (isOverLimit) HealthRed else PaladinGold.copy(alpha = 0.5f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isOverLimit) "⚠️ Mehr als 2 Meisterschaften" else "Aktive Meisterschaften:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverLimit) HealthRed else PaladinGold
                            )
                            Text(
                                text = "${selectedNames.size} / 2 gewählt",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverLimit) HealthRed else ProficiencyGreen
                            )
                        }
                        Text(
                            text = "Ein Paladin beherrscht standardmäßig 2 Waffenmeisterschaften.",
                            fontSize = 10.5.sp,
                            color = if (isOverLimit) HealthRed.copy(alpha = 0.9f) else TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = BorderDark)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(availableWeapons, key = { it.name.lowercase() }) { weapon ->
                        val isChecked = selectedNames.any { it.equals(weapon.name, ignoreCase = true) }
                        Surface(
                            color = if (isChecked) SurfaceCardHighlight else DarkNavyBackground.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isChecked) PaladinGold.copy(alpha = 0.6f) else BorderDark.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedNames = if (isChecked) {
                                        selectedNames.filterNot { it.equals(weapon.name, ignoreCase = true) }.toSet()
                                    } else {
                                        selectedNames + weapon.name
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        selectedNames = if (isChecked) {
                                            selectedNames.filterNot { it.equals(weapon.name, ignoreCase = true) }.toSet()
                                        } else {
                                            selectedNames + weapon.name
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = weapon.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isChecked) PaladinGoldBright else TextPrimary
                                        )
                                        weapon.mastery?.let { mastery ->
                                            Surface(
                                                color = PaladinGold.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = mastery.propertyName,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PaladinGold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val desc = weapon.mastery?.description ?: "Keine Mastery-Eigenschaft hinterlegt"
                                    Text(
                                        text = desc,
                                        fontSize = 10.5.sp,
                                        color = TextSecondary,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Abbrechen")
                    }
                    Button(
                        onClick = {
                            onSave(selectedNames.toList())
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaladinGold,
                            contentColor = DarkNavyBackground
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Speichern", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
