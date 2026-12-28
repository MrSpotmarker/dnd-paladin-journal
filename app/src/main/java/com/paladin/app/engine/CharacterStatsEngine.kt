package com.paladin.app.engine

import com.paladin.app.model.Ability
import com.paladin.app.model.AbilityScores
import com.paladin.app.model.ActiveBuffInfo
import com.paladin.app.model.ArmorClassElement
import com.paladin.app.model.ArmorType
import com.paladin.app.model.AttackInfo
import com.paladin.app.model.CalculatedStats
import com.paladin.app.model.CharacterSheet
import com.paladin.app.model.Item
import com.paladin.app.model.ItemEffect
import com.paladin.app.model.ItemType
import com.paladin.app.model.PaladinProgression
import com.paladin.app.model.PaladinSubclass
import com.paladin.app.model.Skill
import com.paladin.app.model.Spell
import com.paladin.app.model.SpellSlotState
import kotlin.math.max
import kotlin.math.min

object CharacterStatsEngine {

    fun calculate(character: CharacterSheet, allSpells: List<Spell> = emptyList()): CalculatedStats {
        val level = character.level.coerceIn(1, 20)
        val pb = calculateProficiencyBonus(level)

        // 1. Attributswerte berechnen (Basis -> Items -> DM Overrides)
        val effectiveAbilities = calculateEffectiveAbilities(character)
        val modifiers = Ability.entries.associateWith { ability ->
            Ability.calculateModifier(effectiveAbilities.getScore(ability))
        }

        val strMod = modifiers[Ability.STRENGTH] ?: 0
        val dexMod = modifiers[Ability.DEXTERITY] ?: 0
        val conMod = modifiers[Ability.CONSTITUTION] ?: 0
        val chaMod = modifiers[Ability.CHARISMA] ?: 0

        // 2. Max HP
        val baseLvl1Hp = 10 + conMod
        val higherLvlHp = if (level > 1) (level - 1) * (6 + conMod) else 0
        val toughBonus = if (character.feats.any { it.contains("Tough", ignoreCase = true) }) level * 2 else 0
        val maxHp = max(1, baseLvl1Hp + higherLvlHp + toughBonus + character.maxHpManualAdjustment + character.dmOverrides.hpMaxBonus)

        // 3. Rüstungsklasse (AC)
        val (ac, acBreakdown, acElements) = calculateArmorClass(character, dexMod)

        // 4. Rettungswürfe & Aura of Protection (Level 6+) & Item-Boni
        val savingThrowProficiencies = setOf(Ability.WISDOM, Ability.CHARISMA)
        val hasAura = PaladinProgression.hasAuraOfProtection(level)
        val auraBonus = if (hasAura) max(1, chaMod) else 0
        val itemSavingThrowBonus = character.inventory
            .filter { it.isEquipped && (!it.requiresAttunement || it.isAttuned) }
            .flatMap { it.effects }
            .filterIsInstance<ItemEffect.SavingThrowBonus>()
            .sumOf { it.bonus }
        val savingThrows = Ability.entries.associateWith { ability ->
            val mod = modifiers[ability] ?: 0
            val profBonus = if (ability in savingThrowProficiencies) pb else 0
            mod + profBonus + auraBonus + itemSavingThrowBonus + character.dmOverrides.savingThrowBonus
        }

        // 5. Fertigkeiten (Skills) inkl. Expertise (2x Übungsbonus)
        val skillModifiers = Skill.entries.associateWith { skill ->
            val mod = modifiers[skill.ability] ?: 0
            val profBonus = when {
                skill in character.expertiseSkills -> pb * 2
                skill in character.proficientSkills -> pb
                else -> 0
            }
            mod + profBonus
        }
        val passivePerception = 10 + (skillModifiers[Skill.PERCEPTION] ?: 0)

        // 6. Zaubersprüche & Slots (2024 Regeln)
        val spellSaveDc = 8 + pb + chaMod + character.dmOverrides.spellDcBonus
        val spellAttackBonus = pb + chaMod
        val maxPreparedSpells = getPreparedSpellsForLevel(level)
        val spellSlots = getSpellSlotsForLevel(level, character.spellSlotUsages)

        // 7. Ressourcen: Lay on Hands & Channel Divinity
        val maxLayOnHands = level * 5
        val remainingLayOnHands = max(0, maxLayOnHands - character.layOnHandsUsed)

        val maxChannelDivinity = when {
            level >= 11 -> 3
            level >= 3 -> 2
            else -> 0
        }
        val remainingChannelDivinity = max(0, maxChannelDivinity - character.channelDivinityUsed)

        // 8. Hit Dice
        val maxHitDice = level
        val remainingHitDice = max(0, maxHitDice - character.hitDiceUsed)

        // 9. Inventar, Gewicht & Angriffe
        val totalWeight = character.inventory.sumOf { it.weightLbs * it.quantity }
        val carryCapacity = (effectiveAbilities.strength * 15).toDouble()

        val attacksPerAction = if (PaladinProgression.hasExtraAttack(level)) 2 else 1
        val hasRadiantStrikes = PaladinProgression.hasRadiantStrikes(level)
        val steedSpellLevel = character.steedCastSlotLevel.coerceIn(2, 5)
        val steedMaxHp = character.steedMaxHpOverride ?: (5 + 10 * steedSpellLevel)
        val steedAc = 10 + steedSpellLevel
        val steedCurrentHp = character.steedCurrentHp ?: steedMaxHp

        val attacks = character.inventory
            .filter { it.type == ItemType.WEAPON && it.isEquipped }
            .map { weapon ->
                calculateAttack(
                    weapon = weapon,
                    pb = pb,
                    strMod = strMod,
                    dexMod = dexMod,
                    chaMod = chaMod,
                    masteredWeapons = character.masteredWeaponNames,
                    fightingStyle = character.fightingStyle,
                    feats = character.feats,
                    activeBuffIds = character.activeBuffIds,
                    hasRadiantStrikes = hasRadiantStrikes
                )
            }

        val hasAlert = character.feats.any { it.contains("Alert", ignoreCase = true) }
        val alertBonus = if (hasAlert) pb else 0
        val initiative = dexMod + alertBonus + character.dmOverrides.initiativeBonus

        val activeBuffList = mutableListOf<ActiveBuffInfo>()
        if (character.activeBuffIds.any { it.equals("srd_shield_of_faith", ignoreCase = true) || it.equals("shield_of_faith", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_shield_of_faith", "Shield of Faith (Glaubensschild)", "🛡️", "+2 Rüstungsklasse (AC)", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_bless", ignoreCase = true) || it.equals("bless", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_bless", "Bless (Segen)", "✨", "+1d4 auf Angriffe & Rettungswürfe", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_divine_favor", ignoreCase = true) || it.equals("divine_favor", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_divine_favor", "Divine Favor (Göttliche Gunst)", "⚔️", "+1d4 Gleißender Schaden", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_heroism", ignoreCase = true) || it.equals("heroism", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_heroism", "Heroism (Heldenmut)", "🦁", "Immunität Furcht, +${max(1, chaMod)} Temp-HP/Runde", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_compelled_duel", ignoreCase = true) || it.equals("compelled_duel", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_compelled_duel", "Compelled Duel (Erzwungenes Duell)", "🤺", "Ziel an dich gebunden", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_protection_from_evil_and_good", ignoreCase = true) || it.equals("protection_from_evil_and_good", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_protection_from_evil_and_good", "Protection from Evil & Good", "🛡️", "Unholde/Untote haben Nachteil", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_searing_smite", ignoreCase = true) || it.equals("searing_smite", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_searing_smite", "Searing Smite", "🔥", "+1d6 Feuerschaden & Brand", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_wrathful_smite", ignoreCase = true) || it.equals("wrathful_smite", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_wrathful_smite", "Wrathful Smite", "👻", "+1d6 Psychisch & Furcht", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_thunderous_smite", ignoreCase = true) || it.equals("thunderous_smite", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_thunderous_smite", "Thunderous Smite", "🌩️", "+2d6 Donner & Stoß/Prone", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_shining_smite", ignoreCase = true) || it.equals("shining_smite", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_shining_smite", "Shining Smite", "✨", "+2d6 Radiant & Blinded/Licht", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_blinding_smite", ignoreCase = true) || it.equals("blinding_smite", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_blinding_smite", "Blinding Smite", "☀️", "+3d8 Radiant & Blinded", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("srd_detect_magic", ignoreCase = true) || it.equals("detect_magic", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("srd_detect_magic", "Detect Magic (Magie entdecken)", "🔮", "Auren innerhalb 30ft spürbar", isConcentration = true))
        }
        if (character.activeBuffIds.any { it.equals("sacred_weapon", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("sacred_weapon", "Heilige Waffe (Sacred Weapon)", "🌟", "+${max(1, chaMod)} Waffen-Angriffsbonus, 20ft Licht", isConcentration = false))
        }
        if (character.activeBuffIds.any { it.equals("vow_of_enmity", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("vow_of_enmity", "Gelübde der Feindschaft (Vow of Enmity)", "🎯", "Vorteil auf Angriffe", isConcentration = false))
        }
        if (character.activeBuffIds.any { it.equals("divine_sense", ignoreCase = true) }) {
            activeBuffList.add(ActiveBuffInfo("divine_sense", "Göttliches Gespür (Divine Sense)", "👁️", "Spürt Himmlische, Unholde & Untote (60ft)", isConcentration = false))
        }

        // Dynamische Auflösung aller übrigen aktiven Zauber aus dem Katalog (z. B. Haste, Aura of Vitality, Hunter's Mark)
        if (allSpells.isNotEmpty()) {
            character.activeBuffIds.forEach { buffId ->
                if (activeBuffList.none { it.id.equals(buffId, ignoreCase = true) }) {
                    val spell = allSpells.firstOrNull { it.id.equals(buffId, ignoreCase = true) }
                    if (spell != null) {
                        val summary = if (spell.description.length > 85) {
                            spell.description.take(85) + "…"
                        } else {
                            spell.description
                        }
                        activeBuffList.add(
                            ActiveBuffInfo(
                                id = spell.id,
                                name = spell.name,
                                icon = if (spell.isConcentration) "🔮" else "✨",
                                effectSummary = summary,
                                isConcentration = spell.isConcentration
                            )
                        )
                    }
                }
            }
        }

        val auraRangeFt = PaladinProgression.getAuraRadiusFt(level)
        val hasAuraOfCourage = PaladinProgression.hasAuraOfCourage(level)

        return CalculatedStats(
            proficiencyBonus = pb,
            effectiveAbilities = effectiveAbilities,
            modifiers = modifiers,
            armorClass = ac,
            armorClassBreakdown = acBreakdown,
            armorClassElements = acElements,
            maxHp = maxHp,
            currentHp = character.currentHp,
            tempHp = character.tempHp,
            remainingHitDice = remainingHitDice,
            maxHitDice = maxHitDice,
            maxLayOnHands = maxLayOnHands,
            remainingLayOnHands = remainingLayOnHands,
            maxChannelDivinity = maxChannelDivinity,
            remainingChannelDivinity = remainingChannelDivinity,
            savingThrows = savingThrows,
            savingThrowProficiencies = savingThrowProficiencies,
            hasAuraOfProtection = hasAura,
            auraOfProtectionBonus = auraBonus,
            auraRangeFt = auraRangeFt,
            hasAuraOfCourage = hasAuraOfCourage,
            skillModifiers = skillModifiers,
            passivePerception = passivePerception,
            spellSaveDc = spellSaveDc,
            spellAttackBonus = spellAttackBonus,
            maxPreparedSpells = maxPreparedSpells,
            spellSlots = spellSlots,
            totalWeightLbs = totalWeight,
            carryCapacityLbs = carryCapacity,
            attacks = attacks,
            initiative = initiative,
            speedFt = character.species.baseSpeedFt,
            hasDmOverrides = character.dmOverrides.isActive,
            activeBuffs = activeBuffList,
            activeConditions = character.activeConditions,
            attacksPerAction = attacksPerAction,
            hasRadiantStrikes = hasRadiantStrikes,
            steedHp = steedMaxHp,
            steedCurrentHp = steedCurrentHp,
            steedMaxHp = steedMaxHp,
            steedAc = steedAc
        )
    }

    fun calculateProficiencyBonus(level: Int): Int = (level - 1) / 4 + 2

    private fun calculateEffectiveAbilities(character: CharacterSheet): AbilityScores {
        var scores = character.baseAbilityScores

        // Item-Effekte (Overrides zuerst, dann Boni)
        character.inventory.filter { it.isEquipped && (!it.requiresAttunement || it.isAttuned) }
            .forEach { item ->
                item.effects.forEach { effect ->
                    when (effect) {
                        is ItemEffect.AbilityOverride -> {
                            val current = scores.getScore(effect.ability)
                            if (effect.score > current) {
                                scores = scores.withScore(effect.ability, effect.score)
                            }
                        }
                        is ItemEffect.AbilityBonus -> {
                            val current = scores.getScore(effect.ability)
                            scores = scores.withScore(effect.ability, current + effect.bonus)
                        }
                        else -> Unit
                    }
                }
            }

        // DM Overrides anwenden
        character.dmOverrides.abilityOverrides.forEach { (ability, overrideVal) ->
            scores = scores.withScore(ability, overrideVal)
        }
        character.dmOverrides.abilityBonuses.forEach { (ability, bonus) ->
            val current = scores.getScore(ability)
            scores = scores.withScore(ability, current + bonus)
        }

        return scores
    }

    private fun calculateArmorClass(character: CharacterSheet, dexMod: Int): Triple<Int, String, List<ArmorClassElement>> {
        if (character.dmOverrides.acOverride != null) {
            val overrideVal = character.dmOverrides.acOverride
            val element = ArmorClassElement(
                name = "DM Fester Override",
                value = "$overrideVal",
                detail = "Vom Spielleiter fest vorgegebener Wert",
                icon = "⚡"
            )
            return Triple(overrideVal, "DM Override ($overrideVal)", listOf(element))
        }

        val equippedArmor = character.inventory.firstOrNull { it.type == ItemType.ARMOR && it.isEquipped }
        val equippedShield = character.inventory.firstOrNull { it.type == ItemType.SHIELD && it.isEquipped }

        var baseAc: Int
        val breakdownParts = mutableListOf<String>()
        val elements = mutableListOf<ArmorClassElement>()

        if (equippedArmor != null) {
            when (equippedArmor.armorType) {
                ArmorType.HEAVY -> {
                    baseAc = equippedArmor.baseAc
                    breakdownParts.add("${equippedArmor.name} ($baseAc)")
                    elements.add(
                        ArmorClassElement(
                            name = equippedArmor.name,
                            value = "$baseAc",
                            detail = "Schwere Rüstung (Basis-RK)",
                            icon = "🛡️"
                        )
                    )
                }
                ArmorType.MEDIUM -> {
                    val cappedDex = min(2, dexMod)
                    baseAc = equippedArmor.baseAc + cappedDex
                    breakdownParts.add("${equippedArmor.name} (${equippedArmor.baseAc}) + DEX max 2 ($cappedDex)")
                    elements.add(
                        ArmorClassElement(
                            name = equippedArmor.name,
                            value = "${equippedArmor.baseAc}",
                            detail = "Mittlere Rüstung (Basis-RK)",
                            icon = "🛡️"
                        )
                    )
                    elements.add(
                        ArmorClassElement(
                            name = "Geschicklichkeit (DEX)",
                            value = if (cappedDex >= 0) "+$cappedDex" else "$cappedDex",
                            detail = "Modifikator (bei mittlerer Rüstung max. +2)",
                            icon = "💨"
                        )
                    )
                }
                ArmorType.LIGHT -> {
                    baseAc = equippedArmor.baseAc + dexMod
                    breakdownParts.add("${equippedArmor.name} (${equippedArmor.baseAc}) + DEX ($dexMod)")
                    elements.add(
                        ArmorClassElement(
                            name = equippedArmor.name,
                            value = "${equippedArmor.baseAc}",
                            detail = "Leichte Rüstung (Basis-RK)",
                            icon = "🛡️"
                        )
                    )
                    elements.add(
                        ArmorClassElement(
                            name = "Geschicklichkeit (DEX)",
                            value = if (dexMod >= 0) "+$dexMod" else "$dexMod",
                            detail = "Voller Geschicklichkeits-Modifikator",
                            icon = "💨"
                        )
                    )
                }
                else -> {
                    baseAc = 10 + dexMod
                    breakdownParts.add("Ohne Rüstung (10 + DEX $dexMod)")
                    elements.add(
                        ArmorClassElement(
                            name = "Ohne Rüstung",
                            value = "10",
                            detail = "Basis-Wert aller Kreaturen",
                            icon = "🛡️"
                        )
                    )
                    if (dexMod != 0) {
                        elements.add(
                            ArmorClassElement(
                                name = "Geschicklichkeit (DEX)",
                                value = if (dexMod >= 0) "+$dexMod" else "$dexMod",
                                detail = "Geschicklichkeits-Modifikator",
                                icon = "💨"
                            )
                        )
                    }
                }
            }
        } else {
            baseAc = 10 + dexMod
            breakdownParts.add("Ohne Rüstung (10 + DEX $dexMod)")
            elements.add(
                ArmorClassElement(
                    name = "Ohne Rüstung",
                    value = "10",
                    detail = "Basis-Wert aller Kreaturen",
                    icon = "🛡️"
                )
            )
            if (dexMod != 0) {
                elements.add(
                    ArmorClassElement(
                        name = "Geschicklichkeit (DEX)",
                        value = if (dexMod >= 0) "+$dexMod" else "$dexMod",
                        detail = "Geschicklichkeits-Modifikator",
                        icon = "💨"
                    )
                )
            }
        }

        if (equippedShield != null) {
            val shieldBonus = if (equippedShield.baseAc > 0) equippedShield.baseAc else 2
            baseAc += shieldBonus
            breakdownParts.add("${equippedShield.name} (+$shieldBonus)")
            elements.add(
                ArmorClassElement(
                    name = equippedShield.name,
                    value = "+$shieldBonus",
                    detail = "Ausgerüsteter Schild",
                    icon = "🛡️"
                )
            )
        }

        // Item-Boni (+1 Rings, Cloaks, Shields etc.)
        character.inventory.filter { it.isEquipped && (!it.requiresAttunement || it.isAttuned) }
            .forEach { item ->
                item.effects.forEach { effect ->
                    if (effect is ItemEffect.AcBonus) {
                        baseAc += effect.bonus
                        breakdownParts.add("${item.name} (+${effect.bonus})")
                        elements.add(
                            ArmorClassElement(
                                name = item.name,
                                value = "+${effect.bonus}",
                                detail = "Magischer Bonus",
                                icon = "💍"
                            )
                        )
                    }
                }
            }

        if (character.dmOverrides.acBonus != 0) {
            baseAc += character.dmOverrides.acBonus
            val dmBonusText = if (character.dmOverrides.acBonus >= 0) "+${character.dmOverrides.acBonus}" else "${character.dmOverrides.acBonus}"
            breakdownParts.add("DM Bonus ($dmBonusText)")
            elements.add(
                ArmorClassElement(
                    name = "DM Bonus",
                    value = dmBonusText,
                    detail = "Spielleiter Modifikator",
                    icon = "⚡"
                )
            )
        }

        // Defense Fighting Style (+1 AC wenn Rüstung getragen wird)
        val hasDefense = character.fightingStyle?.equals("Defense", ignoreCase = true) == true ||
                character.feats.any { it.contains("Defense", ignoreCase = true) }
        if (hasDefense && equippedArmor != null) {
            baseAc += 1
            breakdownParts.add("Defense (+1)")
            elements.add(
                ArmorClassElement(
                    name = "Kampfstil: Verteidigung (Defense)",
                    value = "+1",
                    detail = "Paladin-Kampfstil (+1 RK beim Tragen von Rüstung)",
                    icon = "⚔️"
                )
            )
        }

        // Aktiver Zauber-Buff: Shield of Faith (+2 AC)
        val hasShieldOfFaith = character.activeBuffIds.any {
            it.equals("srd_shield_of_faith", ignoreCase = true) || it.equals("shield_of_faith", ignoreCase = true)
        }
        if (hasShieldOfFaith) {
            baseAc += 2
            breakdownParts.add("Shield of Faith (+2)")
            elements.add(
                ArmorClassElement(
                    name = "Shield of Faith (Glaubensschild)",
                    value = "+2",
                    detail = "Aktiver Paladin-Zauber (Konzentration)",
                    icon = "✨"
                )
            )
        }

        return Triple(baseAc, breakdownParts.joinToString(" + "), elements)
    }

    private fun calculateAttack(
        weapon: Item,
        pb: Int,
        strMod: Int,
        dexMod: Int,
        chaMod: Int = 0,
        masteredWeapons: List<String>,
        fightingStyle: String? = null,
        feats: List<String> = emptyList(),
        activeBuffIds: Set<String> = emptySet(),
        hasRadiantStrikes: Boolean = false
    ): AttackInfo {
        val isRanged = weapon.name.contains("Bow", ignoreCase = true) ||
                weapon.name.contains("Crossbow", ignoreCase = true) ||
                weapon.name.contains("Sling", ignoreCase = true)
        val useDex = isRanged || (weapon.isFinesse && dexMod > strMod)
        val abilityMod = if (useDex) dexMod else strMod
        val itemAttackBonus = weapon.effects.filterIsInstance<ItemEffect.AttackBonus>().sumOf { it.bonus }
        val itemDamageBonus = weapon.effects.filterIsInstance<ItemEffect.DamageBonus>().sumOf { it.bonus }

        val hasDueling = (fightingStyle?.equals("Dueling", ignoreCase = true) == true ||
                feats.any { it.contains("Dueling", ignoreCase = true) }) && !weapon.isTwoHanded && !isRanged
        val duelingBonus = if (hasDueling) 2 else 0

        val hasGwm = feats.any { it.contains("Great Weapon Master", ignoreCase = true) }
        val gwmBonus = if (hasGwm && weapon.isHeavy && !isRanged) pb else 0

        // Channel Divinity: Sacred Weapon (+CHA to attack rolls)
        val isSacredWeapon = activeBuffIds.any { it.equals("sacred_weapon", ignoreCase = true) }
        val sacredWeaponBonus = if (isSacredWeapon) max(1, chaMod) else 0

        val totalAttackBonus = pb + abilityMod + itemAttackBonus + sacredWeaponBonus
        val totalDamageMod = abilityMod + itemDamageBonus + duelingBonus + gwmBonus
        val damageSign = if (totalDamageMod >= 0) "+ $totalDamageMod" else "- ${-totalDamageMod}"
        
        var damageStr = "${weapon.damageDice} $damageSign"

        val statName = if (useDex) "Geschicklichkeit (DEX)" else "Stärke (STR)"
        val statModStr = if (abilityMod >= 0) "+$abilityMod" else "$abilityMod"

        val damageBreakdown = mutableListOf<String>()
        damageBreakdown.add("$statModStr aus $statName")
        if (hasDueling) {
            damageBreakdown.add("+2 aus Duellieren (Kampfstil)")
        }
        if (gwmBonus > 0) {
            damageBreakdown.add("+$gwmBonus aus Great Weapon Master")
        }
        if (itemDamageBonus != 0) {
            val itemSign = if (itemDamageBonus > 0) "+$itemDamageBonus" else "$itemDamageBonus"
            damageBreakdown.add("$itemSign aus magischer Waffe / Bonus")
        }

        val buffNotes = mutableListOf<String>()
        if (isSacredWeapon) {
            buffNotes.add("🌟 Heilige Waffe aktiv (+${sacredWeaponBonus} ATK, 20ft Licht)")
        }
        if (activeBuffIds.any { it.equals("srd_bless", ignoreCase = true) || it.equals("bless", ignoreCase = true) }) {
            buffNotes.add("✨ Segen aktiv (+1d4 auf Angriffswürfe)")
        }
        if (activeBuffIds.any { it.equals("vow_of_enmity", ignoreCase = true) }) {
            buffNotes.add("🎯 Gelübde der Feindschaft aktiv (Vorteil auf Angriffswürfe)")
        }
        if (activeBuffIds.any { it.equals("srd_divine_favor", ignoreCase = true) || it.equals("divine_favor", ignoreCase = true) }) {
            damageStr += " + 1d4 Radiant"
            damageBreakdown.add("+1d4 Gleißend aus Göttliche Gunst")
            buffNotes.add("⚔️ Göttliche Gunst aktiv (+1d4 Gleißender Schaden)")
        }
        if (activeBuffIds.any { it.equals("srd_searing_smite", ignoreCase = true) || it.equals("searing_smite", ignoreCase = true) }) {
            damageBreakdown.add("+1d6 Feuer aus Sengender Smite")
            buffNotes.add("🔥 Sengender Smite aktiv (+1d6 Feuerschaden & Brand)")
        }
        if (activeBuffIds.any { it.equals("srd_wrathful_smite", ignoreCase = true) || it.equals("wrathful_smite", ignoreCase = true) }) {
            damageBreakdown.add("+1d6 Psychisch aus Zorniger Smite")
            buffNotes.add("👻 Zorniger Smite aktiv (+1d6 Psychisch & Verängstigt)")
        }
        if (hasRadiantStrikes && !weapon.name.contains("Bow", ignoreCase = true) && !weapon.name.contains("Crossbow", ignoreCase = true)) {
            damageStr += " + 1d8 Radiant"
            damageBreakdown.add("+1d8 Gleißend aus Strahlende Treffer (Radiant Strikes)")
            buffNotes.add("✨ Strahlende Treffer (Radiant Strikes): +1d8 Gleißend")
        }

        val attackParts = mutableListOf<String>()
        attackParts.add("+$pb PB")
        attackParts.add("$statModStr ${if (useDex) "DEX" else "STR"}")
        if (itemAttackBonus != 0) {
            val itemSign = if (itemAttackBonus > 0) "+$itemAttackBonus" else "$itemAttackBonus"
            attackParts.add("$itemSign magisch")
        }
        if (sacredWeaponBonus > 0) {
            attackParts.add("+$sacredWeaponBonus CHA (Heilige Waffe)")
        }
        val attackBreakdownStr = attackParts.joinToString(" + ")

        val isMastered = masteredWeapons.any { it.equals(weapon.name, ignoreCase = true) }

        return AttackInfo(
            item = weapon,
            attackBonus = totalAttackBonus,
            damageString = damageStr,
            damageType = weapon.damageType,
            isMasteryActive = isMastered && weapon.mastery != null,
            masteryEffect = if (isMastered) weapon.mastery else null,
            activeBuffNotes = buffNotes,
            damageBreakdown = damageBreakdown,
            attackBreakdown = attackBreakdownStr
        )
    }

    /**
     * Liefert alle Zauber, die laut D&D 2024 für diesen Paladin "immer vorbereitet" sind
     * (nicht austauschbar und zählen nicht gegen das reguläre Vorbereitungs-Limit).
     * Rückgabe: Map von `spell.id` -> kurze Quellen-Bezeichnung (z. B. "Klasse", "Eid").
     */
    fun getAlwaysPreparedSpells(
        level: Int,
        oath: String?,
        allSpells: List<Spell>
    ): Map<String, String> {
        val result = mutableMapOf<String, String>()

        fun markByIdOrName(id: String?, name: String, sourceLabel: String) {
            val match = allSpells.firstOrNull { spell ->
                (id != null && spell.id.equals(id, ignoreCase = true)) ||
                    spell.name.equals(name, ignoreCase = true) ||
                    spell.name.contains(name, ignoreCase = true)
            }
            if (match != null) {
                result[match.id] = sourceLabel
            }
        }

        // Klassenmerkmale (D&D 2024)
        if (level >= 2) {
            markByIdOrName("srd_paladins_smite", "Paladin's Smite", "Paladin's Smite (St. 2)")
            markByIdOrName(null, "Divine Smite", "Paladin's Smite (St. 2)")
        }
        if (level >= 5) {
            markByIdOrName("srd_find_steed", "Find Steed", "Faithful Steed (St. 5)")
        }

        // Eid-Zauber (Oath Spells)
        val subclass = PaladinSubclass.fromOathString(oath)
        val oathLabel = subclass?.germanTitle ?: "Eid"
        val oathSpellTiers: List<Pair<Int, List<String>>> = when (subclass) {
            PaladinSubclass.DEVOTION -> listOf(
                3 to listOf("Protection from Evil and Good", "Shield of Faith"),
                5 to listOf("Aid", "Zone of Truth"),
                9 to listOf("Beacon of Hope", "Dispel Magic"),
                13 to listOf("Freedom of Movement", "Guardian of Faith"),
                17 to listOf("Commune", "Flame Strike")
            )
            PaladinSubclass.VENGEANCE -> listOf(
                3 to listOf("Bane", "Hunter's Mark"),
                5 to listOf("Hold Person", "Misty Step"),
                9 to listOf("Haste", "Protection from Energy"),
                13 to listOf("Banishment", "Dimension Door"),
                17 to listOf("Hold Monster", "Scrying")
            )
            PaladinSubclass.ANCIENTS -> listOf(
                3 to listOf("Ensnaring Strike", "Speak with Animals"),
                5 to listOf("Misty Step", "Moonbeam"),
                9 to listOf("Plant Growth", "Protection from Energy"),
                13 to listOf("Ice Storm", "Stoneskin"),
                17 to listOf("Commune with Nature", "Tree Stride")
            )
            PaladinSubclass.GLORY -> listOf(
                3 to listOf("Guiding Bolt", "Heroism"),
                5 to listOf("Enhance Ability", "Magic Weapon"),
                9 to listOf("Haste", "Protection from Energy"),
                13 to listOf("Compulsion", "Freedom of Movement"),
                17 to listOf("Legend Lore", "Yolande's Regal Presence")
            )
            null -> emptyList()
        }

        for ((minLvl, spellNames) in oathSpellTiers) {
            if (level >= minLvl) {
                for (name in spellNames) {
                    markByIdOrName(null, name, "$oathLabel (St. $minLvl)")
                }
            }
        }

        return result
    }

    /**
     * Höchster Zaubergrad, für den ein Paladin dieser Stufe Zauberplätze besitzt (D&D 2024).
     */
    fun getMaxSpellLevelForLevel(level: Int): Int = when {
        level >= 17 -> 5
        level >= 13 -> 4
        level >= 9 -> 3
        level >= 5 -> 2
        else -> 1
    }

    /**
     * Ab welcher Paladin-Stufe Zauberplätze dieses Zaubergrads verfügbar sind.
     */
    fun getRequiredPaladinLevelForSpellLevel(spellLevel: Int): Int = when (spellLevel) {
        2 -> 5
        3 -> 9
        4 -> 13
        5 -> 17
        else -> 1
    }

    /**
     * Offizielle D&D 2024 PHB Paladin-Tabelle für regulär vorbereitete Zauber.
     * Immer vorbereitete Zauber (Klassenmerkmale & Eid-Zauber) zählen NICHT gegen dieses Limit.
     */
    fun getPreparedSpellsForLevel(level: Int): Int = when (level) {
        1 -> 2
        2 -> 3
        3 -> 4
        4 -> 5
        5 -> 6
        6 -> 6
        7 -> 7
        8 -> 7
        9 -> 9
        10 -> 9
        11 -> 10
        12 -> 10
        13 -> 11
        14 -> 11
        15 -> 12
        16 -> 12
        17 -> 14
        18 -> 14
        19 -> 15
        else -> 15
    }

    fun getSpellSlotsForLevel(level: Int, usages: Map<Int, Int>): List<SpellSlotState> {
        val slotTable = mapOf(
            1 to listOf(2, 0, 0, 0, 0),
            2 to listOf(2, 0, 0, 0, 0),
            3 to listOf(3, 0, 0, 0, 0),
            4 to listOf(3, 0, 0, 0, 0),
            5 to listOf(4, 2, 0, 0, 0),
            6 to listOf(4, 2, 0, 0, 0),
            7 to listOf(4, 3, 0, 0, 0),
            8 to listOf(4, 3, 0, 0, 0),
            9 to listOf(4, 3, 2, 0, 0),
            10 to listOf(4, 3, 2, 0, 0),
            11 to listOf(4, 3, 3, 0, 0),
            12 to listOf(4, 3, 3, 0, 0),
            13 to listOf(4, 3, 3, 1, 0),
            14 to listOf(4, 3, 3, 1, 0),
            15 to listOf(4, 3, 3, 2, 0),
            16 to listOf(4, 3, 3, 2, 0),
            17 to listOf(4, 3, 3, 3, 1),
            18 to listOf(4, 3, 3, 3, 1),
            19 to listOf(4, 3, 3, 3, 2),
            20 to listOf(4, 3, 3, 3, 2)
        )

        val slots = slotTable[level.coerceIn(1, 20)] ?: listOf(2, 0, 0, 0, 0)
        return (1..5).mapNotNull { slotLevel ->
            val maxSlots = slots.getOrElse(slotLevel - 1) { 0 }
            if (maxSlots > 0) {
                SpellSlotState(
                    level = slotLevel,
                    maxSlots = maxSlots,
                    usedSlots = (usages[slotLevel] ?: 0).coerceIn(0, maxSlots)
                )
            } else null
        }
    }
}
