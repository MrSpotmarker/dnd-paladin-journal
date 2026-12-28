package com.paladin.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paladin.app.model.Ability
import com.paladin.app.model.Skill
import com.paladin.app.ui.theme.BorderBrass
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.ProficiencyGreen
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@Composable
fun SkillsSection(
    isExpanded: Boolean,
    skillModifiers: Map<Skill, Int>,
    proficientSkills: Set<Skill>,
    modifier: Modifier = Modifier,
    expertiseSkills: Set<Skill> = emptySet(),
    onCycleSkillTraining: ((Skill) -> Unit)? = null,
    onShowSkillDetail: ((Skill) -> Unit)? = null
) {
    AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderBrass.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎲 Fertigkeiten & Skill Checks",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PaladinGold
                    )
                    val passivePerception = 10 + (skillModifiers[Skill.PERCEPTION] ?: 0)
                    Text(
                        text = "Passive Wahrnehmung: $passivePerception",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }

                HorizontalDivider(color = BorderDark)

                if (onCycleSkillTraining != null) {
                    Text(
                        text = "Tippe auf eine Fertigkeit: ○ Ungeübt → ⭐ Geübt (+PB) → 🌟 Expertise (2×PB)",
                        fontSize = 9.5.sp,
                        color = TextSecondary.copy(alpha = 0.85f)
                    )
                }

                val allSkills = Skill.entries
                val firstHalf = allSkills.take(9)
                val secondHalf = allSkills.drop(9)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left column
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        firstHalf.forEach { skill ->
                            SkillCheckRow(
                                skill = skill,
                                modifier = skillModifiers[skill] ?: 0,
                                isProficient = skill in proficientSkills,
                                isExpertise = skill in expertiseSkills,
                                onClick = onCycleSkillTraining?.let { cb -> { cb(skill) } },
                                onLongClick = onShowSkillDetail?.let { cb -> { cb(skill) } }
                            )
                        }
                    }

                    // Right column
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        secondHalf.forEach { skill ->
                            SkillCheckRow(
                                skill = skill,
                                modifier = skillModifiers[skill] ?: 0,
                                isProficient = skill in proficientSkills,
                                isExpertise = skill in expertiseSkills,
                                onClick = onCycleSkillTraining?.let { cb -> { cb(skill) } },
                                onLongClick = onShowSkillDetail?.let { cb -> { cb(skill) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SkillCheckRow(
    skill: Skill,
    modifier: Int,
    isProficient: Boolean,
    isExpertise: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = { onClick?.invoke() ?: onLongClick?.invoke() },
                        onLongClick = onLongClick
                    )
                } else Modifier
            )
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = when {
                    isExpertise -> "🌟"
                    isProficient -> "⭐"
                    else -> "○"
                },
                fontSize = 10.sp,
                color = if (isExpertise || isProficient) PaladinGold else TextSecondary.copy(alpha = 0.5f)
            )
            Text(
                text = "${skill.displayName} (${skill.ability.abbreviation})",
                fontSize = 11.sp,
                fontWeight = if (isExpertise || isProficient) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isExpertise -> PaladinGoldBright
                    isProficient -> TextPrimary
                    else -> TextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val modColor = when {
            isExpertise -> PaladinGoldBright
            modifier > 0 -> if (isProficient) PaladinGold else ProficiencyGreen
            modifier < 0 -> HealthRed
            else -> TextSecondary
        }

        Text(
            text = Ability.formatModifier(modifier) + if (isExpertise) " 2×" else "",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = modColor,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}
