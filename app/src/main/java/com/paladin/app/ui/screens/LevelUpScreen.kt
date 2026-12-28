package com.paladin.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paladin.app.data.online.OnlineSearchCategory
import com.paladin.app.model.Ability
import com.paladin.app.model.FeatCatalog
import com.paladin.app.model.PaladinSubclass
import com.paladin.app.model.Species
import com.paladin.app.ui.CharacterViewModel
import com.paladin.app.ui.components.CharacterBackupCard
import com.paladin.app.ui.components.EditBaseAbilitiesDialog
import com.paladin.app.ui.components.EditSkillsDialog
import com.paladin.app.ui.components.FeatsDialog
import com.paladin.app.ui.components.OnlineSearchDialog
import com.paladin.app.ui.screens.levelup.AsiDistributionCard
import com.paladin.app.ui.screens.levelup.CharacterImagesCard
import com.paladin.app.ui.screens.levelup.FeatSelectionSection
import com.paladin.app.ui.screens.levelup.OathSelectionCard
import com.paladin.app.ui.theme.BorderBrass
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@Composable
fun LevelUpScreen(
    viewModel: CharacterViewModel,
    modifier: Modifier = Modifier
) {
    val character by viewModel.character.collectAsState()
    val stats by viewModel.calculatedStats.collectAsState()
    val context = LocalContext.current

    var showLevelUpDialog by remember { mutableStateOf(false) }
    var showEditAbilitiesDialog by remember { mutableStateOf(false) }
    var showEditSkillsDialog by remember { mutableStateOf(false) }
    var showFeatsDialog by remember { mutableStateOf(false) }
    var showFeatsOnlineSearch by remember { mutableStateOf(false) }

    val featLimit = remember(character.level, character.species) {
        FeatCatalog.getStandardFeatLimit(character.level, character.species)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Charakter & Einstellungen",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PaladinGold
        )

        // 1. Kompakte Status-Karte + Level-Up Einstieg (Variante A)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderBrass.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    val subtitle = buildList {
                        add("Stufe ${character.level} Paladin")
                        add(character.species.displayName)
                        character.oath?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }.joinToString(" • ")
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = PaladinGold,
                        fontWeight = FontWeight.Medium
                    )
                }

                val nextLevel = (character.level + 1).coerceAtMost(20)
                Button(
                    onClick = { showLevelUpDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaladinGold,
                        contentColor = DarkNavyBackground
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (character.level < 20) "🌟 Level-Up starten (Stufe $nextLevel)" else "🌟 Stufe & HP anpassen",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Grundwerte & Build (zentral hier statt im Kampf-Überblick)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderBrass.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "⚙️ Grundwerte & Build",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    Text(
                        text = "Hier kannst du permanente Charakterwerte sicher bearbeiten.",
                        fontSize = 11.5.sp,
                        color = TextSecondary
                    )
                }

                HorizontalDivider(color = BorderDark)

                val s = character.baseAbilityScores
                SettingsRowItem(
                    icon = "📊",
                    title = "Attribute (Basiswerte)",
                    subtitle = "STR ${s.strength} • DEX ${s.dexterity} • CON ${s.constitution} • INT ${s.intelligence} • WIS ${s.wisdom} • CHA ${s.charisma}",
                    onClick = { showEditAbilitiesDialog = true }
                )

                val expCount = character.expertiseSkills.size
                val skillSubtitle = buildString {
                    append("${character.proficientSkills.size} geübt")
                    if (expCount > 0) append(" • $expCount Expertise")
                }
                SettingsRowItem(
                    icon = "🎲",
                    title = "Fertigkeiten & Expertise",
                    subtitle = skillSubtitle,
                    onClick = { showEditSkillsDialog = true }
                )

                val featsSubtitle = buildList {
                    add("${character.feats.size}/$featLimit Talente")
                    add("Stil: ${character.fightingStyle ?: "—"}")
                    if (character.customFeatures.isNotEmpty()) {
                        add("${character.customFeatures.size} eigene")
                    }
                }.joinToString(" • ")
                SettingsRowItem(
                    icon = "✨",
                    title = "Talente, Kampfstil & Fähigkeiten",
                    subtitle = featsSubtitle,
                    subtitleColor = if (character.feats.size > featLimit) HealthRed else TextSecondary,
                    onClick = { showFeatsDialog = true }
                )
            }
        }

        // 3. Volk & Spezies
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderBrass.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "👤 Volk & Spezies",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    Text(
                        text = "Tempo: ${character.species.baseSpeedFt} ft",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProficiencyGreen
                    )
                }

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Species.entries.forEach { sp ->
                        FilterChip(
                            selected = sp == character.species,
                            onClick = {
                                viewModel.updateSpecies(sp)
                                Toast.makeText(context, "Volk auf ${sp.displayName} geändert", Toast.LENGTH_SHORT).show()
                            },
                            label = { Text(sp.displayName, fontSize = 12.sp) }
                        )
                    }
                }

                Text(
                    text = character.species.traitsDescription,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        // 4. Charakterbilder
        CharacterImagesCard(
            customProfileImagePath = character.customProfileImagePath,
            customFullImagePath = character.customFullImagePath,
            onUpdateProfileImagePath = viewModel::updateProfileImagePath,
            onUpdateFullImagePath = viewModel::updateFullImagePath
        )

        // 5. Backup Export / Import (.paladin Archiv & JSON)
        CharacterBackupCard(viewModel = viewModel)

        // 6. Charakter-Verwaltung (Gefahrenzone ganz unten)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderDark)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "⚔️ Charakter-Verwaltung",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PaladinGold
                )
                Text(
                    text = "Möchtest du einen neuen Paladin von Stufe 1 an erstellen?",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                OutlinedButton(
                    onClick = { viewModel.startNewCharacterCreation() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Neuen Stufe-1-Paladin erschaffen")
                }
            }
        }
    }

    // Modal Dialogs
    if (showEditAbilitiesDialog) {
        EditBaseAbilitiesDialog(
            currentScores = character.baseAbilityScores,
            onDismiss = { showEditAbilitiesDialog = false },
            onSave = { updatedScores ->
                viewModel.updateBaseAbilityScores(updatedScores)
                showEditAbilitiesDialog = false
            }
        )
    }

    if (showEditSkillsDialog) {
        EditSkillsDialog(
            skillModifiers = stats.skillModifiers,
            proficientSkills = character.proficientSkills,
            expertiseSkills = character.expertiseSkills,
            onCycleSkillTraining = { skill -> viewModel.cycleSkillTraining(skill) },
            onDismiss = { showEditSkillsDialog = false }
        )
    }

    if (showFeatsDialog) {
        FeatsDialog(
            characterLevel = character.level,
            currentFeats = character.feats,
            species = character.species,
            currentFightingStyle = character.fightingStyle,
            currentCustomFeatures = character.customFeatures,
            onDismiss = { showFeatsDialog = false },
            onSave = { updatedFeats ->
                viewModel.updateFeats(updatedFeats)
                showFeatsDialog = false
            },
            onSaveSeparated = { updatedFeats, updatedStyle, updatedCustomFeatures ->
                viewModel.updateFeatsAndFeatures(updatedFeats, updatedStyle, updatedCustomFeatures)
                showFeatsDialog = false
            },
            onShowDetail = { viewModel.showDetail(it) },
            onOpenOnlineSearch = { showFeatsOnlineSearch = true }
        )
    }

    if (showFeatsOnlineSearch) {
        OnlineSearchDialog(
            viewModel = viewModel,
            initialCategory = OnlineSearchCategory.FEATS,
            onDismiss = { showFeatsOnlineSearch = false }
        )
    }

    if (showLevelUpDialog) {
        LevelUpWizardDialog(
            viewModel = viewModel,
            onDismiss = { showLevelUpDialog = false }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: String,
    title: String,
    subtitle: String,
    subtitleColor: androidx.compose.ui.graphics.Color = TextSecondary,
    onClick: () -> Unit
) {
    Surface(
        color = SurfaceCardHighlight.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderDark.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = icon, fontSize = 18.sp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = subtitleColor
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Bearbeiten",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Fokussierter Vollbild-Dialog für Stufenaufstiege (Variante A).
 * Öffnet erst nach Klick auf "Level-Up starten" mit klarem Abbrechen / Anwenden.
 */
@Composable
private fun LevelUpWizardDialog(
    viewModel: CharacterViewModel,
    onDismiss: () -> Unit
) {
    val character by viewModel.character.collectAsState()
    val stats by viewModel.calculatedStats.collectAsState()
    val context = LocalContext.current

    var selectedLevel by remember(character.level) {
        mutableIntStateOf((character.level + 1).coerceAtMost(20))
    }
    var selectedFeats by remember(character.feats) {
        mutableStateOf(character.feats.toSet())
    }
    var selectedFightingStyle by remember(character.fightingStyle) {
        mutableStateOf(character.fightingStyle)
    }
    var customFeatures by remember(character.customFeatures) {
        mutableStateOf(character.customFeatures)
    }
    var modifiedAbilities by remember(character.baseAbilityScores) {
        mutableStateOf(character.baseAbilityScores)
    }
    var selectedOath by remember(character.oath) {
        mutableStateOf<String?>(character.oath ?: PaladinSubclass.DEVOTION.displayName)
    }
    var hpMode by remember { mutableStateOf("average") }
    var manualHpGain by remember { mutableStateOf("6") }

    val featLimit = remember(selectedLevel, character.species) {
        FeatCatalog.getStandardFeatLimit(selectedLevel, character.species)
    }
    val isFeatOverrun = selectedFeats.size > featLimit

    val conMod = stats.modifiers[Ability.CONSTITUTION] ?: 0
    val levelDiff = (selectedLevel - character.level).coerceAtLeast(0)
    val baseGainPerLevel = (6 + conMod).coerceAtLeast(1)
    val averageHpGain = if (levelDiff > 1) levelDiff * baseGainPerLevel else baseGainPerLevel

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(18.dp),
            color = DarkNavyBackground,
            border = BorderStroke(1.dp, PaladinGold.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🌟 Level-Up Assistent",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaladinGold
                        )
                        Text(
                            text = "Aktuelle Stufe: ${character.level} ➔ Zielstufe: $selectedLevel",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = TextSecondary)
                    }
                }

                HorizontalDivider(color = BorderDark)

                // Scrollable Wizard Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { if (selectedLevel > 1) selectedLevel-- },
                            enabled = selectedLevel > 1
                        ) { Text("-") }

                        Text(
                            text = "Stufe $selectedLevel",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = PaladinGold
                        )

                        FilledTonalButton(
                            onClick = { if (selectedLevel < 20) selectedLevel++ },
                            enabled = selectedLevel < 20
                        ) { Text("+") }
                    }

                    // Level 3+: Sacred Oath choice
                    OathSelectionCard(
                        selectedLevel = selectedLevel,
                        currentOath = selectedOath,
                        onOathSelected = { selectedOath = it }
                    )

                    // Level 4+: Ability Score Improvement (ASI)
                    AsiDistributionCard(
                        baseScores = character.baseAbilityScores,
                        modifiedAbilities = modifiedAbilities,
                        selectedLevel = selectedLevel,
                        onScoresChanged = { modifiedAbilities = it }
                    )

                    // Feats, Fighting Style & Custom Features (sauber getrennt)
                    FeatSelectionSection(
                        selectedLevel = selectedLevel,
                        selectedFeats = selectedFeats,
                        selectedFightingStyle = selectedFightingStyle,
                        customFeatures = customFeatures,
                        featLimit = featLimit,
                        isFeatOverrun = isFeatOverrun,
                        onFeatsChanged = { selectedFeats = it },
                        onFightingStyleChanged = { selectedFightingStyle = it },
                        onCustomFeaturesChanged = { customFeatures = it },
                        onShowDetail = { viewModel.showDetail(it) },
                        originBudget = FeatCatalog.getOriginFeatBudget(character.species)
                    )

                    HorizontalDivider(color = BorderDark)

                    // HP Selection
                    Text(
                        text = "Trefferpunkte-Zuwachs:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = hpMode == "average",
                            onClick = { hpMode = "average" },
                            label = {
                                Text(
                                    if (levelDiff > 1) "Fester Schnitt ($averageHpGain HP für $levelDiff Stufen)"
                                    else "Fester Schnitt ($averageHpGain HP)"
                                )
                            }
                        )
                        FilterChip(
                            selected = hpMode == "manual",
                            onClick = { hpMode = "manual" },
                            label = { Text("Selbst gewürfelt") }
                        )
                    }

                    if (hpMode == "manual") {
                        OutlinedTextField(
                            value = manualHpGain,
                            onValueChange = { manualHpGain = it },
                            label = { Text("Gewürfelter Gesamtwert (1d10 + CON)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (character.maxHpManualAdjustment != 0) {
                        Surface(
                            color = PaladinGold.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PaladinGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Manuelle HP-Abweichung aktiv:",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${if (character.maxHpManualAdjustment > 0) "+${character.maxHpManualAdjustment}" else "${character.maxHpManualAdjustment}"} HP gegenüber Standard",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PaladinGold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.resetHpToStandardRules()
                                        Toast.makeText(context, "HP auf D&D 2024 Standard zurückgesetzt!", Toast.LENGTH_SHORT).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Auf Standard", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderDark)

                // Footer Actions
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
                            val isManual = (hpMode == "manual")
                            val manualValue = if (isManual) manualHpGain.toIntOrNull() else null
                            val resolvedOath = if (selectedLevel >= 3) selectedOath else null

                            viewModel.updateLevel(
                                newLevel = selectedLevel,
                                isManualHp = isManual,
                                manualHpGain = manualValue,
                                newOath = resolvedOath,
                                newFightingStyle = selectedFightingStyle,
                                newFeats = selectedFeats.toList(),
                                newAbilityScores = modifiedAbilities,
                                newCustomFeatures = customFeatures
                            )
                            Toast.makeText(
                                context,
                                if (selectedLevel > character.level) "Auf Stufe $selectedLevel aufgestiegen!" else "Charakterdaten aktualisiert!",
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaladinGold,
                            contentColor = DarkNavyBackground
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (selectedLevel > character.level) "Auf Stufe $selectedLevel" else "Speichern",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
