package com.paladin.app.ui.screens.levelup

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.paladin.app.model.Ability
import com.paladin.app.model.FeatCatalog
import com.paladin.app.model.PaladinSubclass
import com.paladin.app.ui.CharacterViewModel
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

/**
 * Fokussierter Vollbild-Dialog für Stufenaufstiege (Variante A).
 * Öffnet erst nach Klick auf "Level-Up starten" mit klarem Abbrechen / Anwenden.
 */
@Composable
fun LevelUpWizardDialog(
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
                                        Toast.makeText(context, "HP auf Standardwerte zurückgesetzt!", Toast.LENGTH_SHORT).show()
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
