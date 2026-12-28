package com.paladin.app

import com.paladin.app.engine.CharacterStatsEngine
import com.paladin.app.model.Ability
import com.paladin.app.model.AbilityScores
import com.paladin.app.model.ArmorType
import com.paladin.app.model.CharacterSheet
import com.paladin.app.model.DmOverrides
import com.paladin.app.model.Item
import com.paladin.app.model.ItemEffect
import com.paladin.app.model.ItemType
import com.paladin.app.model.JournalEntry
import com.paladin.app.model.Skill
import com.paladin.app.model.Species
import com.paladin.app.model.Spell
import com.paladin.app.model.SpellSchool
import com.paladin.app.model.WeaponMastery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterStatsEngineTest {

    @Test
    fun testLevel1Paladin2024Rules() {
        val character = CharacterSheet(
            name = "Test Paladin",
            level = 1,
            baseAbilityScores = AbilityScores(
                strength = 16, // +3
                dexterity = 10, // +0
                constitution = 14, // +2
                intelligence = 8,  // -1
                wisdom = 10,       // +0
                charisma = 16      // +3
            )
        )

        val stats = CharacterStatsEngine.calculate(character)

        assertEquals("Proficiency Bonus at Lvl 1 should be 2", 2, stats.proficiencyBonus)
        assertEquals("Max HP at Lvl 1 should be 10 + CON (12)", 12, stats.maxHp)
        assertEquals("Lay on Hands at Lvl 1 should be 5", 5, stats.maxLayOnHands)
        assertEquals("Channel Divinity at Lvl 1 should be 0", 0, stats.maxChannelDivinity)
        assertEquals("2024 Paladin has 2 spell slots at Level 1", 1, stats.spellSlots.size)
        assertEquals("Level 1 spell slots count is 2", 2, stats.spellSlots[0].maxSlots)
        assertEquals("Max prepared spells at Level 1 is 2 (D&D 2024 Paladin)", 2, stats.maxPreparedSpells)
        assertEquals("Spell Save DC is 8 + 2 + 3 = 13", 13, stats.spellSaveDc)
        assertEquals("Spell Attack Bonus is 2 + 3 = 5", 5, stats.spellAttackBonus)
    }

    @Test
    fun testLevel6AuraOfProtection() {
        val character = CharacterSheet(
            level = 6,
            baseAbilityScores = AbilityScores(
                strength = 16,
                dexterity = 10,
                constitution = 14,
                intelligence = 8,
                wisdom = 10,
                charisma = 16 // CHA mod = +3
            )
        )

        val stats = CharacterStatsEngine.calculate(character)

        assertTrue("Aura of Protection should be active at Level 6", stats.hasAuraOfProtection)
        assertEquals("Aura bonus should equal CHA mod (+3)", 3, stats.auraOfProtectionBonus)

        // STR save = +3 (mod) + 0 (not prof) + 3 (aura) = +6
        assertEquals(6, stats.savingThrows[Ability.STRENGTH])
        // WIS save = +0 (mod) + 3 (PB) + 3 (aura) = +6
        assertEquals(6, stats.savingThrows[Ability.WISDOM])
        // CHA save = +3 (mod) + 3 (PB) + 3 (aura) = +9
        assertEquals(9, stats.savingThrows[Ability.CHARISMA])
    }

    @Test
    fun testArmorAndShieldCalculation() {
        val plateArmor = Item(
            id = "plate",
            name = "Plattenrüstung",
            type = ItemType.ARMOR,
            armorType = ArmorType.HEAVY,
            baseAc = 18,
            isEquipped = true
        )
        val shield = Item(
            id = "shield",
            name = "Schild",
            type = ItemType.SHIELD,
            armorType = ArmorType.SHIELD,
            baseAc = 2,
            isEquipped = true
        )
        val ringOfProtection = Item(
            id = "ring",
            name = "Ring des Schutzes",
            type = ItemType.MAGIC_ITEM,
            isEquipped = true,
            effects = listOf(ItemEffect.AcBonus(1))
        )

        val character = CharacterSheet(
            inventory = listOf(plateArmor, shield, ringOfProtection)
        )

        val stats = CharacterStatsEngine.calculate(character)
        // 18 (Plate) + 2 (Shield) + 1 (Ring) = 21 AC
        assertEquals(21, stats.armorClass)
    }

    @Test
    fun testStatOverrideItem() {
        val gauntlets = Item(
            id = "gauntlets",
            name = "Gauntlets of Ogre Power",
            type = ItemType.MAGIC_ITEM,
            isEquipped = true,
            effects = listOf(ItemEffect.AbilityOverride(Ability.STRENGTH, 19))
        )

        val character = CharacterSheet(
            baseAbilityScores = AbilityScores(strength = 14),
            inventory = listOf(gauntlets)
        )

        val stats = CharacterStatsEngine.calculate(character)
        assertEquals("STR should be overridden to 19", 19, stats.effectiveAbilities.strength)
        assertEquals("STR modifier should be +4", 4, stats.modifiers[Ability.STRENGTH])
    }

    @Test
    fun testDmOverrides() {
        val character = CharacterSheet(
            dmOverrides = DmOverrides(
                acBonus = 2,
                hpMaxBonus = 5,
                savingThrowBonus = 1,
                notes = "DM Blessing"
            )
        )

        val stats = CharacterStatsEngine.calculate(character)
        assertTrue(stats.hasDmOverrides)
        // Base AC without armor is 10 + DEX (0) + 2 (DM bonus) = 12
        assertEquals(12, stats.armorClass)
        // Max HP = 12 + 5 (DM bonus) = 17
        assertEquals(17, stats.maxHp)
    }

    @Test
    fun testWeaponMasteryCalculation() {
        val longsword = Item(
            id = "longsword",
            name = "Longsword",
            type = ItemType.WEAPON,
            damageDice = "1d8",
            damageType = "Slashing",
            mastery = WeaponMastery.SAP,
            isEquipped = true
        )

        val character = CharacterSheet(
            level = 1,
            baseAbilityScores = AbilityScores(strength = 16), // +3
            masteredWeaponNames = listOf("Longsword"),
            inventory = listOf(longsword)
        )

        val stats = CharacterStatsEngine.calculate(character)
        assertEquals(1, stats.attacks.size)
        val attack = stats.attacks[0]
        assertEquals("Attack bonus should be 2 (PB) + 3 (STR) = 5", 5, attack.attackBonus)
        assertTrue(attack.isMasteryActive)
        assertEquals(WeaponMastery.SAP, attack.masteryEffect)
    }

    @Test
    fun testDefenseFightingStyleAcBonus() {
        val chainMail = Item(
            id = "chain_mail",
            name = "Chain Mail",
            type = ItemType.ARMOR,
            armorType = ArmorType.HEAVY,
            baseAc = 16,
            isEquipped = true
        )
        val characterWithoutDefense = CharacterSheet(
            level = 2,
            inventory = listOf(chainMail)
        )
        val stats1 = CharacterStatsEngine.calculate(characterWithoutDefense)
        assertEquals(16, stats1.armorClass)

        val characterWithDefense = CharacterSheet(
            level = 2,
            fightingStyle = "Defense",
            inventory = listOf(chainMail)
        )
        val stats2 = CharacterStatsEngine.calculate(characterWithDefense)
        assertEquals("Defense style should add +1 AC when wearing armor", 17, stats2.armorClass)
        assertTrue(stats2.armorClassBreakdown.contains("Defense (+1)"))
    }

    @Test
    fun testDuelingFightingStyleBonus() {
        val longsword = Item(
            id = "longsword",
            name = "Longsword",
            type = ItemType.WEAPON,
            damageDice = "1d8",
            damageType = "Slashing",
            isEquipped = true
        )
        val characterWithDueling = CharacterSheet(
            level = 2,
            baseAbilityScores = AbilityScores(strength = 16), // +3
            fightingStyle = "Dueling",
            inventory = listOf(longsword)
        )
        val stats = CharacterStatsEngine.calculate(characterWithDueling)
        assertEquals(1, stats.attacks.size)
        assertEquals("1d8 + 5", stats.attacks[0].damageString)
        assertTrue(stats.attacks[0].damageBreakdown.any { it.contains("Duellieren") })
        assertTrue(stats.attacks[0].damageBreakdown.any { it.contains("Stärke") })
    }

    @Test
    fun testMultipleFeatsDefenseAndDuelingAndAlert() {
        val chainMail = Item(
            id = "chain_mail",
            name = "Chain Mail",
            type = ItemType.ARMOR,
            armorType = ArmorType.HEAVY,
            baseAc = 16,
            isEquipped = true
        )
        val longsword = Item(
            id = "longsword",
            name = "Longsword",
            type = ItemType.WEAPON,
            damageDice = "1d8",
            damageType = "Slashing",
            isEquipped = true
        )
        val character = CharacterSheet(
            level = 2,
            baseAbilityScores = AbilityScores(strength = 16, dexterity = 10),
            feats = listOf("Alert (Wachsam)", "Defense", "Dueling", "Savage Attacker"),
            inventory = listOf(chainMail, longsword)
        )
        val stats = CharacterStatsEngine.calculate(character)
        // Alert gives +PB (+2 at lvl 2) to initiative (dex 0 + 2 = 2)
        assertEquals(2, stats.initiative)
        // Defense gives +1 AC on top of 16 = 17
        assertEquals(17, stats.armorClass)
        // Dueling gives +2 damage on Longsword: 1d8 + 5 (clean overview) and breakdown
        assertEquals("1d8 + 5", stats.attacks[0].damageString)
        assertTrue(stats.attacks[0].damageBreakdown.any { it.contains("Duellieren") })
    }

    @Test
    fun testShieldOfFaithAcBuff() {
        val chainMail = Item(
            id = "chain_mail",
            name = "Chain Mail",
            type = ItemType.ARMOR,
            armorType = ArmorType.HEAVY,
            baseAc = 16,
            isEquipped = true
        )
        val character = CharacterSheet(
            level = 1,
            inventory = listOf(chainMail),
            activeBuffIds = setOf("srd_shield_of_faith")
        )
        val stats = CharacterStatsEngine.calculate(character)
        assertEquals("Shield of Faith should add +2 AC (16 + 2 = 18)", 18, stats.armorClass)
        assertTrue(stats.armorClassBreakdown.contains("Shield of Faith (+2)"))
        assertEquals(1, stats.activeBuffs.size)
        assertEquals("Shield of Faith (Glaubensschild)", stats.activeBuffs[0].name)
    }

    @Test
    fun testSacredWeaponChannelDivinityBuff() {
        val longsword = Item(
            id = "longsword",
            name = "Longsword",
            type = ItemType.WEAPON,
            damageDice = "1d8",
            damageType = "Slashing",
            isEquipped = true
        )
        val character = CharacterSheet(
            level = 3,
            baseAbilityScores = AbilityScores(strength = 16, charisma = 16), // STR +3, CHA +3, PB 2
            inventory = listOf(longsword),
            activeBuffIds = setOf("sacred_weapon")
        )
        val stats = CharacterStatsEngine.calculate(character)
        val attack = stats.attacks[0]
        // 2 (PB) + 3 (STR) + 3 (Sacred Weapon) = 8
        assertEquals(8, attack.attackBonus)
        assertTrue(attack.activeBuffNotes.any { it.contains("Heilige Waffe") })
    }

    @Test
    fun testBlessAndDivineFavorBuffs() {
        val longsword = Item(
            id = "longsword",
            name = "Longsword",
            type = ItemType.WEAPON,
            damageDice = "1d8",
            damageType = "Slashing",
            isEquipped = true
        )
        val character = CharacterSheet(
            level = 1,
            baseAbilityScores = AbilityScores(strength = 16),
            inventory = listOf(longsword),
            activeBuffIds = setOf("srd_bless", "srd_divine_favor")
        )
        val stats = CharacterStatsEngine.calculate(character)
        val attack = stats.attacks[0]
        assertTrue("Divine Favor adds 1d4 radiant", attack.damageString.contains("+ 1d4 Radiant"))
        assertTrue("Bless is noted in buffs", attack.activeBuffNotes.any { it.contains("Segen") })
        assertEquals(2, stats.activeBuffs.size)
    }

    @Test
    fun testJournalEntriesCreationAndSerialization() {
        val entry1 = JournalEntry(dateText = "04.10.2026", content = "Erstes Treffen im Gasthaus.")
        val entry2 = JournalEntry(dateText = "05.10.2026", content = "Aufbruch in die Gruft.")

        val character = CharacterSheet(
            name = "Sir Valerius",
            journalEntries = listOf(entry2, entry1) // newest first
        )

        assertEquals(2, character.journalEntries.size)
        assertEquals("05.10.2026", character.journalEntries[0].dateText)
        assertEquals("Aufbruch in die Gruft.", character.journalEntries[0].content)
        assertEquals("04.10.2026", character.journalEntries[1].dateText)
    }

    @Test
    fun testSpeciesSpeedCalculation() {
        val humanChar = CharacterSheet(species = Species.HUMAN)
        val humanStats = CharacterStatsEngine.calculate(humanChar)
        assertEquals("Human base speed should be 30 ft", 30, humanStats.speedFt)

        val goliathChar = CharacterSheet(species = Species.GOLIATH)
        val goliathStats = CharacterStatsEngine.calculate(goliathChar)
        assertEquals("Goliath base speed should be 35 ft", 35, goliathStats.speedFt)
    }

    @Test
    fun testCurrencyAndEquivalent() {
        val character = CharacterSheet(
            goldPieces = 15.0,
            silverPieces = 8,
            copperPieces = 25
        )

        assertEquals(15.0, character.goldPieces, 0.001)
        assertEquals(8, character.silverPieces)
        assertEquals(25, character.copperPieces)
        // 15 + 0.8 + 0.25 = 16.05 GP
        assertEquals(16.05, character.totalGoldEquivalent, 0.001)
    }

    @Test
    fun testItemQuantityAndWeightCalculation() {
        val javelin = Item(
            id = "javelin_1",
            name = "Javelin",
            type = ItemType.WEAPON,
            weightLbs = 2.0,
            quantity = 4
        )
        val potion = Item(
            id = "potion_1",
            name = "Potion of Healing",
            type = ItemType.POTION,
            weightLbs = 0.5,
            quantity = 3
        )

        val character = CharacterSheet(
            baseAbilityScores = AbilityScores(strength = 16),
            inventory = listOf(javelin, potion)
        )

        val stats = CharacterStatsEngine.calculate(character)
        // 4 * 2.0 + 3 * 0.5 = 8.0 + 1.5 = 9.5 lbs
        assertEquals(9.5, stats.totalWeightLbs, 0.001)
    }

    @Test
    fun testConsumablesAndPotionsCategory() {
        val potion = Item(
            id = "potion_1",
            name = "Heiltrank",
            type = ItemType.POTION,
            weightLbs = 0.5,
            quantity = 2
        )
        val herb = Item(
            id = "herb_1",
            name = "Königskraut (Heilpflanze)",
            type = ItemType.CONSUMABLE,
            weightLbs = 0.1,
            quantity = 5
        )
        val weapon = Item(
            id = "sword_1",
            name = "Langschwert",
            type = ItemType.WEAPON,
            weightLbs = 3.0
        )

        assertTrue(potion.type.isConsumableOrPotion)
        assertTrue(herb.type.isConsumableOrPotion)
        assertFalse(weapon.type.isConsumableOrPotion)

        val character = CharacterSheet(
            inventory = listOf(potion, herb, weapon)
        )

        val consumables = character.inventory.filter { it.type.isConsumableOrPotion }
        assertEquals(2, consumables.size)
        assertTrue(consumables.any { it.name == "Heiltrank" })
        assertTrue(consumables.any { it.name == "Königskraut (Heilpflanze)" })
    }

    @Test
    fun testCustomizeOfficialItemInInventory() {
        // Standard SRD Healing potion
        val basePotion = Item(
            id = "potion_srd_1",
            name = "Potion of Healing",
            type = ItemType.POTION,
            description = "Regeneriert 2d4 + 2 Trefferpunkte.",
            cost = "50 gp",
            weightLbs = 0.5,
            quantity = 2
        )

        var character = CharacterSheet(
            inventory = listOf(basePotion)
        )

        // DM states this potion heals 1d4+3 instead
        val customizedPotion = basePotion.copy(
            name = "Heiltrank (1d4+3 Spezial)",
            description = "Heilt 1d4 + 3 Trefferpunkte (spezieller DM-Wert).",
            cost = "35 gp"
        )

        val updatedInventory = character.inventory.map { if (it.id == customizedPotion.id) customizedPotion else it }
        character = character.copy(inventory = updatedInventory)

        val itemInInventory = character.inventory.first { it.id == basePotion.id }
        assertEquals("Heiltrank (1d4+3 Spezial)", itemInInventory.name)
        assertEquals("Heilt 1d4 + 3 Trefferpunkte (spezieller DM-Wert).", itemInInventory.description)
        assertEquals("35 gp", itemInInventory.cost)
        assertEquals(ItemType.POTION, itemInInventory.type)
        assertEquals(2, itemInInventory.quantity)

        val stats = CharacterStatsEngine.calculate(character)
        assertEquals(1.0, stats.totalWeightLbs, 0.001)
    }

    @Test
    fun testHitPointsProgressionCon13StandardAverage() {
        val baseAbilities = AbilityScores(
            strength = 16,
            dexterity = 10,
            constitution = 13, // Modifier +1
            intelligence = 8,
            wisdom = 10,
            charisma = 16
        )

        // Stufe 1: 10 + CON (+1) = 11 HP
        val lvl1 = CharacterSheet(level = 1, baseAbilityScores = baseAbilities)
        assertEquals(11, CharacterStatsEngine.calculate(lvl1).maxHp)

        // Stufe 2: 11 + 6 + 1 = 18 HP
        val lvl2 = CharacterSheet(level = 2, baseAbilityScores = baseAbilities)
        assertEquals(18, CharacterStatsEngine.calculate(lvl2).maxHp)

        // Stufe 3: 18 + 6 + 1 = 25 HP (Genau die Frage des Nutzers!)
        val lvl3 = CharacterSheet(level = 3, baseAbilityScores = baseAbilities)
        assertEquals(25, CharacterStatsEngine.calculate(lvl3).maxHp)
    }

    @Test
    fun testHitPointsWithManualAdjustmentAndTough() {
        val baseAbilities = AbilityScores(constitution = 13) // Mod +1

        // Vor Bugfix: maxHpManualAdjustment = 2 führte fälschlicherweise zu 27 HP
        val buggyChar = CharacterSheet(
            level = 3,
            baseAbilityScores = baseAbilities,
            maxHpManualAdjustment = 2
        )
        assertEquals(27, CharacterStatsEngine.calculate(buggyChar).maxHp)

        // Nach Korrektur / Reset auf Standard: maxHpManualAdjustment = 0 -> 25 HP
        val fixedChar = buggyChar.copy(maxHpManualAdjustment = 0)
        assertEquals(25, CharacterStatsEngine.calculate(fixedChar).maxHp)

        // Mit Tough-Feat: +2 HP pro Stufe (+6 auf Stufe 3) -> 31 HP
        val toughChar = fixedChar.copy(feats = listOf("Tough"))
        assertEquals(31, CharacterStatsEngine.calculate(toughChar).maxHp)
    }

    @Test
    fun testArmorClassElementsBreakdown() {
        val plate = Item(
            id = "plate_1",
            name = "Plattenpanzer",
            type = ItemType.ARMOR,
            armorType = ArmorType.HEAVY,
            baseAc = 18,
            isEquipped = true
        )
        val shield = Item(
            id = "shield_1",
            name = "Schild",
            type = ItemType.SHIELD,
            baseAc = 2,
            isEquipped = true
        )

        val character = CharacterSheet(
            level = 5,
            inventory = listOf(plate, shield),
            fightingStyle = "Defense",
            activeBuffIds = setOf("shield_of_faith")
        )

        val stats = CharacterStatsEngine.calculate(character)

        // 18 (Plate) + 2 (Shield) + 1 (Defense) + 2 (Shield of Faith) = 23
        assertEquals(23, stats.armorClass)
        assertEquals(4, stats.armorClassElements.size)

        val names = stats.armorClassElements.map { it.name }
        assertTrue(names.contains("Plattenpanzer"))
        assertTrue(names.contains("Schild"))
        assertTrue(names.any { it.contains("Defense") || it.contains("Verteidigung") })
        assertTrue(names.any { it.contains("Shield of Faith") || it.contains("Glaubensschild") })
    }

    @Test
    fun testPassivePerceptionCalculation() {
        val baseChar = CharacterSheet(
            level = 1, // PB +2
            baseAbilityScores = AbilityScores(wisdom = 14), // WIS +2
            proficientSkills = emptySet()
        )
        assertEquals(12, CharacterStatsEngine.calculate(baseChar).passivePerception)

        val proficientChar = baseChar.copy(
            level = 5, // PB +3
            proficientSkills = setOf(Skill.PERCEPTION)
        )
        // 10 + 2 (WIS) + 3 (PB) = 15
        assertEquals(15, CharacterStatsEngine.calculate(proficientChar).passivePerception)
    }

    @Test
    fun testSpellSaveDcWithDmOverride() {
        val character = CharacterSheet(
            level = 5, // PB +3
            baseAbilityScores = AbilityScores(charisma = 18), // CHA +4
            dmOverrides = DmOverrides(spellDcBonus = 2)
        )
        // 8 + 3 (PB) + 4 (CHA) + 2 (DM Override) = 17
        assertEquals(17, CharacterStatsEngine.calculate(character).spellSaveDc)
    }

    @Test
    fun testItemImagePathsDefaultAndReordering() {
        val defaultItem = Item(id = "item_1", name = "Amulett", type = ItemType.MAGIC_ITEM)
        assertTrue(defaultItem.imagePaths.isEmpty())

        val withImages = defaultItem.copy(imagePaths = listOf("/img/a.jpg", "/img/b.jpg", "/img/c.jpg"))
        assertEquals("/img/a.jpg", withImages.imagePaths.first())

        val reordered = withImages.copy(imagePaths = listOf("/img/b.jpg", "/img/a.jpg", "/img/c.jpg"))
        assertEquals("/img/b.jpg", reordered.imagePaths.first())
        assertEquals(3, reordered.imagePaths.size)
    }

    @Test
    fun testIconifySearchQuerySuggestions() {
        assertEquals(
            "broadsword",
            com.paladin.app.data.online.IconifyGameIconsRepository.suggestSearchQuery("Langschwert +1", ItemType.WEAPON)
        )
        assertEquals(
            "health potion",
            com.paladin.app.data.online.IconifyGameIconsRepository.suggestSearchQuery("Großer Heiltrank", ItemType.POTION)
        )
        assertEquals(
            "cloak protection",
            com.paladin.app.data.online.IconifyGameIconsRepository.suggestSearchQuery("Cloak of Protection", ItemType.MAGIC_ITEM)
        )
        assertEquals(
            "shield",
            com.paladin.app.data.online.IconifyGameIconsRepository.suggestSearchQuery("", ItemType.SHIELD)
        )
        assertEquals(
            "https://api.iconify.design/game-icons/broadsword.svg?color=%23D4AF37",
            com.paladin.app.data.online.IconifyGameIconsRepository.getSvgPreviewUrl("game-icons:broadsword")
        )
    }

    @Test
    fun testLegacyCharacterMigrationSeparatesFeatsStyleAndCustomFeatures() {
        val legacy = CharacterSheet(
            level = 4,
            fightingStyle = null,
            feats = listOf(
                "Alert (Wachsam)",
                "Dueling (Duellieren)",
                "War Caster (Kriegsmagier)",
                "Segen der Mondgöttin"
            ),
            customFeatures = emptyList()
        )

        val migrated = legacy.migrateLegacyFields()

        assertEquals("Dueling", migrated.fightingStyle)
        assertEquals(listOf("Alert (Wachsam)", "War Caster (Kriegsmagier)"), migrated.feats)
        assertEquals(listOf("Segen der Mondgöttin"), migrated.customFeatures)

        // Idempotenz prüfen: erneutes Ausführen verändert nichts mehr
        assertEquals(migrated, migrated.migrateLegacyFields())
    }

    @Test
    fun testDnd2024LimitsForFeatsAndPreparedSpells() {
        // Feats-Limit nach Trennung (Kampfstil & Eid zählen nicht mehr mit)
        assertEquals(2, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(1, Species.HUMAN))
        assertEquals(2, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(2, Species.HUMAN))
        assertEquals(2, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(3, Species.HUMAN))
        assertEquals(3, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(4, Species.HUMAN))
        assertEquals(4, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(8, Species.HUMAN))
        assertEquals(7, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(19, Species.HUMAN))

        // Nicht-Menschen erhalten 1 Origin Feat weniger
        assertEquals(1, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(1, Species.DWARF))
        assertEquals(2, com.paladin.app.model.FeatCatalog.getStandardFeatLimit(4, Species.DWARF))

        // Offizielle D&D 2024 Paladin Prepared-Spells-Tabelle
        assertEquals(2, CharacterStatsEngine.getPreparedSpellsForLevel(1))
        assertEquals(3, CharacterStatsEngine.getPreparedSpellsForLevel(2))
        assertEquals(4, CharacterStatsEngine.getPreparedSpellsForLevel(3))
        assertEquals(5, CharacterStatsEngine.getPreparedSpellsForLevel(4))
        assertEquals(6, CharacterStatsEngine.getPreparedSpellsForLevel(5))
        assertEquals(6, CharacterStatsEngine.getPreparedSpellsForLevel(6))
        assertEquals(7, CharacterStatsEngine.getPreparedSpellsForLevel(7))
        assertEquals(9, CharacterStatsEngine.getPreparedSpellsForLevel(9))
        assertEquals(15, CharacterStatsEngine.getPreparedSpellsForLevel(20))
    }

    @Test
    fun testSkillExpertiseDoubleProficiencyAndPassivePerception() {
        val character = CharacterSheet(
            level = 5, // PB = +3
            baseAbilityScores = AbilityScores(wisdom = 14, charisma = 16), // WIS +2, CHA +3
            proficientSkills = setOf(Skill.PERCEPTION, Skill.PERSUASION),
            expertiseSkills = setOf(Skill.PERCEPTION)
        )

        val stats = CharacterStatsEngine.calculate(character)

        // Perception: +2 (WIS) + 2*3 (Expertise) = +8
        assertEquals(8, stats.skillModifiers[Skill.PERCEPTION])
        // Passive Perception: 10 + 8 = 18
        assertEquals(18, stats.passivePerception)
        // Persuasion (nur geübt): +3 (CHA) + 3 (PB) = +6
        assertEquals(6, stats.skillModifiers[Skill.PERSUASION])
    }

    @Test
    fun testItemSavingThrowBonusAppliesWhenEquippedAndAttuned() {
        val ringOfProtection = Item(
            id = "ring_prot",
            name = "Ring of Protection",
            type = ItemType.MAGIC_ITEM,
            requiresAttunement = true,
            isEquipped = true,
            isAttuned = true,
            effects = listOf(ItemEffect.AcBonus(1), ItemEffect.SavingThrowBonus(1))
        )
        val character = CharacterSheet(
            level = 1, // PB +2
            baseAbilityScores = AbilityScores(strength = 10, wisdom = 10),
            inventory = listOf(ringOfProtection)
        )
        val stats = CharacterStatsEngine.calculate(character)
        // STR Save: 0 (mod) + 0 (no prof) + 1 (Ring) = 1
        assertEquals(1, stats.savingThrows[Ability.STRENGTH])
        // WIS Save: 0 (mod) + 2 (PB) + 1 (Ring) = 3
        assertEquals(3, stats.savingThrows[Ability.WISDOM])
    }

    @Test
    fun testFeatCategoryCountingAndLimits() {
        assertEquals(2, com.paladin.app.model.FeatCatalog.getOriginFeatBudget(Species.HUMAN))
        assertEquals(1, com.paladin.app.model.FeatCatalog.getOriginFeatBudget(Species.DWARF))
        assertEquals(0, com.paladin.app.model.FeatCatalog.getGeneralFeatMax(3))
        assertEquals(1, com.paladin.app.model.FeatCatalog.getGeneralFeatMax(4))
        assertEquals(2, com.paladin.app.model.FeatCatalog.getGeneralFeatMax(8))

        val (origin, general) = com.paladin.app.model.FeatCatalog.countFeatsByCategory(
            listOf("Alert (Wachsam)", "Savage Attacker (Brutaler Angreifer)", "Skill Expert (Fertigkeitsexperte • TCoE)")
        )
        assertEquals(2, origin)
        assertEquals(1, general)
    }

    @Test
    fun testMaxSpellLevelAndRequiredPaladinLevel() {
        assertEquals(1, CharacterStatsEngine.getMaxSpellLevelForLevel(1))
        assertEquals(1, CharacterStatsEngine.getMaxSpellLevelForLevel(4))
        assertEquals(2, CharacterStatsEngine.getMaxSpellLevelForLevel(5))
        assertEquals(3, CharacterStatsEngine.getMaxSpellLevelForLevel(9))
        assertEquals(4, CharacterStatsEngine.getMaxSpellLevelForLevel(13))
        assertEquals(5, CharacterStatsEngine.getMaxSpellLevelForLevel(17))

        assertEquals(1, CharacterStatsEngine.getRequiredPaladinLevelForSpellLevel(1))
        assertEquals(5, CharacterStatsEngine.getRequiredPaladinLevelForSpellLevel(2))
        assertEquals(9, CharacterStatsEngine.getRequiredPaladinLevelForSpellLevel(3))
        assertEquals(13, CharacterStatsEngine.getRequiredPaladinLevelForSpellLevel(4))
        assertEquals(17, CharacterStatsEngine.getRequiredPaladinLevelForSpellLevel(5))
    }

    @Test
    fun testDynamicActiveBuffResolutionFromCatalog() {
        val hasteSpell = Spell(
            id = "srd_haste",
            name = "Haste",
            level = 3,
            school = SpellSchool.TRANSMUTATION,
            isConcentration = true,
            description = "Verdoppeltes Tempo, +2 AC und eine zusätzliche Aktion pro Zug."
        )
        val character = CharacterSheet(
            level = 9,
            activeBuffIds = setOf("srd_haste")
        )
        val stats = CharacterStatsEngine.calculate(character, allSpells = listOf(hasteSpell))
        assertEquals(1, stats.activeBuffs.size)
        assertEquals("Haste", stats.activeBuffs[0].name)
        assertTrue(stats.activeBuffs[0].isConcentration)
    }

    @Test
    fun testItemEffectsRequireAttunementWhenFlagged() {
        val cloak = Item(
            id = "cloak_prot",
            name = "Cloak of Protection",
            type = ItemType.MAGIC_ITEM,
            isEquipped = true,
            requiresAttunement = true,
            isAttuned = false,
            effects = listOf(ItemEffect.AcBonus(1), ItemEffect.SavingThrowBonus(1))
        )
        val notAttunedStats = CharacterStatsEngine.calculate(
            CharacterSheet(
                level = 1,
                baseAbilityScores = AbilityScores(strength = 10, dexterity = 10),
                inventory = listOf(cloak)
            )
        )
        assertEquals(10, notAttunedStats.armorClass)
        assertEquals(0, notAttunedStats.savingThrows[Ability.STRENGTH])

        val attunedStats = CharacterStatsEngine.calculate(
            CharacterSheet(
                level = 1,
                baseAbilityScores = AbilityScores(strength = 10, dexterity = 10),
                inventory = listOf(cloak.copy(isAttuned = true))
            )
        )
        assertEquals(11, attunedStats.armorClass)
        assertEquals(1, attunedStats.savingThrows[Ability.STRENGTH])
    }

    @Test
    fun testFindSteedHpAndAcScaleWithSpellSlotLevel() {
        val lvl2Steed = CharacterStatsEngine.calculate(
            CharacterSheet(level = 5, steedCastSlotLevel = 2)
        )
        assertEquals(25, lvl2Steed.steedMaxHp)
        assertEquals(12, lvl2Steed.steedAc)

        val lvl3Steed = CharacterStatsEngine.calculate(
            CharacterSheet(level = 9, steedCastSlotLevel = 3)
        )
        assertEquals(35, lvl3Steed.steedMaxHp)
        assertEquals(13, lvl3Steed.steedAc)
    }

    @Test
    fun testRangedWeaponUsesDexAndGwmAppliesToHeavyMelee() {
        val longbow = Item(
            id = "bow_1",
            name = "Longbow",
            type = ItemType.WEAPON,
            damageDice = "1d8",
            damageType = "Piercing",
            isHeavy = true,
            isEquipped = true
        )
        val greatsword = Item(
            id = "gs_1",
            name = "Greatsword",
            type = ItemType.WEAPON,
            damageDice = "2d6",
            damageType = "Slashing",
            isHeavy = true,
            isTwoHanded = true,
            isEquipped = true
        )
        val character = CharacterSheet(
            level = 5, // PB = +3
            baseAbilityScores = AbilityScores(strength = 18, dexterity = 14), // STR +4, DEX +2
            feats = listOf("Great Weapon Master"),
            inventory = listOf(longbow, greatsword)
        )
        val stats = CharacterStatsEngine.calculate(character)

        val bowAttack = stats.attacks.first { it.item.id == "bow_1" }
        // Longbow: PB +3 + DEX +2 = +5 ATK, 1d8 + 2 (no GWM on ranged)
        assertEquals(5, bowAttack.attackBonus)
        assertEquals("1d8 + 2", bowAttack.damageString)

        val gsAttack = stats.attacks.first { it.item.id == "gs_1" }
        // Greatsword: PB +3 + STR +4 = +7 ATK, 2d6 + 7 (STR +4 + GWM +3)
        assertEquals(7, gsAttack.attackBonus)
        assertEquals("2d6 + 7", gsAttack.damageString)
        assertTrue(gsAttack.damageBreakdown.any { it.contains("Great Weapon Master") })
    }
}

