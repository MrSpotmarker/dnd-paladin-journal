package com.paladin.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import com.paladin.app.model.DetailItem
import com.paladin.app.model.FeatCatalog
import com.paladin.app.model.FeatCategory
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.SmiteBlue
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@Composable
fun FeatsDialog(
    characterLevel: Int,
    currentFeats: List<String>,
    species: com.paladin.app.model.Species = com.paladin.app.model.Species.HUMAN,
    currentFightingStyle: String? = null,
    currentCustomFeatures: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
    onSaveSeparated: ((feats: List<String>, fightingStyle: String?, customFeatures: List<String>) -> Unit)? = null,
    onShowDetail: (DetailItem) -> Unit = {},
    onOpenOnlineSearch: (() -> Unit)? = null
) {
    var selectedFeats by remember(currentFeats) { mutableStateOf(currentFeats.toSet()) }
    var selectedFightingStyle by remember(currentFightingStyle) { mutableStateOf(currentFightingStyle) }
    var customFeatures by remember(currentCustomFeatures) { mutableStateOf(currentCustomFeatures) }
    var customFeatureInput by remember { mutableStateOf("") }

    val standardLimit = remember(characterLevel, species) { FeatCatalog.getStandardFeatLimit(characterLevel, species) }
    val originBudget = remember(species) { FeatCatalog.getOriginFeatBudget(species) }
    val generalMax = remember(characterLevel) { FeatCatalog.getGeneralFeatMax(characterLevel) }
    val (originCount, generalCount) = remember(selectedFeats) { FeatCatalog.countFeatsByCategory(selectedFeats) }
    val isGeneralOverLimit = generalCount > generalMax
    val isOverLimit = selectedFeats.size > standardLimit || isGeneralOverLimit

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "✨ Talente, Kampfstil & Fähigkeiten",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaladinGold
                        )
                        Text(
                            text = "Sauber getrennt nach D&D 2024 Konzepten",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Limit Indicator Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isOverLimit) HealthRed.copy(alpha = 0.15f)
                            else PaladinGold.copy(alpha = 0.12f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isOverLimit) HealthRed else PaladinGold.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isOverLimit) "⚠️ Talent-Limit überschritten" else "Aktive Talente (Soft-Check):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverLimit) HealthRed else PaladinGold
                            )
                            Text(
                                text = "${selectedFeats.size} / $standardLimit gesamt",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedFeats.size > standardLimit) HealthRed else ProficiencyGreen
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Herkunft: $originCount (Start: $originBudget)",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = "Allgemein: $generalCount / $generalMax",
                                fontSize = 11.sp,
                                fontWeight = if (isGeneralOverLimit) FontWeight.Bold else FontWeight.Normal,
                                color = if (isGeneralOverLimit) HealthRed else ProficiencyGreen
                            )
                        }
                        Text(
                            text = when {
                                isGeneralOverLimit -> "Zu viele Allgemeine Talente für Stufe $characterLevel (max. $generalMax). Statt eines Allgemeinen Talents darfst du auch ein weiteres Herkunftstalent wählen."
                                selectedFeats.size > standardLimit -> "Mehr Talente gewählt als laut Standard vorgesehen (+${selectedFeats.size - standardLimit}). Überschreitungen sind erlaubt!"
                                else -> "D&D 2024: Statt eines Allgemeinen Talents darf auch ein weiteres Herkunftstalent gewählt werden."
                            },
                            fontSize = 10.5.sp,
                            color = if (isOverLimit) HealthRed.copy(alpha = 0.9f) else TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category: Origin Feats
                    Text(
                        text = "1. Herkunftstalente (Origin Feats • zählen ans Limit):",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    FeatCatalog.allFeats.filter { it.category == FeatCategory.ORIGIN }.forEach { feat ->
                        val isChecked = selectedFeats.any { it.equals(feat.name, ignoreCase = true) || it.equals(feat.id, ignoreCase = true) }
                        FeatSelectionRow(
                            name = feat.name,
                            desc = feat.description,
                            benefit = feat.mechanicalBenefit,
                            isChecked = isChecked,
                            onToggle = {
                                selectedFeats = if (isChecked) {
                                    selectedFeats.filterNot { it.equals(feat.name, ignoreCase = true) || it.equals(feat.id, ignoreCase = true) }.toSet()
                                } else {
                                    selectedFeats + feat.name
                                }
                            },
                            onShowDetail = { onShowDetail(DetailItem.FeatInfo(feat)) }
                        )
                    }

                    HorizontalDivider(color = BorderDark)

                    // Category: General Feats
                    Text(
                        text = "2. Allgemeine Talente (General Feats • zählen ans Limit):",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    FeatCatalog.allFeats.filter { it.category == FeatCategory.GENERAL }.forEach { feat ->
                        val isChecked = selectedFeats.any {
                            it.equals(feat.name, ignoreCase = true) ||
                                it.equals(feat.id, ignoreCase = true) ||
                                it.substringBefore(" (").equals(feat.name.substringBefore(" ("), ignoreCase = true)
                        }
                        FeatSelectionRow(
                            name = feat.name,
                            desc = feat.description,
                            benefit = feat.mechanicalBenefit,
                            isChecked = isChecked,
                            onToggle = {
                                selectedFeats = if (isChecked) {
                                    selectedFeats.filterNot {
                                        it.equals(feat.name, ignoreCase = true) ||
                                            it.equals(feat.id, ignoreCase = true) ||
                                            it.substringBefore(" (").equals(feat.name.substringBefore(" ("), ignoreCase = true)
                                    }.toSet()
                                } else {
                                    selectedFeats + feat.name
                                }
                            },
                            onShowDetail = { onShowDetail(DetailItem.FeatInfo(feat)) }
                        )
                    }

                    HorizontalDivider(color = BorderDark)

                    // Category: Fighting Style (separates Feld, kein Feat-Limit!)
                    Text(
                        text = "3. Paladin-Kampfstil (genau 1 ab Stufe 2):",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    Text(
                        text = "Wird getrennt von den Talenten gespeichert (Einzelauswahl).",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    FightingStyleRadioRow(
                        name = "Kein Kampfstil",
                        desc = "Kein Kampfstil ausgewählt",
                        benefit = null,
                        isSelected = selectedFightingStyle.isNullOrBlank(),
                        onSelect = { selectedFightingStyle = null }
                    )
                    FeatCatalog.allFeats.filter { it.category == FeatCategory.FIGHTING_STYLE }.forEach { feat ->
                        val styleKey = feat.name.substringBefore(" (")
                        val isSelected = selectedFightingStyle.equals(styleKey, ignoreCase = true) ||
                            selectedFightingStyle.equals(feat.name, ignoreCase = true)
                        FightingStyleRadioRow(
                            name = feat.name,
                            desc = feat.description,
                            benefit = feat.mechanicalBenefit,
                            isSelected = isSelected,
                            onSelect = { selectedFightingStyle = styleKey },
                            onShowDetail = { onShowDetail(DetailItem.FeatInfo(feat)) }
                        )
                    }

                    HorizontalDivider(color = BorderDark)

                    // Custom Features Section (zählen NICHT ans Feat-Limit!)
                    Text(
                        text = "4. Eigene Fähigkeiten & Hausregeln (kein Feat-Limit):",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    Text(
                        text = "Klassen-, Spezies- oder DM-Sonderfähigkeiten. Zählen nicht gegen das Talent-Limit.",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )

                    if (customFeatures.isNotEmpty()) {
                        customFeatures.forEach { featureName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• $featureName",
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                                IconButton(
                                    onClick = { customFeatures = customFeatures - featureName },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Entfernen", tint = HealthRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Add Custom Feature Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customFeatureInput,
                            onValueChange = { customFeatureInput = it },
                            label = { Text("Eigene Fähigkeit") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        FilledTonalButton(
                            onClick = {
                                val trimmed = customFeatureInput.trim()
                                if (trimmed.isNotBlank() && customFeatures.none { it.equals(trimmed, ignoreCase = true) }) {
                                    customFeatures = customFeatures + trimmed
                                    customFeatureInput = ""
                                }
                            },
                            enabled = customFeatureInput.isNotBlank()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Hinzufügen")
                        }
                        if (onOpenOnlineSearch != null) {
                            FilledTonalButton(
                                onClick = onOpenOnlineSearch,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = SmiteBlue.copy(alpha = 0.2f),
                                    contentColor = SmiteBlue
                                )
                            ) {
                                Text("🌐", fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Button
                Button(
                    onClick = {
                        if (onSaveSeparated != null) {
                            onSaveSeparated(selectedFeats.toList(), selectedFightingStyle, customFeatures)
                        } else {
                            onSave(selectedFeats.toList())
                        }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PaladinGold, contentColor = DarkNavyBackground),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Auswahl speichern & anwenden", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeatSelectionRow(
    name: String,
    desc: String,
    benefit: String,
    isChecked: Boolean,
    onToggle: () -> Unit,
    onShowDetail: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onShowDetail
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.padding(top = 2.dp)
        )
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isChecked) PaladinGold else TextPrimary
            )
            Text(
                text = desc,
                fontSize = 11.sp,
                color = TextSecondary
            )
            Text(
                text = "Effekt: $benefit",
                fontSize = 11.sp,
                color = if (isChecked) PaladinGoldBright else TextSecondary.copy(alpha = 0.8f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FightingStyleRadioRow(
    name: String,
    desc: String,
    benefit: String?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onShowDetail: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onSelect,
                onLongClick = onShowDetail
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(selectedColor = PaladinGold),
            modifier = Modifier.padding(top = 0.dp)
        )
        Column(modifier = Modifier.padding(start = 4.dp, top = 6.dp)) {
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) PaladinGold else TextPrimary
            )
            Text(
                text = desc,
                fontSize = 11.sp,
                color = TextSecondary
            )
            if (benefit != null) {
                Text(
                    text = "Effekt: $benefit",
                    fontSize = 11.sp,
                    color = if (isSelected) PaladinGoldBright else TextSecondary.copy(alpha = 0.8f)
                )
            }
        }
    }
}
