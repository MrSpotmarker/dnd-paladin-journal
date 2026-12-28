package com.paladin.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paladin.app.model.Ability
import com.paladin.app.model.ChannelDivinityDetails
import com.paladin.app.model.DetailItem
import com.paladin.app.model.Skill
import com.paladin.app.ui.CharacterViewModel
import com.paladin.app.ui.components.AbilityBox
import com.paladin.app.ui.components.ActiveBuffsBanner
import com.paladin.app.ui.components.ChannelDivinityCard
import com.paladin.app.ui.components.CharacterHeader
import com.paladin.app.ui.components.ConditionsSection
import com.paladin.app.ui.components.DmOverrideDialog
import com.paladin.app.ui.components.EquippedWeaponsCard
import com.paladin.app.ui.components.HealthCard
import com.paladin.app.ui.components.LayOnHandsCard
import com.paladin.app.ui.components.LongRestDialog
import com.paladin.app.ui.components.ShortRestDialog
import com.paladin.app.ui.components.SkillsSection
import com.paladin.app.ui.components.SpellsAndSlotsSection
import com.paladin.app.ui.components.steed.FaithfulSteedCard
import com.paladin.app.ui.theme.ChaunteaGreen
import com.paladin.app.ui.theme.ChaunteaGreenBright
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.PaladinGoldBright
import com.paladin.app.ui.theme.SmiteBlue
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CombatDashboardScreen(
    viewModel: CharacterViewModel,
    modifier: Modifier = Modifier
) {
    val character by viewModel.character.collectAsState()
    val stats by viewModel.calculatedStats.collectAsState()
    val srdSpells by viewModel.srdSpells.collectAsState()

    var showShortRestDialog by remember { mutableStateOf(false) }
    var showLongRestDialog by remember { mutableStateOf(false) }
    var showDmOverrideDialog by remember { mutableStateOf(false) }
    var isSkillsExpanded by remember { mutableStateOf(false) }
    var concentrationCheck by remember { mutableStateOf<Triple<String, String, Int>?>(null) }

    LaunchedEffect(stats.activeBuffs) {
        val current = concentrationCheck
        if (current != null && stats.activeBuffs.none { it.id == current.first }) {
            concentrationCheck = null
        }
    }

    val allSpells = remember(srdSpells, character.customSpells) {
        srdSpells + character.customSpells
    }
    val alwaysPreparedMap = remember(character.level, character.oath, allSpells) {
        com.paladin.app.engine.CharacterStatsEngine.getAlwaysPreparedSpells(character.level, character.oath, allSpells)
    }
    val preparedSpells = remember(allSpells, character.preparedSpellIds, alwaysPreparedMap) {
        allSpells.filter { it.id in character.preparedSpellIds || it.id in alwaysPreparedMap }
    }
    val chaMod = stats.modifiers[Ability.CHARISMA] ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        CharacterHeader(
            character = character,
            stats = stats,
            onOpenOverrides = { showDmOverrideDialog = true },
            onOpenFeats = {
                val featLimit = com.paladin.app.model.FeatCatalog.getStandardFeatLimit(character.level, character.species)
                val props = buildList {
                    add("Talente (Feats)" to "${character.feats.size}/$featLimit")
                    add("Kampfstil" to (character.fightingStyle ?: "Keiner gewählt"))
                    add("Eigene Fähigkeiten" to if (character.customFeatures.isEmpty()) "Keine" else "${character.customFeatures.size}")
                }
                val benefits = buildList {
                    character.feats.forEach { add("Talent: $it") }
                    character.fightingStyle?.takeIf { it.isNotBlank() }?.let { add("Kampfstil: $it") }
                    character.customFeatures.forEach { add("Eigene Fähigkeit: $it") }
                }
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Talente, Kampfstil & Fähigkeiten",
                        subtitle = "Übersicht (Bearbeiten im Einstellungen-Tab)",
                        badge = "${character.feats.size}/$featLimit Feats",
                        icon = "✨",
                        description = "Dies ist eine schreibgeschützte Übersicht für den Spielbetrieb. Basisattribute, Fertigkeiten, Talente, Kampfstil, Waffenmeisterschaften und eigene Fähigkeiten kannst du im Tab 'Einstellungen' anpassen.",
                        keyProperties = props,
                        mechanicalBenefits = benefits
                    )
                )
            },
            onModifyInspiration = { delta -> viewModel.modifyHeroicInspiration(delta) },
            onShowInspirationDetail = {
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Heroische Inspiration",
                        subtitle = "Klassen- & Spezies-Regel",
                        badge = "Kernmechanik",
                        icon = "🎲",
                        description = "Wenn du Heroische Inspiration besitzt, kannst du sie ausgeben, um einen beliebigen W20-Wurf (Angriffswurf, Rettungswurf oder Attributswurf) zu wiederholen. Du musst das neue Würfelergebnis verwenden.\n\nDu kannst eine heroische Inspiration auch an einen verbündeten Charakter weitergeben.",
                        keyProperties = listOf(
                            "Aktueller Vorrat" to "${character.heroicInspirations}",
                            "Spezies" to character.species.displayName,
                            "Rast-Regeneration" to "${character.species.defaultInspirationsOnLongRest} (Mensch: Einfallsreich)"
                        ),
                        mechanicalBenefits = listOf(
                            "W20-Neu-Würfeln bei Fehlschlägen oder riskanten Situationen",
                            "Wird bei Rast automatisch auf den Spezies-Standard zurückgesetzt"
                        )
                    )
                )
            },
            onShowSpeciesDetail = {
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Spezies: ${character.species.displayName}",
                        subtitle = "Spezies",
                        badge = "${character.species.baseSpeedFt} ft Bewegung",
                        icon = "👤",
                        description = character.species.traitsDescription,
                        keyProperties = listOf(
                            "Basis-Bewegung" to "${character.species.baseSpeedFt} ft",
                            "Inspiration bei Rast" to "${character.species.defaultInspirationsOnLongRest}"
                        )
                    )
                )
            },
            onShowPassivePerceptionDetail = {
                val wisMod = stats.modifiers[Ability.WISDOM] ?: 0
                val isPercProficient = com.paladin.app.model.Skill.PERCEPTION in character.proficientSkills
                val percMod = stats.skillModifiers[com.paladin.app.model.Skill.PERCEPTION] ?: wisMod
                val props = buildList {
                    add("Basiswert" to "10")
                    add("Weisheit (WIS)" to Ability.formatModifier(wisMod))
                    if (isPercProficient) {
                        add("Übungsbonus (Wahrnehmung)" to "+${stats.proficiencyBonus}")
                    }
                    add("Gesamt" to "${stats.passivePerception}")
                }
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Passive Wahrnehmung",
                        subtitle = "Passive Perception",
                        badge = "Wert: ${stats.passivePerception}",
                        icon = "👁️",
                        description = "Deine Passive Wahrnehmung entspricht einem durchschnittlichen Wahrnehmungswurf (10 + Wahrnehmungs-Modifikator ${Ability.formatModifier(percMod)}). Der Spielleiter nutzt diesen Wert, um geheim zu prüfen, ob du versteckte Gefahren, Fallen oder schleichende Gegner bemerkst.",
                        keyProperties = props
                    )
                )
            },
            onShowSpellDcDetail = {
                val props = buildList {
                    add("Basiswert" to "8")
                    add("Übungsbonus (PB)" to "+${stats.proficiencyBonus}")
                    add("Charisma (CHA)" to Ability.formatModifier(chaMod))
                    if (character.dmOverrides.spellDcBonus != 0) {
                        val sign = if (character.dmOverrides.spellDcBonus > 0) "+" else ""
                        add("DM-Override Bonus" to "$sign${character.dmOverrides.spellDcBonus}")
                    }
                    add("Gesamt (Spell Save DC)" to "${stats.spellSaveDc}")
                    add("Zauberangriffsbonus" to Ability.formatModifier(stats.spellAttackBonus))
                }
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Zauber-Rettungswurf-DC",
                        subtitle = "Spell Save DC (Paladin • Charisma)",
                        badge = "DC ${stats.spellSaveDc}",
                        icon = "✨",
                        description = "Wenn einer deiner Zauber oder Klassenmerkmale ein Ziel zu einem Rettungswurf zwingt, muss der Gegner mindestens deinen Zauber-DC (${stats.spellSaveDc}) würfeln, um dem Effekt zu widerstehen oder ihn abzuschwächen.",
                        keyProperties = props
                    )
                )
            },
            onShowInitiativeDetail = {
                val dexMod = stats.modifiers[Ability.DEXTERITY] ?: 0
                val hasAlert = character.feats.any { it.contains("Alert", ignoreCase = true) }
                val props = buildList {
                    add("Geschicklichkeit (DEX)" to Ability.formatModifier(dexMod))
                    if (hasAlert) {
                        add("Talent: Alert (Wachsam)" to "+${stats.proficiencyBonus} (Übungsbonus)")
                    }
                    if (character.dmOverrides.initiativeBonus != 0) {
                        val sign = if (character.dmOverrides.initiativeBonus > 0) "+" else ""
                        add("DM-Override Bonus" to "$sign${character.dmOverrides.initiativeBonus}")
                    }
                    add("Gesamt-Initiative" to Ability.formatModifier(stats.initiative))
                }
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Initiative-Bonus",
                        subtitle = "Zugreihenfolge im Kampf",
                        badge = Ability.formatModifier(stats.initiative),
                        icon = "⚡",
                        description = "Zu Beginn eines Kampfes würfelst du einen W20 und addierst deinen Initiative-Bonus (${Ability.formatModifier(stats.initiative)}), um die Zugreihenfolge festzulegen.",
                        keyProperties = props
                    )
                )
            },
            onShowPbDetail = {
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Übungsbonus (PB)",
                        subtitle = "Proficiency Bonus • Stufe ${character.level}",
                        badge = "+${stats.proficiencyBonus}",
                        icon = "🎯",
                        description = "Dein Übungsbonus (+${stats.proficiencyBonus}) wird auf alle Angriffe mit geübten Waffen, geübte Fertigkeiten, geübte Rettungswürfe (Weisheit & Charisma) sowie deinen Zauber-DC und Zauberangriffsbonus addiert.",
                        keyProperties = listOf(
                            "Stufe 1–4" to "+2",
                            "Stufe 5–8" to "+3",
                            "Stufe 9–12" to "+4",
                            "Stufe 13–16" to "+5",
                            "Stufe 17–20" to "+6"
                        )
                    )
                )
            },
            onShowSpeedDetail = {
                val meters = "%.1f".format(stats.speedFt * 0.3)
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Bewegungsreichweite",
                        subtitle = "Speed • Spezies: ${character.species.displayName}",
                        badge = "${stats.speedFt} ft",
                        icon = "🏃",
                        description = "Du kannst dich in jedem deiner Züge bis zu ${stats.speedFt} ft (ca. $meters m) weit bewegen. Schwieriges Gelände kostet pro ft Bewegung das Doppelte.",
                        keyProperties = listOf(
                            "Basiswert" to "${character.species.baseSpeedFt} ft",
                            "Aktuell" to "${stats.speedFt} ft ($meters m)"
                        )
                    )
                )
            },
            onShowHitDiceDetail = {
                val conMod = stats.modifiers[Ability.CONSTITUTION] ?: 0
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Trefferwürfel (Hit Dice)",
                        subtitle = "Paladin (d10)",
                        badge = "${stats.remainingHitDice}/${stats.maxHitDice} frei",
                        icon = "🎲",
                        description = "Während einer Kurzen Rast kannst du verfügbare Trefferwürfel ausgeben, um jeweils 1d10 + CON (${Ability.formatModifier(conMod)}) Trefferpunkte zu heilen. Bei einer Langen Rast regenerierst du die Hälfte deiner maximalen Trefferwürfel (mindestens 1).",
                        keyProperties = listOf(
                            "Würfelart" to "d10",
                            "Verfügbar" to "${stats.remainingHitDice} / ${stats.maxHitDice}",
                            "Heilung pro Würfel" to "1d10 ${Ability.formatModifier(conMod)}"
                        )
                    )
                )
            }
        )

        // Active Buffs Banner (Shield of Faith, Bless, Sacred Weapon, etc.)
        if (stats.activeBuffs.isNotEmpty()) {
            ActiveBuffsBanner(
                activeBuffs = stats.activeBuffs,
                onDismissBuff = { viewModel.deactivateBuff(it) },
                onShowDetail = { buff ->
                    val spell = allSpells.find { it.id.equals(buff.id, ignoreCase = true) }
                    if (spell != null) {
                        viewModel.showDetail(DetailItem.SpellInfo(spell))
                    } else {
                        when (buff.id) {
                            "sacred_weapon" -> viewModel.showDetail(ChannelDivinityDetails.getSacredWeaponDetail(chaMod))
                            "vow_of_enmity" -> viewModel.showDetail(ChannelDivinityDetails.getVowOfEnmityDetail())
                            "divine_sense" -> viewModel.showDetail(ChannelDivinityDetails.getDivineSenseDetail())
                            else -> {
                                viewModel.showDetail(
                                    DetailItem.FeatureInfo(
                                        title = buff.name,
                                        subtitle = "Aktiver Effekt",
                                        icon = buff.icon,
                                        description = buff.effectSummary,
                                        mechanicalBenefits = listOf(buff.effectSummary)
                                    )
                                )
                            }
                        }
                    }
                }
            )
        }

        // Status-Zustände (Conditions Tracker)
        ConditionsSection(
            activeConditions = character.activeConditions,
            onToggleCondition = { viewModel.toggleCondition(it) },
            onRemoveCondition = { viewModel.removeCondition(it) },
            onCurePoisonLayOnHands = { viewModel.cureConditionLayOnHands(com.paladin.app.model.Condition.POISONED) },
            remainingLayOnHands = stats.remainingLayOnHands
        )

        // Konzentrations-Check Hinweis bei erlittenem Schaden
        concentrationCheck?.let { (buffId, spellName, dc) ->
            val conSave = stats.savingThrows[Ability.CONSTITUTION] ?: 0
            Surface(
                color = SmiteBlue.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SmiteBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "🧠 Konzentrations-Save (CON): DC $dc",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PaladinGoldBright
                        )
                        Text(
                            text = "Zauber: $spellName • Dein CON-Save: ${Ability.formatModifier(conSave)}",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { concentrationCheck = null },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Bestanden ✓", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.deactivateBuff(buffId)
                                concentrationCheck = null
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HealthRed),
                            border = BorderStroke(1.dp, HealthRed.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Verloren ✕", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Health Card
        HealthCard(
            currentHp = stats.currentHp,
            maxHp = stats.maxHp,
            tempHp = stats.tempHp,
            onTakeDamage = { amount ->
                viewModel.takeDamage(amount)
                val activeConc = stats.activeBuffs.firstOrNull { it.isConcentration }
                if (activeConc != null && amount > 0) {
                    val dc = maxOf(10, amount / 2)
                    concentrationCheck = Triple(activeConc.id, activeConc.name, dc)
                }
            },
            onHeal = { viewModel.heal(it) },
            onSetTempHp = { viewModel.setTempHp(it) },
            onShowDetail = {
                val conMod = stats.modifiers[Ability.CONSTITUTION] ?: 0
                val lvl1 = 10 + conMod
                val higherLvls = if (character.level > 1) (character.level - 1) * (6 + conMod) else 0
                val hasTough = character.feats.any { it.contains("Tough", ignoreCase = true) }
                val toughBonus = if (hasTough) character.level * 2 else 0
                val props = buildList {
                    add("Stufe 1 (10 + CON)" to "$lvl1 HP")
                    if (character.level > 1) {
                        add("Stufen 2–${character.level} (${character.level - 1} × (6 + CON))" to "+$higherLvls HP")
                    }
                    if (hasTough) {
                        add("Talent: Tough (2 × Stufe)" to "+$toughBonus HP")
                    }
                    if (character.maxHpManualAdjustment != 0) {
                        val sign = if (character.maxHpManualAdjustment > 0) "+" else ""
                        add("Manuelle Anpassung" to "$sign${character.maxHpManualAdjustment} HP")
                    }
                    if (character.dmOverrides.hpMaxBonus != 0) {
                        val sign = if (character.dmOverrides.hpMaxBonus > 0) "+" else ""
                        add("DM-Override Bonus" to "$sign${character.dmOverrides.hpMaxBonus} HP")
                    }
                    add("Maximale HP" to "${stats.maxHp} HP")
                    add("Aktuelle HP / Temp HP" to "${stats.currentHp} HP" + if (stats.tempHp > 0) " (+${stats.tempHp} Temp)" else "")
                }
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Trefferpunkte (HP)",
                        subtitle = "Zusammensetzung der maximalen HP",
                        badge = "${stats.currentHp}/${stats.maxHp} HP",
                        icon = "❤️",
                        description = "Über die Buttons +1 / +5 kannst du auch Werte über deinem Maximum eintragen (z. B. für temporäre Bonus-HP-Effekte). Tippe auf die HP-Zahl, um klassische Temporäre HP zu verwalten.",
                        keyProperties = props
                    )
                )
            }
        )

        // Equipped Weapons & Attacks Card mit Smite-Rechner & Extra Attack
        EquippedWeaponsCard(
            attacks = stats.attacks,
            spellSlots = stats.spellSlots,
            preparedSpells = preparedSpells,
            attacksPerAction = stats.attacksPerAction,
            canUseFreeSmite = character.level >= 2 && !character.freeDivineSmiteUsed,
            onUseSlot = { viewModel.useSpellSlot(it) },
            onTriggerSmite = { smite, slotLevel ->
                if (smite.isConcentration) {
                    viewModel.toggleBuff(
                        buffId = smite.id,
                        isConcentration = true,
                        slotLevelToConsume = slotLevel
                    )
                } else {
                    viewModel.useSpellSlot(slotLevel)
                }
            },
            onUseFreeSmite = { viewModel.useFreeDivineSmite() },
            onShowDetail = { viewModel.showDetail(it) }
        )

        // Stufe 5: Treues Reittier (Faithful Steed)
        if (character.level >= 5) {
            FaithfulSteedCard(
                isSummoned = character.isSteedSummoned,
                freeUsageUsed = character.freeFindSteedUsed,
                currentHp = stats.steedCurrentHp,
                maxHp = stats.steedMaxHp,
                steedAc = stats.steedAc,
                spellAttackBonus = stats.spellAttackBonus,
                spellSaveDc = stats.spellSaveDc,
                creatureType = character.steedCreatureType,
                isSpecialUsed = character.steedSpecialUsed,
                spellSlots = stats.spellSlots,
                onSummonFree = { viewModel.summonSteedFree() },
                onSummonWithSlot = { viewModel.summonSteedWithSlot(it) },
                onDismissSteed = { viewModel.dismissSteed() },
                onUpdateHp = { current, maxOverride -> viewModel.updateSteedHp(current, maxOverride) },
                onSelectCreatureType = { viewModel.setSteedCreatureType(it) },
                onToggleSpecialUsed = { viewModel.toggleSteedSpecialUsed() },
                onShowDetail = { viewModel.showDetail(it) }
            )
        }

        // Unified Spells & Spell Slots Section
        SpellsAndSlotsSection(
            spellSlots = stats.spellSlots,
            preparedSpells = preparedSpells,
            maxPrepared = stats.maxPreparedSpells,
            activeBuffIds = character.activeBuffIds,
            chaMod = chaMod,
            alwaysPreparedIds = alwaysPreparedMap.keys,
            canUseFreeSmite = character.level >= 2 && !character.freeDivineSmiteUsed,
            onUseFreeSmite = { viewModel.useFreeDivineSmite() },
            onUseSlot = { viewModel.useSpellSlot(it) },
            onRestoreSlot = { viewModel.restoreSpellSlot(it) },
            onToggleBuff = { buffId, isConcentration, slotToConsume ->
                viewModel.toggleBuff(buffId, isConcentration, slotToConsume)
            },
            onCastInstant = { spellId, slotLevel ->
                viewModel.castInstantSpell(spellId, slotLevel)
            },
            onShowDetail = { viewModel.showDetail(it) }
        )

        // Channel Divinity (Level 3+)
        if (stats.maxChannelDivinity > 0) {
            val canRegainSpellSlot = stats.spellSlots.any { it.usedSlots > 0 }
            ChannelDivinityCard(
                remaining = stats.remainingChannelDivinity,
                maxUses = stats.maxChannelDivinity,
                oath = character.oath,
                chaMod = chaMod,
                spellSaveDc = stats.spellSaveDc,
                characterLevel = character.level,
                activeBuffIds = character.activeBuffIds,
                canRegainSpellSlot = canRegainSpellSlot,
                onUse = { viewModel.useChannelDivinity() },
                onRestore = { viewModel.restoreChannelDivinity() },
                onToggleBuff = { buffId, consumesCharge ->
                    viewModel.toggleBuff(
                        buffId = buffId,
                        isConcentration = false,
                        consumesChannelDivinity = consumesCharge
                    )
                },
                onHarnessDivinePower = {
                    viewModel.harnessDivinePower()
                },
                onShowDetail = { viewModel.showDetail(it) }
            )
        }

        // Lay on Hands Card
        LayOnHandsCard(
            remaining = stats.remainingLayOnHands,
            maxPool = stats.maxLayOnHands,
            onUse = { amount, healSelf -> viewModel.useLayOnHands(amount, healSelf) },
            onCureCondition = { viewModel.cureConditionLayOnHands() },
            onShowDetail = {
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Handauflegen (Lay on Hands)",
                        subtitle = "Klassenmerkmal Paladin (Stufe 1)",
                        badge = "Bonus-Aktion",
                        icon = "💚",
                        keyProperties = listOf(
                            "Aktionstyp" to "Bonus-Aktion",
                            "Reichweite" to "Berührung",
                            "Pool-Größe" to "${stats.maxLayOnHands} HP (5 x Stufe ${character.level})",
                            "Erholung" to "Lange Rast"
                        ),
                        mechanicalBenefits = listOf(
                            "Heilung: Beliebige Anzahl Trefferpunkte aus deinem Pool (aktuell noch ${stats.remainingLayOnHands} HP) auf eine berührte Kreatur übertragen.",
                            "Vergiftung heilen: 5 Trefferpunkte aus dem Pool aufwenden, um den Zustand 'Vergiftet' (Poisoned) bei einer Kreatur zu heilen."
                        ),
                        description = "Deine gesegnete Berührung lindert Wunden und vertreibt Gifte. Handauflegen wird als Bonus-Aktion ausgeführt, sodass du im selben Zug noch mit deiner Waffe angreifen oder einen Zauber wirken kannst!"
                    )
                )
            }
        )

        // Ability Scores & Saves Header with Edit & Expand buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Attribute & Rettungswürfe",
                style = MaterialTheme.typography.titleSmall,
                color = PaladinGold,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Expand/Collapse Skills Button (read-only im Kampf-Screen)
                FilledTonalButton(
                    onClick = { isSkillsExpanded = !isSkillsExpanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = if (isSkillsExpanded) "▲ Skills" else "▼ Skills (${character.proficientSkills.size}⭐)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (stats.hasAuraOfProtection) {
            val showAuraOfProtectionDetail = {
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Schutz-Aura (Aura of Protection)",
                        subtitle = "Klassenmerkmal Paladin (Stufe 6)",
                        badge = "+${stats.auraOfProtectionBonus} • ${stats.auraRangeFt} ft",
                        icon = "✨",
                        description = "Du und verbündete Kreaturen innerhalb von ${stats.auraRangeFt} ft um dich herum erhalten einen Bonus in Höhe deines Charisma-Modifikators (mindestens +1) auf alle Rettungswürfe. Die Aura ist nur aktiv, solange du bei Bewusstsein bist.",
                        keyProperties = listOf(
                            "Bonus" to "+${stats.auraOfProtectionBonus} (CHA-Mod, min. +1)",
                            "Reichweite" to "${stats.auraRangeFt} ft",
                            "Bedingung" to "Bei Bewusstsein (nicht bewusstlos)"
                        )
                    )
                )
            }
            Surface(
                color = PaladinGold.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PaladinGold.copy(alpha = 0.5f)),
                modifier = Modifier.combinedClickable(
                    onClick = showAuraOfProtectionDetail,
                    onLongClick = showAuraOfProtectionDetail
                )
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "✨ Schutz-Aura (Aura of Protection) aktiv • Reichweite: ${stats.auraRangeFt} ft.",
                        color = PaladinGoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "+${stats.auraOfProtectionBonus} auf ALLE Rettungswürfe (für dich & Verbündete in ${stats.auraRangeFt} ft.)",
                        color = TextPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (stats.hasAuraOfCourage) {
            val showAuraOfCourageDetail = {
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "Aura des Mutes (Aura of Courage)",
                        subtitle = "Klassenmerkmal Paladin (Stufe 10)",
                        badge = "${stats.auraRangeFt} ft",
                        icon = "🦁",
                        description = "Solange du bei Bewusstsein bist, können weder du noch Verbündete innerhalb von ${stats.auraRangeFt} ft um dich herum verängstigt (Frightened) werden.",
                        keyProperties = listOf(
                            "Schutz" to "Immunität gegen Verängstigt (Frightened)",
                            "Reichweite" to "${stats.auraRangeFt} ft",
                            "Bedingung" to "Bei Bewusstsein (nicht bewusstlos)"
                        )
                    )
                )
            }
            Surface(
                color = ChaunteaGreen.copy(alpha = 0.20f),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ChaunteaGreenBright.copy(alpha = 0.6f)),
                modifier = Modifier.combinedClickable(
                    onClick = showAuraOfCourageDetail,
                    onLongClick = showAuraOfCourageDetail
                )
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "🦁 Aura des Mutes (Aura of Courage) aktiv • ${stats.auraRangeFt} ft.",
                        color = ChaunteaGreenBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Du und Verbündete in ${stats.auraRangeFt} ft. können nicht verängstigt (Frightened) werden!",
                        color = TextPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        val hasBless = character.activeBuffIds.any { it.equals("srd_bless", ignoreCase = true) || it.equals("bless", ignoreCase = true) }
        if (hasBless) {
            Surface(
                color = PaladinGold.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PaladinGold.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "✨ Segen (Bless) aktiv (+1d4 auf ALLE Rettungswürfe & Angriffe)",
                    color = PaladinGoldBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Ability.entries.forEach { ability ->
                val score = stats.effectiveAbilities.getScore(ability)
                val mod = stats.modifiers[ability] ?: 0
                val save = stats.savingThrows[ability] ?: 0
                val isProf = ability in stats.savingThrowProficiencies
                val showDetailAction = {
                    viewModel.showDetail(
                        DetailItem.AbilityInfo(
                            ability = ability,
                            score = score,
                            modifier = mod,
                            isSaveProficient = isProf,
                            saveBonus = save
                        )
                    )
                }
                AbilityBox(
                    ability = ability,
                    score = score,
                    mod = mod,
                    save = save,
                    isProficientSave = isProf,
                    onClick = showDetailAction,
                    onLongClick = showDetailAction,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Expanded Skills & Checks breakdown (read-only im Spielbetrieb; Bearbeiten im Settings-Tab)
        SkillsSection(
            isExpanded = isSkillsExpanded,
            skillModifiers = stats.skillModifiers,
            proficientSkills = character.proficientSkills,
            expertiseSkills = character.expertiseSkills,
            onShowSkillDetail = { skill ->
                val abilityMod = stats.modifiers[skill.ability] ?: 0
                val totalMod = stats.skillModifiers[skill] ?: abilityMod
                val isExp = skill in character.expertiseSkills
                val isProf = skill in character.proficientSkills
                val trainingLabel = when {
                    isExp -> "Expertise (+${stats.proficiencyBonus * 2})"
                    isProf -> "Geübt (+${stats.proficiencyBonus})"
                    else -> "Ungeübt (+0)"
                }
                val skillDesc = when (skill) {
                    Skill.ATHLETICS -> "Klettern, Springen, Schwimmen, Ringen und kraftvolle körperliche Anstrengungen."
                    Skill.ACROBATICS -> "Gleichgewicht halten, Rollen, Salti und geschickte Ausweichmanöver."
                    Skill.SLEIGHT_OF_HAND -> "Taschendiebstahl, geschicktes Manipulieren kleiner Objekte oder Verstecken von Gegenständen."
                    Skill.STEALTH -> "Leises Schleichen, Verstecken und unentdecktes Bewegen."
                    Skill.ARCANA -> "Wissen über Zauber, magische Gegenstände, Ebenen der Existenz und arkane Traditionen."
                    Skill.HISTORY -> "Wissen über historische Ereignisse, Legenden, Königreiche und alte Kriege."
                    Skill.INVESTIGATION -> "Hinweise kombinieren, Verstecke finden und Rätsel oder Mechanismen durchschauen."
                    Skill.NATURE -> "Wissen über Gelände, Pflanzen, Tiere, Wetter und natürliche Zyklen."
                    Skill.RELIGION -> "Wissen über Götter, Rituale, Gebete, heilige Symbole und Kulte."
                    Skill.ANIMAL_HANDLING -> "Tiere beruhigen, lenken oder deren Absichten einschätzen."
                    Skill.INSIGHT -> "Die wahren Absichten, Gefühle oder Lügen einer Person erkennen."
                    Skill.MEDICINE -> "Wunden versorgen, Krankheiten einschätzen oder Todesursachen bestimmen."
                    Skill.PERCEPTION -> "Versteckte Gefahren, Geräusche, Details oder Gegner in der Umgebung bemerken."
                    Skill.SURVIVAL -> "Spuren lesen, jagen, navigieren und Gefahren in der Wildnis überleben."
                    Skill.DECEPTION -> "Lügen, Täuschung, Verkleidung und irreführende Behauptungen."
                    Skill.INTIMIDATION -> "Gegenüber durch Drohungen, Präsenz oder Entschlossenheit einschüchtern."
                    Skill.PERFORMANCE -> "Publikum durch Musik, Tanz, Schauspiel oder Redekunst unterhalten."
                    Skill.PERSUASION -> "Andere durch Diplomatie, Höflichkeit oder gute Argumente überzeugen."
                }
                viewModel.showDetail(
                    DetailItem.FeatureInfo(
                        title = "${skill.displayName} (${skill.ability.abbreviation})",
                        subtitle = "Fertigkeit",
                        badge = Ability.formatModifier(totalMod),
                        icon = "🎲",
                        description = skillDesc,
                        keyProperties = listOf(
                            "Attribut (${skill.ability.displayName})" to Ability.formatModifier(abilityMod),
                            "Ausbildung" to trainingLabel,
                            "Gesamtbonus" to Ability.formatModifier(totalMod)
                        )
                    )
                )
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Rest Action Buttons (at bottom of screen)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { showShortRestDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardHighlight, contentColor = TextPrimary),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("☕ Kurze Rast", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Button(
                onClick = { showLongRestDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PaladinGold, contentColor = DarkNavyBackground),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("🏕️ Lange Rast", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }

    if (showShortRestDialog) {
        val conMod = stats.modifiers[Ability.CONSTITUTION] ?: 0
        ShortRestDialog(
            remainingHitDice = stats.remainingHitDice,
            conMod = conMod,
            onDismiss = { showShortRestDialog = false },
            onConfirm = { diceSpent, healedHp ->
                viewModel.performShortRest(diceSpent, healedHp)
                showShortRestDialog = false
            }
        )
    }

    if (showLongRestDialog) {
        LongRestDialog(
            level = character.level,
            onDismiss = { showLongRestDialog = false },
            onConfirm = {
                viewModel.performLongRest()
                showLongRestDialog = false
            }
        )
    }

    if (showDmOverrideDialog) {
        DmOverrideDialog(
            currentOverrides = character.dmOverrides,
            onDismiss = { showDmOverrideDialog = false },
            onSave = { overrides ->
                viewModel.updateDmOverrides(overrides)
                showDmOverrideDialog = false
            }
        )
    }
}
