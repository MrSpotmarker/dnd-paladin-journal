package com.paladin.app.ui.screens.levelup

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import com.paladin.app.model.DetailItem
import com.paladin.app.model.FeatCatalog
import com.paladin.app.model.FeatCategory
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeatSelectionSection(
    selectedLevel: Int,
    selectedFeats: Set<String>,
    selectedFightingStyle: String?,
    customFeatures: List<String>,
    featLimit: Int,
    isFeatOverrun: Boolean,
    onFeatsChanged: (Set<String>) -> Unit,
    onFightingStyleChanged: (String?) -> Unit,
    onCustomFeaturesChanged: (List<String>) -> Unit,
    onShowDetail: (DetailItem) -> Unit,
    modifier: Modifier = Modifier,
    originBudget: Int = 2,
    generalMax: Int = FeatCatalog.getGeneralFeatMax(selectedLevel)
) {
    var customFeatureInput by remember { mutableStateOf("") }
    val (originCount, generalCount) = remember(selectedFeats) { FeatCatalog.countFeatsByCategory(selectedFeats) }
    val isGeneralOverLimit = generalCount > generalMax
    val hasSoftWarning = isFeatOverrun || isGeneralOverLimit

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = BorderDark)
        Text(
            text = "✨ Talente, Kampfstil & Fähigkeiten:",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = PaladinGold
        )

        // Feats Budget Box (Soft-Check getrennt nach Origin & General)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (hasSoftWarning) HealthRed.copy(alpha = 0.15f)
                    else PaladinGold.copy(alpha = 0.12f)
                )
                .border(
                    width = 1.dp,
                    color = if (hasSoftWarning) HealthRed else PaladinGold.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp)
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
                        text = if (hasSoftWarning) "⚠️ Talent-Limit überschritten" else "Aktive Talente (Soft-Check):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasSoftWarning) HealthRed else PaladinGold
                    )
                    Text(
                        text = "${selectedFeats.size} / $featLimit gesamt",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFeatOverrun) HealthRed else ProficiencyGreen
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
                        isGeneralOverLimit -> "Zu viele Allgemeine Talente für Stufe $selectedLevel (max. $generalMax). Stattdessen darf auch ein Herkunftstalent gewählt werden."
                        isFeatOverrun -> "Mehr Talente gewählt als Standard (+${selectedFeats.size - featLimit}). Kampfstil & eigene Fähigkeiten zählen nicht mit."
                        else -> "D&D 2024: Statt eines Allgemeinen Talents darf auch ein weiteres Herkunftstalent gewählt werden."
                    },
                    fontSize = 10.5.sp,
                    color = if (hasSoftWarning) HealthRed.copy(alpha = 0.9f) else TextSecondary
                )
            }
        }

        // Fighting Style (genau 1 ab Stufe 2, RadioButtons)
        if (selectedLevel >= 2) {
            Text("Kampfstil (genau 1 ab Stufe 2):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { onFightingStyleChanged(null) })
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedFightingStyle.isNullOrBlank(),
                    onClick = { onFightingStyleChanged(null) },
                    colors = RadioButtonDefaults.colors(selectedColor = PaladinGold)
                )
                Text(
                    text = "Kein Kampfstil",
                    fontSize = 13.sp,
                    fontWeight = if (selectedFightingStyle.isNullOrBlank()) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedFightingStyle.isNullOrBlank()) PaladinGold else TextSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            FeatCatalog.allFeats
                .filter { it.category == FeatCategory.FIGHTING_STYLE }
                .forEach { feat ->
                    val styleKey = feat.name.substringBefore(" (")
                    val isSelected = selectedFightingStyle.equals(styleKey, ignoreCase = true) ||
                        selectedFightingStyle.equals(feat.name, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onFightingStyleChanged(styleKey) },
                                onLongClick = { onShowDetail(DetailItem.FeatInfo(feat)) }
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onFightingStyleChanged(styleKey) },
                            colors = RadioButtonDefaults.colors(selectedColor = PaladinGold)
                        )
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(
                                text = feat.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) PaladinGold else TextPrimary
                            )
                            Text(
                                text = feat.mechanicalBenefit,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
        }

        // Origin Feats
        Text("Herkunftstalente (Origin Feats, Stufe 1):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        FeatCatalog.allFeats
            .filter { it.category == FeatCategory.ORIGIN }
            .forEach { feat ->
                val isChecked = selectedFeats.any { it.equals(feat.name, ignoreCase = true) || it.equals(feat.id, ignoreCase = true) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                val updated = if (isChecked) {
                                    selectedFeats.filterNot { it.equals(feat.name, ignoreCase = true) || it.equals(feat.id, ignoreCase = true) }.toSet()
                                } else {
                                    selectedFeats + feat.name
                                }
                                onFeatsChanged(updated)
                            },
                            onLongClick = { onShowDetail(DetailItem.FeatInfo(feat)) }
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = {
                            val updated = if (isChecked) {
                                selectedFeats.filterNot { f -> f.equals(feat.name, ignoreCase = true) || f.equals(feat.id, ignoreCase = true) }.toSet()
                            } else {
                                selectedFeats + feat.name
                            }
                            onFeatsChanged(updated)
                        }
                    )
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        Text(
                            text = feat.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isChecked) PaladinGold else TextPrimary
                        )
                        Text(
                            text = feat.mechanicalBenefit,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

        // General Feats (Stufe 4+)
        if (selectedLevel >= 4) {
            Text("Allgemeine Talente (General Feats, Stufe 4+):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            FeatCatalog.allFeats
                .filter { it.category == FeatCategory.GENERAL }
                .forEach { feat ->
                    val baseName = feat.name.substringBefore(" (")
                    val isChecked = selectedFeats.any {
                        it.equals(feat.name, ignoreCase = true) ||
                            it.equals(feat.id, ignoreCase = true) ||
                            it.substringBefore(" (").equals(baseName, ignoreCase = true)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    val updated = if (isChecked) {
                                        selectedFeats.filterNot {
                                            it.equals(feat.name, ignoreCase = true) ||
                                                it.equals(feat.id, ignoreCase = true) ||
                                                it.substringBefore(" (").equals(baseName, ignoreCase = true)
                                        }.toSet()
                                    } else {
                                        selectedFeats + feat.name
                                    }
                                    onFeatsChanged(updated)
                                },
                                onLongClick = { onShowDetail(DetailItem.FeatInfo(feat)) }
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = {
                                val updated = if (isChecked) {
                                    selectedFeats.filterNot { f ->
                                        f.equals(feat.name, ignoreCase = true) ||
                                            f.equals(feat.id, ignoreCase = true) ||
                                            f.substringBefore(" (").equals(baseName, ignoreCase = true)
                                    }.toSet()
                                } else {
                                    selectedFeats + feat.name
                                }
                                onFeatsChanged(updated)
                            }
                        )
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(
                                text = feat.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isChecked) PaladinGold else TextPrimary
                            )
                            Text(
                                text = feat.mechanicalBenefit,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
        }

        // Custom Features Input (separates Feld, kein Feat-Limit!)
        Text("Eigene Fähigkeiten & Hausregeln (kein Feat-Limit):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        if (customFeatures.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                customFeatures.forEach { entry ->
                    Text(text = "• $entry", fontSize = 11.sp, color = TextSecondary)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customFeatureInput,
                onValueChange = { customFeatureInput = it },
                label = { Text("Eigene Fähigkeit hinzufügen") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            FilledTonalButton(
                onClick = {
                    val trimmed = customFeatureInput.trim()
                    if (trimmed.isNotBlank() && customFeatures.none { it.equals(trimmed, ignoreCase = true) }) {
                        onCustomFeaturesChanged(customFeatures + trimmed)
                        customFeatureInput = ""
                    }
                },
                enabled = customFeatureInput.isNotBlank()
            ) {
                Text("Add")
            }
        }
    }
}
