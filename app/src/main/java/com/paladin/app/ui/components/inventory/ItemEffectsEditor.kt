package com.paladin.app.ui.components.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paladin.app.model.Ability
import com.paladin.app.model.ItemEffect
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.SmiteBlue
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemEffectsEditor(
    effects: List<ItemEffect>,
    onEffectsChange: (List<ItemEffect>) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedEffectType by remember { mutableStateOf("ac_bonus") }
    var selectedEffectAbility by remember { mutableStateOf(Ability.STRENGTH) }
    var effectValueText by remember { mutableStateOf("1") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCardHighlight)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "✨ Magische Effekte & Boni (${effects.size})",
            fontWeight = FontWeight.Bold,
            color = PaladinGold,
            fontSize = 13.sp
        )

        if (effects.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                effects.forEachIndexed { idx, effect ->
                    val label = when (effect) {
                        is ItemEffect.AcBonus -> "${if (effect.bonus >= 0) "+" else ""}${effect.bonus} RK (AC)"
                        is ItemEffect.AcFlat -> "Feste RK ${effect.ac}"
                        is ItemEffect.AttackBonus -> "${if (effect.bonus >= 0) "+" else ""}${effect.bonus} Angriff"
                        is ItemEffect.DamageBonus -> "${if (effect.bonus >= 0) "+" else ""}${effect.bonus} Schaden"
                        is ItemEffect.SavingThrowBonus -> "${if (effect.bonus >= 0) "+" else ""}${effect.bonus} Rettungswürfe"
                        is ItemEffect.AbilityBonus -> "${if (effect.bonus >= 0) "+" else ""}${effect.bonus} ${effect.ability.abbreviation}"
                        is ItemEffect.AbilityOverride -> "${effect.ability.abbreviation} = ${effect.score}"
                    }
                    Surface(
                        color = SmiteBlue.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, SmiteBlue.copy(alpha = 0.5f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            IconButton(
                                onClick = { onEffectsChange(effects.filterIndexed { i, _ -> i != idx }) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Effekt entfernen",
                                    tint = HealthRed,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "ac_bonus" to "+RK",
                "attack_bonus" to "+Angriff",
                "damage_bonus" to "+Schaden",
                "save_bonus" to "+Saves",
                "ability_bonus" to "Attr +",
                "ability_override" to "Attr ="
            ).forEach { (key, label) ->
                FilterChip(
                    selected = selectedEffectType == key,
                    onClick = {
                        selectedEffectType = key
                        effectValueText = if (key == "ability_override") "19" else "1"
                    },
                    label = { Text(label, fontSize = 10.sp) }
                )
            }
        }

        if (selectedEffectType == "ability_bonus" || selectedEffectType == "ability_override") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Ability.entries.forEach { ab ->
                    FilterChip(
                        selected = selectedEffectAbility == ab,
                        onClick = { selectedEffectAbility = ab },
                        label = { Text(ab.abbreviation, fontSize = 10.sp) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = effectValueText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^-?\d*$"""))) {
                        effectValueText = input
                    }
                },
                label = {
                    Text(if (selectedEffectType == "ability_override") "Zielwert" else "Bonus")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = {
                    val value = effectValueText.toIntOrNull() ?: return@FilledTonalButton
                    val newEffect = when (selectedEffectType) {
                        "ac_bonus" -> ItemEffect.AcBonus(value)
                        "attack_bonus" -> ItemEffect.AttackBonus(value)
                        "damage_bonus" -> ItemEffect.DamageBonus(value)
                        "save_bonus" -> ItemEffect.SavingThrowBonus(value)
                        "ability_bonus" -> ItemEffect.AbilityBonus(selectedEffectAbility, value)
                        "ability_override" -> ItemEffect.AbilityOverride(selectedEffectAbility, value.coerceIn(1, 30))
                        else -> return@FilledTonalButton
                    }
                    onEffectsChange(effects + newEffect)
                },
                enabled = effectValueText.toIntOrNull() != null,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
