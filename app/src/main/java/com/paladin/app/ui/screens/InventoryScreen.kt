package com.paladin.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paladin.app.data.online.OnlineSearchCategory
import com.paladin.app.model.DetailItem
import com.paladin.app.model.ItemType
import com.paladin.app.ui.CharacterViewModel
import com.paladin.app.ui.components.EditMoneyDialog
import com.paladin.app.ui.components.FullscreenImageDialog
import com.paladin.app.ui.components.OnlineSearchDialog
import com.paladin.app.ui.components.SearchFilterDialog
import com.paladin.app.ui.components.inventory.AddItemDialog
import com.paladin.app.ui.components.inventory.InventoryItemRow
import com.paladin.app.ui.theme.BorderBrass
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.ChaunteaGreen
import com.paladin.app.ui.theme.ChaunteaGreenBright
import com.paladin.app.ui.theme.ChaunteaGreenContainer
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.OcherWarm
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.SpellSlotPurple
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.io.File

enum class InventoryCategoryFilter(val label: String, val icon: String) {
    ALL("Alle", "📦"),
    WEAPONS("Waffen", "⚔️"),
    ARMOR("Rüstung", "🛡️"),
    CONSUMABLES("Tränke & Pflanzen", "🧪"),
    MAGIC_ITEMS("Magisch", "💍"),
    GEAR("Ausrüstung", "🎒")
}

@Composable
fun InventoryScreen(
    viewModel: CharacterViewModel,
    modifier: Modifier = Modifier
) {
    val character by viewModel.character.collectAsState()
    val stats by viewModel.calculatedStats.collectAsState()
    val srdItems by viewModel.srdItems.collectAsState()

    var showAddItemDialog by remember { mutableStateOf(false) }
    var showOnlineSearchDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showEditMoneyDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(InventoryCategoryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFullscreenImage by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromId = from.key as? String ?: return@rememberReorderableLazyListState
        val toId = to.key as? String ?: return@rememberReorderableLazyListState
        viewModel.moveInventoryItem(fromId, toId)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val filteredItems = remember(character.inventory, selectedFilter, searchQuery) {
        val byCategory = when (selectedFilter) {
            InventoryCategoryFilter.ALL -> character.inventory
            InventoryCategoryFilter.WEAPONS -> character.inventory.filter { it.type == ItemType.WEAPON }
            InventoryCategoryFilter.ARMOR -> character.inventory.filter { it.type == ItemType.ARMOR || it.type == ItemType.SHIELD }
            InventoryCategoryFilter.CONSUMABLES -> character.inventory.filter { it.type.isConsumableOrPotion }
            InventoryCategoryFilter.MAGIC_ITEMS -> character.inventory.filter { it.type == ItemType.MAGIC_ITEM }
            InventoryCategoryFilter.GEAR -> character.inventory.filter { it.type == ItemType.GEAR }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) byCategory
        else byCategory.filter {
            it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Title and Actions
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Inventar & Ausrüstung",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PaladinGold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { showSearchDialog = true },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (searchQuery.isNotBlank()) PaladinGold.copy(alpha = 0.22f)
                                else SurfaceCardHighlight.copy(alpha = 0.8f)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Inventar durchsuchen",
                            tint = if (searchQuery.isNotBlank()) PaladinGold else TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    FilledTonalButton(
                        onClick = { showOnlineSearchDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ChaunteaGreenContainer,
                            contentColor = ChaunteaGreenBright
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Online", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    FloatingActionButton(
                        onClick = { showAddItemDialog = true },
                        containerColor = PaladinGold,
                        contentColor = DarkNavyBackground,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Gegenstand hinzufügen", modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Stats Sub-Row: Weight & Money Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gewicht: ${"%.1f".format(stats.totalWeightLbs)} / ${"%.0f".format(stats.carryCapacityLbs)} lbs",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceCardHighlight.copy(alpha = 0.7f))
                        .border(1.dp, BorderBrass.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable { showEditMoneyDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "🪙 ${if (character.goldPieces % 1.0 == 0.0) character.goldPieces.toInt() else character.goldPieces} GP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGoldBright
                    )
                    Text("•", fontSize = 10.sp, color = TextSecondary)
                    Text(
                        text = "🥈 ${character.silverPieces} SP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text("•", fontSize = 10.sp, color = TextSecondary)
                    Text(
                        text = "🥉 ${character.copperPieces} CP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OcherWarm
                    )
                    Text("✏️", fontSize = 10.sp)
                }
            }
        }

        // Weight bar
        val weightFraction = if (stats.carryCapacityLbs > 0) {
            (stats.totalWeightLbs / stats.carryCapacityLbs).toFloat().coerceIn(0f, 1f)
        } else 0f
        LinearProgressIndicator(
            progress = { weightFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (weightFraction > 0.8f) HealthRed else PaladinGold,
            trackColor = SurfaceCardHighlight
        )

        val attunedCount = character.inventory.count { it.isAttuned }
        val hasAttunable = character.inventory.any { it.requiresAttunement || it.isAttuned }
        if (hasAttunable) {
            Surface(
                color = if (attunedCount > 3) HealthRed.copy(alpha = 0.15f) else SpellSlotPurple.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (attunedCount > 3) HealthRed.copy(alpha = 0.6f) else SpellSlotPurple.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = if (attunedCount > 3) {
                        "🔮 Eingestimmt: $attunedCount/3 (Limit überschritten!)"
                    } else {
                        "🔮 Eingestimmt: $attunedCount/3"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (attunedCount > 3) HealthRed else SpellSlotPurple,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Category Filter Chips (inkl. optionalem aktivem Such-Chip ohne extra Höhe)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (searchQuery.isNotBlank()) {
                FilterChip(
                    selected = true,
                    onClick = { searchQuery = "" },
                    label = { Text("🔍 \"$searchQuery\" ✕", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PaladinGold.copy(alpha = 0.22f),
                        selectedLabelColor = PaladinGold
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = true,
                        borderColor = PaladinGold,
                        selectedBorderColor = PaladinGold
                    )
                )
            }
            InventoryCategoryFilter.entries.forEach { filter ->
                val isConsumable = filter == InventoryCategoryFilter.CONSUMABLES
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text("${filter.icon} ${filter.label}", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (isConsumable) ChaunteaGreen else PaladinGold,
                        selectedLabelColor = if (isConsumable) Color.White else DarkNavyBackground,
                        containerColor = SurfaceCard,
                        labelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == filter,
                        borderColor = BorderDark,
                        selectedBorderColor = if (isConsumable) ChaunteaGreenBright else PaladinGold
                    )
                )
            }
        }

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            if (filteredItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (character.inventory.isEmpty()) "Dein Inventar ist leer." else "Keine Gegenstände in dieser Kategorie.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    ReorderableItem(reorderableLazyListState, key = item.id) { isDragging ->
                        InventoryItemRow(
                            item = item,
                            onToggleEquip = { viewModel.toggleEquipItem(item.id) },
                            onToggleAttune = { viewModel.toggleAttuneItem(item.id) },
                            onUpdateQuantity = { newQty -> viewModel.updateItemQuantity(item.id, newQty) },
                            onEdit = { viewModel.startEditingItem(item) },
                            onDelete = { viewModel.removeItem(item.id) },
                            onShowDetail = { viewModel.showDetail(DetailItem.ItemInfo(item)) },
                            onImageClick = { path -> selectedFullscreenImage = path },
                            isDragging = isDragging,
                            modifier = Modifier.longPressDraggableHandle(
                                onDragStarted = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                        )
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        SearchFilterDialog(
            title = "Inventar durchsuchen",
            placeholder = "Gegenstand oder Beschreibung…",
            initialQuery = searchQuery,
            onDismiss = { showSearchDialog = false },
            onApply = { searchQuery = it }
        )
    }

    if (showAddItemDialog) {
        AddItemDialog(
            srdItems = srdItems,
            currentInventory = character.inventory,
            onDismiss = { showAddItemDialog = false },
            onAdd = { newItem ->
                viewModel.importItem(newItem)
            }
        )
    }

    if (showOnlineSearchDialog) {
        OnlineSearchDialog(
            viewModel = viewModel,
            initialCategory = OnlineSearchCategory.WEAPONS,
            onDismiss = { showOnlineSearchDialog = false }
        )
    }

    if (showEditMoneyDialog) {
        EditMoneyDialog(
            currentGold = character.goldPieces,
            currentSilver = character.silverPieces,
            currentCopper = character.copperPieces,
            onDismiss = { showEditMoneyDialog = false },
            onSave = { newGold, newSilver, newCopper ->
                viewModel.updateCurrency(newGold, newSilver, newCopper)
                showEditMoneyDialog = false
            }
        )
    }

    selectedFullscreenImage?.let { imagePath ->
        FullscreenImageDialog(
            imageModel = File(imagePath),
            contentDescription = "Gegenstand Bild",
            onDismiss = { selectedFullscreenImage = null }
        )
    }
}
