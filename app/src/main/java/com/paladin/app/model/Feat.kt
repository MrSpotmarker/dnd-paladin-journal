package com.paladin.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class FeatCategory(val displayName: String) {
    ORIGIN("Herkunftstalente (Stufe 1)"),
    FIGHTING_STYLE("Kampfstil-Talente (Stufe 2+)"),
    GENERAL("Allgemeine Talente (Stufe 4+)"),
}

data class FeatDefinition(
    val id: String,
    val name: String,
    val category: FeatCategory,
    val description: String,
    val mechanicalBenefit: String
)

object FeatCatalog {
    val allFeats = listOf(
        // Herkunftstalente (Origin Feats)
        FeatDefinition(
            id = "alert",
            name = "Alert (Wachsam)",
            category = FeatCategory.ORIGIN,
            description = "Stets auf der Hut vor Gefahren.",
            mechanicalBenefit = "+Übungsbonus (+PB) auf Initiative; Initiative mit bereitwilligem Verbündeten tauschen."
        ),
        FeatDefinition(
            id = "savage_attacker",
            name = "Savage Attacker (Brutaler Angreifer)",
            category = FeatCategory.ORIGIN,
            description = "Entfessle vernichtende Waffenschläge.",
            mechanicalBenefit = "1x pro Zug beim Waffentreffer Schadenswürfel 2x werfen und das höhere Ergebnis wählen."
        ),
        FeatDefinition(
            id = "tough",
            name = "Tough (Zäh)",
            category = FeatCategory.ORIGIN,
            description = "Außergewöhnliche Zähigkeit und Lebenskraft.",
            mechanicalBenefit = "+2 maximale Trefferpunkte pro Stufe (+2 HP pro Level)."
        ),
        FeatDefinition(
            id = "magic_initiate",
            name = "Magic Initiate (Magie-Initiat)",
            category = FeatCategory.ORIGIN,
            description = "Grundlegende Magie erlernt.",
            mechanicalBenefit = "2 Zaubertricks (Cantrips) + 1x Zauber 1. Grades frei pro Tag."
        ),
        FeatDefinition(
            id = "lucky",
            name = "Lucky (Glückspilz)",
            category = FeatCategory.ORIGIN,
            description = "Unerklärliches Glück in brenzligen Situationen.",
            mechanicalBenefit = "Glückspunkte in Höhe von PB für Vorteil/Nachteil auf Würfe."
        ),

        // Kampfstil-Talente (Fighting Style Feats - Stufe 2+)
        FeatDefinition(
            id = "defense",
            name = "Defense (Verteidigung)",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Meisterhafte Rüstungsabwehr.",
            mechanicalBenefit = "+1 Rüstungsklasse (AC), solange eine Rüstung getragen wird."
        ),
        FeatDefinition(
            id = "dueling",
            name = "Dueling (Duellieren)",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Gesteigerter Schaden mit Einhandwaffen.",
            mechanicalBenefit = "+2 Schaden bei Angriffen mit einer einhändigen Nahkampfwaffe (keine Zweitwaffe)."
        ),
        FeatDefinition(
            id = "great_weapon_fighting",
            name = "Great Weapon Fighting",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Wuchtige Schwünge mit zweihändigen Waffen.",
            mechanicalBenefit = "1er und 2er auf Schadenswürfeln zweihändiger Waffen zählen als 3."
        ),
        FeatDefinition(
            id = "protection",
            name = "Protection (Beschützer)",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Schütze deine Gefährten mit deinem Schild.",
            mechanicalBenefit = "Reaktion: Feind erhält Nachteil auf Angriff gegen nahen Verbündeten (Schild nötig)."
        ),
        FeatDefinition(
            id = "interception",
            name = "Interception (Abfangen)",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Schläge für deine Verbündeten abfangen.",
            mechanicalBenefit = "Reaktion: Schaden an nahem Verbündeten um 1d10 + PB verringern (Schild oder Waffe nötig)."
        ),
        FeatDefinition(
            id = "blind_fighting",
            name = "Blind Fighting (Blinder Kampf)",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Kämpfen ohne Augenlicht.",
            mechanicalBenefit = "Blindsicht (Blindsight) im Umkreis von 10 Fuß."
        ),
        FeatDefinition(
            id = "blessed_warrior",
            name = "Blessed Warrior (Gesegneter Krieger)",
            category = FeatCategory.FIGHTING_STYLE,
            description = "Mit göttlichen Wundern gesegnet.",
            mechanicalBenefit = "2 Zaubertricks (Cantrips) der Klerikerliste (z. B. Guidance, Sacred Flame)."
        ),

        // Allgemeine Talente (General Feats - Stufe 4+)
        FeatDefinition(
            id = "war_caster",
            name = "War Caster (Kriegsmagier)",
            category = FeatCategory.GENERAL,
            description = "Unerschütterliche Konzentration und Zauberkraft mitten im Getümmel.",
            mechanicalBenefit = "Vorteil auf Konzentrationswürfe; Zaubern mit Waffe & Schild in den Händen; Zauber als Gelegenheitsangriff wirken."
        ),
        FeatDefinition(
            id = "sentinel",
            name = "Sentinel (Wachsamer Wächter)",
            category = FeatCategory.GENERAL,
            description = "Hält Feinde unerbittlich fest und schützt Verbündete.",
            mechanicalBenefit = "Gelegenheitsangriff setzt gegnerisches Tempo auf 0 ft; Gelegenheitsangriff selbst bei 'Rückzug'; Reaktion gegen Angreifer naher Verbündeter."
        ),
        FeatDefinition(
            id = "polearm_master",
            name = "Polearm Master (Stangenwaffenmeister)",
            category = FeatCategory.GENERAL,
            description = "Tödliche Reichweite und schnelle Schläge mit Hellebarde, Pike oder Speer.",
            mechanicalBenefit = "Bonus-Aktion: Schlag mit dem Waffenende (1d4 Wucht); Gelegenheitsangriff, wenn eine Kreatur in deine Reichweite tritt."
        ),
        FeatDefinition(
            id = "heavy_armor_master",
            name = "Heavy Armor Master",
            category = FeatCategory.GENERAL,
            description = "Gepanzert wie eine lebende Festung.",
            mechanicalBenefit = "Reduziert erlittenen Hieb-, Stich- und Wuchtschaden (sowohl magisch als auch nicht-magisch) um deinen Übungsbonus (+PB)!"
        ),
        FeatDefinition(
            id = "great_weapon_master",
            name = "Great Weapon Master",
            category = FeatCategory.GENERAL,
            description = "Verheerende Wucht mit Zweihandwaffen.",
            mechanicalBenefit = "Bei Kritischem Treffer oder Kill: 1 Bonus-Angriff; Angriffe mit Zweihandwaffen erhalten +PB zusätzlichen Waffenschaden."
        ),
        FeatDefinition(
            id = "shield_master",
            name = "Shield Master (Schildmeister)",
            category = FeatCategory.GENERAL,
            description = "Verwendet den Schild sowohl als Waffe als auch als rettende Deckung.",
            mechanicalBenefit = "Bonus-Aktion nach Angriff: Ziel zu Boden werfen (Prone); Schild-Bonus auf DEX-Rettungswürfe; Reaktion: 0 Schaden statt halber Schaden."
        ),
        FeatDefinition(
            id = "inspiring_leader",
            name = "Inspiring Leader",
            category = FeatCategory.GENERAL,
            description = "Inspirierende Worte vor der Schlacht stärken die Moral.",
            mechanicalBenefit = "Nach Rast: Bis zu 6 Gefährten erhalten temporäre HP in Höhe von Charakterstufe + CHA-Modifikator."
        ),
        FeatDefinition(
            id = "mage_slayer",
            name = "Mage Slayer (Magiertöter)",
            category = FeatCategory.GENERAL,
            description = "Gezieltes Vorgehen gegen feindliche Zauberwirker.",
            mechanicalBenefit = "Vorteil auf Saves gegen Zauber im Umkreis von 5 ft; Treffer zwingt Zauberer zu Nachteil auf Konzentrationswürfe; 1x/Tag Save automatisch bestehen."
        ),

        // Tasha's Cauldron of Everything (Ergänzende Talente / Feats)
        FeatDefinition(
            id = "skill_expert",
            name = "Skill Expert (Fertigkeitsexperte • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Vielseitige Meisterschaft in einer ausgewählten Fertigkeit (aus Tasha's Cauldron of Everything).",
            mechanicalBenefit = "+1 auf ein beliebiges Attribut; Übung (Proficiency) in 1 neuen Fertigkeit; Expertise (doppelter Übungsbonus) in 1 geübten Fertigkeit."
        ),
        FeatDefinition(
            id = "fey_touched",
            name = "Fey Touched (Von Feen berührt • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Du hast die Magie der Feenwildnis in dir aufgenommen.",
            mechanicalBenefit = "+1 INT, WIS oder CHA; lerne Misty Step & 1 Zauber (1. Grad, Divination/Enchantment) – je 1x/Tag ohne Zauberslot."
        ),
        FeatDefinition(
            id = "shadow_touched",
            name = "Shadow Touched (Von Schatten berührt • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Die düstere Magie des Schattenfalls durchströmt dich.",
            mechanicalBenefit = "+1 INT, WIS oder CHA; lerne Invisibility & 1 Zauber (1. Grad, Illusion/Necromancy) – je 1x/Tag ohne Zauberslot."
        ),
        FeatDefinition(
            id = "telekinetic",
            name = "Telekinetic (Telekinetisch • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Bewege Objekte und Kreaturen allein mit der Kraft deines Geistes.",
            mechanicalBenefit = "+1 INT, WIS oder CHA; lerne Mage Hand (unsichtbar, +30 ft); Bonus-Aktion: Kreatur in 30 ft 5 ft ziehen/stoßen (STR-Save)."
        ),
        FeatDefinition(
            id = "telepathic",
            name = "Telepathic (Telepathisch • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Sprich lautlos direkt in den Geist anderer Wesen.",
            mechanicalBenefit = "+1 INT, WIS oder CHA; Telepathie (60 ft); 1x/Tag Detect Thoughts ohne Zauberslot."
        ),
        FeatDefinition(
            id = "crusher",
            name = "Crusher (Zerschmetterer • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Vernichtende Wucht mit stumpfen Waffen.",
            mechanicalBenefit = "+1 STR oder CON; 1x/Zug bei Wuchtschaden Ziel 5 ft verschieben; Kritischer Treffer gewährt Vorteil auf alle Angriffe gegen das Ziel bis zu deinem nächsten Zug."
        ),
        FeatDefinition(
            id = "piercer",
            name = "Piercer (Durchbohrer • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Präzise, tiefe Stiche mit Stichwaffen.",
            mechanicalBenefit = "+1 STR oder DEX; 1x/Zug 1 Stichschadenswürfel neu werfen; Kritischer Treffer verursacht +1 zusätzlichen Schadenswürfel."
        ),
        FeatDefinition(
            id = "slasher",
            name = "Slasher (Schlitzer • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Gezielte Hiebe, die Gegner verlangsamen und schwächen.",
            mechanicalBenefit = "+1 STR oder DEX; 1x/Zug bei Hiebschaden -10 ft Tempo; Kritischer Treffer gibt dem Ziel Nachteil auf Angriffe bis zu deinem nächsten Zug."
        ),
        FeatDefinition(
            id = "chef",
            name = "Chef (Meisterkoch • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Herzhafte Mahlzeiten und Leckereien stärken die Moral der Gruppe.",
            mechanicalBenefit = "+1 CON oder WIS; Kurze Rast: +1d8 HP extra pro ausgegebenem Trefferwürfel; Lange Rast: PB Leckereien (Bonus-Aktion: +PB Temp-HP)."
        ),
        FeatDefinition(
            id = "eldritch_adept",
            name = "Eldritch Adept (Okkulter Adept • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Du hast einen Hauch arkaner Hexenmeister-Macht erlernt.",
            mechanicalBenefit = "Lerne 1 Eldritch Invocation (Anrufung) deiner Wahl (ohne weitere Voraussetzung, falls du nicht Hexenmeister bist)."
        ),
        FeatDefinition(
            id = "metamagic_adept",
            name = "Metamagic Adept (Metamagie-Adept • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Forme deine Zauber mit Zauberer-Metamagie um.",
            mechanicalBenefit = "Lerne 2 Metamagie-Optionen und erhalte 2 Zaubereipunkte (Sorcery Points), regenerieren bei Langer Rast."
        ),
        FeatDefinition(
            id = "poisoner",
            name = "Poisoner (Giftmischer • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Meisterhafter Umgang mit Giften und Klingenbeschichtungen.",
            mechanicalBenefit = "Ignoriere Gift-Resistenz; Gift als Bonus-Aktion auftragen; braue in 1 Std. (50 gp) starke Gifte (2d8 Gift + Vergiftet, CON-Save DC 14)."
        ),
        FeatDefinition(
            id = "artificer_initiate",
            name = "Artificer Initiate (Konstrukteur-Initiat • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Grundlagen der magischen Handwerkskunst erlernt.",
            mechanicalBenefit = "1 Artificer-Zaubertrick, 1 Artificer-Zauber (1. Grad, 1x/Tag frei) & Übung mit 1 Artisen-Werkzeug (als Fokus nutzbar)."
        ),
        FeatDefinition(
            id = "gunner",
            name = "Gunner (Schütze • TCoE)",
            category = FeatCategory.GENERAL,
            description = "Schneller und präziser Umgang mit Feuerwaffen.",
            mechanicalBenefit = "+1 DEX; Übung mit Feuerwaffen; Lade-Eigenschaft ignorieren; kein Nachteil auf Fernkampf im Nahkampf (5 ft)."
        )
    )

    /**
     * Anzahl der Start-Herkunftstalente (Stufe 1: Background + ggf. Mensch-Bonus).
     */
    fun getOriginFeatBudget(species: Species = Species.HUMAN): Int =
        if (species == Species.HUMAN) 2 else 1

    /**
     * Maximale Anzahl an Allgemeinen Talenten (General Feats / ASI-Slots auf Stufe 4, 8, 12, 16, 19).
     * Hinweis D&D 2024: Statt eines General Feats darf auch ein weiteres Origin Feat gewählt werden.
     */
    fun getGeneralFeatMax(level: Int): Int {
        var count = 0
        if (level >= 4) count += 1
        if (level >= 8) count += 1
        if (level >= 12) count += 1
        if (level >= 16) count += 1
        if (level >= 19) count += 1
        return count
    }

    /**
     * Zählt, wie viele der gewählten Talente Herkunfts- bzw. Allgemeine Talente sind.
     */
    fun countFeatsByCategory(selectedFeats: Collection<String>): Pair<Int, Int> {
        val originDefs = allFeats.filter { it.category == FeatCategory.ORIGIN }
        var originCount = 0
        var generalCount = 0
        for (entry in selectedFeats) {
            val base = entry.substringBefore(" (")
            val isOrigin = originDefs.any {
                entry.equals(it.name, ignoreCase = true) ||
                    entry.equals(it.id, ignoreCase = true) ||
                    base.equals(it.name.substringBefore(" ("), ignoreCase = true)
            }
            if (isOrigin) originCount++ else generalCount++
        }
        return originCount to generalCount
    }

    /**
     * Berechnet das reguläre Gesamt-Talent-Limit (Origin + General Feats) nach D&D 2024.
     * Kampfstil (`fightingStyle`) und Unterklassen-Eid (`oath`) werden separat gespeichert
     * und zählen daher nicht mehr gegen dieses Limit.
     */
    fun getStandardFeatLimit(level: Int, species: Species = Species.HUMAN): Int =
        getOriginFeatBudget(species) + getGeneralFeatMax(level)
}
