package com.paladin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paladin.app.model.Ability
import com.paladin.app.model.Skill
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@Composable
fun EditSkillsDialog(
    skillModifiers: Map<Skill, Int>,
    proficientSkills: Set<Skill>,
    expertiseSkills: Set<Skill>,
    onCycleSkillTraining: (Skill) -> Unit,
    onDismiss: () -> Unit
) {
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
                            text = "🎲 Fertigkeiten & Expertise",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaladinGold
                        )
                        Text(
                            text = "Tippen: ○ Ungeübt → ⭐ Geübt (+PB) → 🌟 Expertise (2×PB)",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = TextSecondary)
                    }
                }

                HorizontalDivider(color = BorderDark)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(Skill.entries, key = { it.name }) { skill ->
                        val isExpertise = skill in expertiseSkills
                        val isProficient = skill in proficientSkills
                        val mod = skillModifiers[skill] ?: 0

                        Surface(
                            color = when {
                                isExpertise -> PaladinGold.copy(alpha = 0.14f)
                                isProficient -> SurfaceCardHighlight
                                else -> DarkNavyBackground.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isExpertise -> PaladinGold.copy(alpha = 0.6f)
                                    isProficient -> BorderDark
                                    else -> BorderDark.copy(alpha = 0.4f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCycleSkillTraining(skill) }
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
                                    Text(
                                        text = when {
                                            isExpertise -> "🌟"
                                            isProficient -> "⭐"
                                            else -> "○"
                                        },
                                        fontSize = 14.sp
                                    )
                                    Column {
                                        Text(
                                            text = "${skill.displayName} (${skill.ability.abbreviation})",
                                            fontSize = 13.sp,
                                            fontWeight = if (isExpertise || isProficient) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isExpertise -> PaladinGoldBright
                                                isProficient -> TextPrimary
                                                else -> TextSecondary
                                            }
                                        )
                                        Text(
                                            text = when {
                                                isExpertise -> "Expertise (2× Übungsbonus)"
                                                isProficient -> "Geübt (+Übungsbonus)"
                                                else -> "Ungeübt"
                                            },
                                            fontSize = 10.sp,
                                            color = if (isExpertise) PaladinGold else TextSecondary.copy(alpha = 0.8f)
                                        )
                                    }
                                }

                                Text(
                                    text = Ability.formatModifier(mod) + if (isExpertise) " 2×" else "",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExpertise) PaladinGoldBright else if (isProficient) PaladinGold else TextSecondary
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PaladinGold,
                        contentColor = DarkNavyBackground
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Fertig", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
