package com.paladin.app.ui.components.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paladin.app.data.ItemImageManager
import com.paladin.app.model.Item
import com.paladin.app.model.ItemType
import com.paladin.app.ui.components.ItemImagesEditor
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun AddItemDialog(
    srdItems: List<Item>,
    currentInventory: List<Item>,
    onDismiss: () -> Unit,
    onAdd: (Item) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var customName by remember { mutableStateOf("") }
    var customType by remember { mutableStateOf(ItemType.CONSUMABLE) }
    var customDesc by remember { mutableStateOf("") }
    var customWeight by remember { mutableStateOf("0.5") }
    var customQuantity by remember { mutableStateOf("1") }
    var customImagePaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var isCustomAdded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun cleanupCustomImages() {
        if (!isCustomAdded) {
            customImagePaths.forEach { ItemImageManager.deleteImageLocally(it) }
        }
    }

    AlertDialog(
        onDismissRequest = {
            cleanupCustomImages()
            onDismiss()
        },
        title = {
            Text(text = "Gegenstand hinzufügen", color = PaladinGold, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = SurfaceCard,
                    contentColor = PaladinGold
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Standard-Katalog", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Eigener Gegenstand", fontSize = 12.sp) }
                    )
                }

                if (selectedTab == 0) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(srdItems, key = { it.id }) { item ->
                            val countInInventory = currentInventory.firstOrNull { it.name.equals(item.name, ignoreCase = true) }?.quantity ?: 0
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = SurfaceCardHighlight,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(item.name, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                        Text("${item.type.icon} ${item.type.name} • ${item.weightLbs} lbs", color = TextSecondary, fontSize = 11.sp)
                                    }

                                    Button(
                                        onClick = { onAdd(item.copy(id = UUID.randomUUID().toString())) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (countInInventory > 0) ProficiencyGreen.copy(alpha = 0.2f) else PaladinGold,
                                            contentColor = if (countInInventory > 0) ProficiencyGreen else DarkNavyBackground
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        border = if (countInInventory > 0) BorderStroke(1.dp, ProficiencyGreen) else null,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(
                                            text = if (countInInventory > 0) "✓ Added (${countInInventory}x) +" else "+ Hinzufügen",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Name") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Category selection
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Kategorie", fontSize = 11.sp, color = TextSecondary)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    ItemType.POTION to "🧪 Zaubertrank",
                                    ItemType.CONSUMABLE to "🌿 Pflanze / Zutat",
                                    ItemType.GEAR to "🎒 Ausrüstung",
                                    ItemType.WEAPON to "⚔️ Waffe",
                                    ItemType.ARMOR to "🛡️ Rüstung",
                                    ItemType.MAGIC_ITEM to "💍 Magisch"
                                ).forEach { (type, label) ->
                                    FilterChip(
                                        selected = customType == type,
                                        onClick = { customType = type },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PaladinGold,
                                            selectedLabelColor = DarkNavyBackground,
                                            containerColor = SurfaceCardHighlight,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customQuantity,
                                onValueChange = { if (it.isEmpty() || it.matches(Regex("""^\d*$"""))) customQuantity = it },
                                label = { Text("Anzahl") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customWeight,
                                onValueChange = { customWeight = it },
                                label = { Text("Gewicht/Stk (lbs)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = customDesc,
                            onValueChange = { customDesc = it },
                            label = { Text("Beschreibung / Effekte") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        ItemImagesEditor(
                            imagePaths = customImagePaths,
                            onImagePathsChange = { customImagePaths = it },
                            itemName = customName,
                            itemType = customType
                        )

                        Button(
                            onClick = {
                                if (customName.isNotBlank() && !isCustomAdded) {
                                    onAdd(
                                        Item(
                                            id = UUID.randomUUID().toString(),
                                            name = customName.trim(),
                                            type = customType,
                                            description = customDesc.trim(),
                                            weightLbs = customWeight.toDoubleOrNull() ?: 1.0,
                                            quantity = customQuantity.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                            imagePaths = customImagePaths
                                        )
                                    )
                                    isCustomAdded = true
                                    coroutineScope.launch {
                                        delay(600L.milliseconds)
                                        onDismiss()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isCustomAdded && customName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCustomAdded) ProficiencyGreen else PaladinGold,
                                contentColor = if (isCustomAdded) Color.White else DarkNavyBackground
                            )
                        ) {
                            Text(if (isCustomAdded) "✓ Added" else "Gegenstand erstellen", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = {
                cleanupCustomImages()
                onDismiss()
            }) { Text("Schließen", color = TextSecondary) }
        }
    )
}
