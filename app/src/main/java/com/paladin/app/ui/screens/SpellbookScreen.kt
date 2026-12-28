package com.paladin.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.paladin.app.data.online.OnlineSearchCategory
import com.paladin.app.engine.CharacterStatsEngine
import com.paladin.app.model.DetailItem
import com.paladin.app.model.Spell
import com.paladin.app.model.SpellSchool
import com.paladin.app.ui.CharacterViewModel
import com.paladin.app.ui.components.OnlineSearchDialog
import com.paladin.app.ui.components.SearchFilterDialog
import com.paladin.app.ui.theme.BorderBrass
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.ChaunteaGreenBright
import com.paladin.app.ui.theme.ChaunteaGreenContainer
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.SpellSlotPurple
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary
import java.util.UUID

private enum class SpellVisibilityFilter(val label: String) {
    PREPARED("Vorbereitet"),
    AVAILABLE("Verfügbar"),
    ALL("Alle")
}

@Composable
fun SpellbookScreen(
    viewModel: CharacterViewModel,
    modifier: Modifier = Modifier
) {
    val character by viewModel.character.collectAsState()
    val stats by viewModel.calculatedStats.collectAsState()
    val srdSpells by viewModel.srdSpells.collectAsState()

    var selectedLevelFilter by remember { mutableStateOf<Int?>(null) }
    var visibilityFilter by remember { mutableStateOf(SpellVisibilityFilter.AVAILABLE) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddSpellDialog by remember { mutableStateOf(false) }
    var showOnlineSearchDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }

    val allSpells = remember(srdSpells, character.customSpells) {
        srdSpells + character.customSpells
    }

    val alwaysPreparedMap = remember(character.level, character.oath, allSpells) {
        CharacterStatsEngine.getAlwaysPreparedSpells(character.level, character.oath, allSpells)
    }

    val selectablePreparedCount = character.preparedSpellIds.count { it !in alwaysPreparedMap }
    val maxPrepared = stats.maxPreparedSpells
    val maxSpellLevel = remember(character.level) {
        CharacterStatsEngine.getMaxSpellLevelForLevel(character.level)
    }

    val filteredSpells = remember(allSpells, selectedLevelFilter, visibilityFilter, searchQuery, maxSpellLevel, character.preparedSpellIds, alwaysPreparedMap) {
        val q = searchQuery.trim()
        allSpells
            .filter { spell ->
                val isPreparedOrFixed = spell.id in character.preparedSpellIds || spell.id in alwaysPreparedMap
                val matchesVisibility = when (visibilityFilter) {
                    SpellVisibilityFilter.AVAILABLE -> spell.level <= maxSpellLevel || isPreparedOrFixed
                    SpellVisibilityFilter.PREPARED -> isPreparedOrFixed
                    SpellVisibilityFilter.ALL -> true
                }
                val matchesLevel = selectedLevelFilter == null || spell.level == selectedLevelFilter
                val matchesQuery = q.isEmpty() ||
                    spell.name.contains(q, ignoreCase = true) ||
                    spell.description.contains(q, ignoreCase = true)
                matchesVisibility && matchesLevel && matchesQuery
            }
            .sortedWith(
                compareBy<Spell>(
                    { spell ->
                        when {
                            spell.id in alwaysPreparedMap -> 0
                            spell.id in character.preparedSpellIds -> 1
                            else -> 2
                        }
                    },
                    { it.level },
                    { it.name.lowercase() }
                )
            )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Zauberbuch",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PaladinGold
                )
                val fixedSuffix = if (alwaysPreparedMap.isNotEmpty()) " (+${alwaysPreparedMap.size} fest)" else ""
                Text(
                    text = "Vorbereitet: $selectablePreparedCount / $maxPrepared Zauber$fixedSuffix",
                    fontSize = 12.sp,
                    color = when {
                        selectablePreparedCount > maxPrepared -> HealthRed
                        selectablePreparedCount == maxPrepared -> ProficiencyGreen
                        else -> TextSecondary
                    },
                    fontWeight = FontWeight.Bold
                )
            }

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
                        contentDescription = "Zauber suchen",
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
                    onClick = { showAddSpellDialog = true },
                    containerColor = PaladinGold,
                    contentColor = DarkNavyBackground,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Eigenen Zauber eintragen")
                }
            }
        }

        // Spell DC & Attack Bonus Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderBrass.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "${stats.spellSaveDc}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = SpellSlotPurple)
                    Text(text = "Zauber-Rettungswurf (DC)", fontSize = 11.sp, color = TextSecondary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "+${stats.spellAttackBonus}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = SpellSlotPurple)
                    Text(text = "Zauber-Angriffsbonus", fontSize = 11.sp, color = TextSecondary)
                }
            }
        }

        // Filters: Optionaler aktiver Such-Chip + Visibility Mode (Standard = Verfügbar) + Grad-Chips
        val availableLevels = if (visibilityFilter == SpellVisibilityFilter.ALL) 1..5 else 1..maxSpellLevel
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searchQuery.isNotBlank()) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = { searchQuery = "" },
                        label = { Text("🔍 \"$searchQuery\" ✕", fontSize = 11.sp) }
                    )
                }
            }
            SpellVisibilityFilter.entries.forEach { mode ->
                item {
                    FilterChip(
                        selected = visibilityFilter == mode,
                        onClick = {
                            visibilityFilter = mode
                            if (mode != SpellVisibilityFilter.ALL && (selectedLevelFilter ?: 0) > maxSpellLevel) {
                                selectedLevelFilter = null
                            }
                        },
                        label = { Text(mode.label, fontSize = 11.sp) }
                    )
                }
            }
            item {
                FilterChip(
                    selected = selectedLevelFilter == null,
                    onClick = { selectedLevelFilter = null },
                    label = { Text("Alle Grade", fontSize = 11.sp) }
                )
            }
            availableLevels.forEach { lvl ->
                item {
                    val isLockedLvl = lvl > maxSpellLevel
                    FilterChip(
                        selected = selectedLevelFilter == lvl,
                        onClick = { selectedLevelFilter = if (selectedLevelFilter == lvl) null else lvl },
                        label = {
                            Text(
                                text = if (isLockedLvl) "🔒 Grad $lvl" else "Grad $lvl",
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }
        }

        // Spells List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filteredSpells, key = { it.id }) { spell ->
                val alwaysPreparedSource = alwaysPreparedMap[spell.id]
                val isAlwaysPrepared = alwaysPreparedSource != null
                val isPrepared = isAlwaysPrepared || spell.id in character.preparedSpellIds
                val isCustom = character.customSpells.any { it.id == spell.id }
                val requiredLevel = if (spell.level > maxSpellLevel) {
                    CharacterStatsEngine.getRequiredPaladinLevelForSpellLevel(spell.level)
                } else null
                SpellCard(
                    spell = spell,
                    isPrepared = isPrepared,
                    isAlwaysPrepared = isAlwaysPrepared,
                    alwaysPreparedSource = alwaysPreparedSource,
                    requiredPaladinLevel = requiredLevel,
                    isCustom = isCustom,
                    onTogglePrepared = { if (!isAlwaysPrepared) viewModel.togglePrepareSpell(spell.id) },
                    onDelete = if (isCustom && !isAlwaysPrepared) { { viewModel.removeCustomSpell(spell.id) } } else null,
                    onShowDetail = { viewModel.showDetail(DetailItem.SpellInfo(spell)) }
                )
            }
        }
    }

    if (showSearchDialog) {
        SearchFilterDialog(
            title = "Zauber suchen",
            placeholder = "Name oder Beschreibung…",
            initialQuery = searchQuery,
            onDismiss = { showSearchDialog = false },
            onApply = { searchQuery = it }
        )
    }

    if (showAddSpellDialog) {
        AddCustomSpellDialog(
            onDismiss = { showAddSpellDialog = false },
            onAdd = { newSpell ->
                viewModel.addCustomSpell(newSpell)
                showAddSpellDialog = false
            }
        )
    }

    if (showOnlineSearchDialog) {
        OnlineSearchDialog(
            viewModel = viewModel,
            initialCategory = OnlineSearchCategory.SPELLS,
            onDismiss = { showOnlineSearchDialog = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpellCard(
    spell: Spell,
    isPrepared: Boolean,
    isAlwaysPrepared: Boolean = false,
    alwaysPreparedSource: String? = null,
    requiredPaladinLevel: Int? = null,
    isCustom: Boolean = false,
    onTogglePrepared: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onShowDetail: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    val isLockedByLevel = requiredPaladinLevel != null && !isPrepared && !isAlwaysPrepared

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { expanded = !expanded },
                onLongClick = onShowDetail
            ),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isAlwaysPrepared -> PaladinGold.copy(alpha = 0.08f)
                isPrepared -> SurfaceCardHighlight
                else -> SurfaceCard
            }
        ),
        shape = RoundedCornerShape(12.dp),
        border = when {
            isAlwaysPrepared -> androidx.compose.foundation.BorderStroke(1.dp, PaladinGold.copy(alpha = 0.45f))
            isPrepared -> androidx.compose.foundation.BorderStroke(1.dp, SpellSlotPurple.copy(alpha = 0.6f))
            else -> androidx.compose.foundation.BorderStroke(1.dp, BorderDark.copy(alpha = 0.6f))
        }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spell.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isAlwaysPrepared -> PaladinGold
                            isPrepared -> SpellSlotPurple
                            else -> TextPrimary
                        }
                    )
                    Text(
                        text = "Grad ${spell.level} • ${spell.school.displayName} • ${spell.castingTime}",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    if (isAlwaysPrepared) {
                        Spacer(modifier = Modifier.padding(top = 2.dp))
                        val badgeLabel = buildString {
                            append("Immer vorbereitet")
                            if (!alwaysPreparedSource.isNullOrBlank()) {
                                append(" • ")
                                append(alwaysPreparedSource)
                            }
                            append(" • fest")
                        }
                        Surface(
                            color = PaladinGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                0.5.dp,
                                PaladinGold.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = PaladinGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isLockedByLevel) {
                        Surface(
                            color = SurfaceCardHighlight.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                0.5.dp,
                                BorderDark.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Ab Stufe $requiredPaladinLevel vorbereitbar (Grad ${spell.level})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCustom && onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Löschen",
                                tint = HealthRed.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Prepare Button or Locked Indicator for Always Prepared Spells
                    if (isAlwaysPrepared) {
                        Surface(
                            color = PaladinGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                PaladinGold.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Immer vorbereitet (nicht austauschbar)",
                                tint = PaladinGold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onTogglePrepared,
                            enabled = !isLockedByLevel,
                            modifier = Modifier.background(
                                when {
                                    isPrepared -> SpellSlotPurple
                                    isLockedByLevel -> SurfaceCardHighlight.copy(alpha = 0.4f)
                                    else -> SurfaceCardHighlight
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                        ) {
                            Icon(
                                imageVector = if (isLockedByLevel) Icons.Default.Lock else Icons.Default.Check,
                                contentDescription = if (isLockedByLevel) "Noch nicht verfügbar (ab Stufe $requiredPaladinLevel)" else "Vorbereiten",
                                tint = when {
                                    isPrepared -> DarkNavyBackground
                                    isLockedByLevel -> TextSecondary.copy(alpha = 0.45f)
                                    else -> TextSecondary
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Reichweite: ${spell.range}", fontSize = 11.sp, color = PaladinGold)
                        Text(text = "Dauer: ${spell.duration}", fontSize = 11.sp, color = PaladinGold)
                    }
                    if (spell.isConcentration) {
                        Surface(color = HealthRed.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "Konzentration",
                                color = HealthRed,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = spell.description,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clickable { onShowDetail() },
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✨ Vollständige Zauberdetails (oder lange drücken) ➔",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PaladinGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddCustomSpellDialog(
    onDismiss: () -> Unit,
    onAdd: (Spell) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var levelStr by remember { mutableStateOf("1") }
    var school by remember { mutableStateOf(SpellSchool.EVOCATION) }
    var castingTime by remember { mutableStateOf("1 Action") }
    var range by remember { mutableStateOf("Touch") }
    var duration by remember { mutableStateOf("Instantaneous") }
    var isConcentration by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Neuen Zauber eintragen", color = PaladinGold, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Zaubername") })
                OutlinedTextField(value = levelStr, onValueChange = { levelStr = it }, label = { Text("Grad (1..5)") })
                OutlinedTextField(value = castingTime, onValueChange = { castingTime = it }, label = { Text("Zauberzeit") })
                OutlinedTextField(value = range, onValueChange = { range = it }, label = { Text("Reichweite") })
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Wirkungsdauer") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isConcentration, onCheckedChange = { isConcentration = it })
                    Text("Konzentration erforderlich", fontSize = 12.sp)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Vollständige Zauberbeschreibung") },
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val lvl = levelStr.toIntOrNull()?.coerceIn(1, 5) ?: 1
                        onAdd(
                            Spell(
                                id = "custom_${UUID.randomUUID()}",
                                name = name,
                                level = lvl,
                                school = school,
                                castingTime = castingTime,
                                range = range,
                                duration = duration,
                                isConcentration = isConcentration,
                                description = description,
                                source = "Eigen"
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PaladinGold, contentColor = DarkNavyBackground)
            ) {
                Text("Hinzufügen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen", color = TextSecondary) }
        }
    )
}
