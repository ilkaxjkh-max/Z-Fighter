package com.statsmod.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Central place holding every trait, perk, race and skill in the mod. */
public class GameData {

    public static final List<Trait> TRAITS = new ArrayList<>();
    public static final List<Perk> PERKS = new ArrayList<>();
    public static final List<Race> RACES = new ArrayList<>();
    public static final List<Skill> SKILLS = new ArrayList<>();

    static {
        // ---- 5 common Traits (rolled once per new world join) ----
        TRAITS.add(new Trait("brawler", "Brawler", Rarity.COMMON, StatType.STR, 1));
        TRAITS.add(new Trait("sturdy", "Sturdy", Rarity.COMMON, StatType.VIT, 1));
        TRAITS.add(new Trait("swift", "Swift", Rarity.COMMON, StatType.AGI, 1));
        TRAITS.add(new Trait("keen_mind", "Keen Mind", Rarity.COMMON, StatType.INT, 1));
        TRAITS.add(new Trait("well_spring", "Well Spring", Rarity.COMMON, StatType.ENE, 1));

        // ---- 5 common Perks (rolled once per new world join) ----
        PERKS.add(new Perk("iron_fists", "Iron Fists", Rarity.COMMON, StatType.STR, 1));
        PERKS.add(new Perk("thick_skin", "Thick Skin", Rarity.COMMON, StatType.VIT, 1));
        PERKS.add(new Perk("light_footed", "Light Footed", Rarity.COMMON, StatType.AGI, 1));
        PERKS.add(new Perk("focused", "Focused", Rarity.COMMON, StatType.INT, 1));
        PERKS.add(new Perk("second_wind", "Second Wind", Rarity.COMMON, StatType.ENE, 1));

        // ---- Races, one per rarity tier, each favouring a different stat ----
        RACES.add(new Race("human", "Human", Rarity.COMMON, StatType.VIT, 1));
        RACES.add(new Race("half_elf", "Half-Elf", Rarity.UNCOMMON, StatType.AGI, 2));
        RACES.add(new Race("dwarf", "Dwarf", Rarity.RARE, StatType.STR, 3));
        RACES.add(new Race("high_elf", "High Elf", Rarity.EPIC, StatType.INT, 4));
        RACES.add(new Race("phoenixborn", "Phoenixborn", Rarity.LEGENDARY, StatType.ENE, 5));
        RACES.add(new Race("voidwalker", "Voidwalker", Rarity.MYTHICAL, StatType.STR, 7));

        // ---- Skills ----
        SKILLS.add(new Skill(
                "instant_regeneration",
                "Instant Regeneration",
                Rarity.RARE,
                "Channel raw energy to instantly mend your wounds.",
                10,
                20,
                "Defeat 50 monsters while below 20% health to awaken this skill."
        ));
    }

    private static final Random RANDOM = new Random();

    public static Trait randomTrait() {
        return TRAITS.get(RANDOM.nextInt(TRAITS.size()));
    }

    public static Perk randomPerk() {
        return PERKS.get(RANDOM.nextInt(PERKS.size()));
    }

    public static Race randomRace() {
        return RACES.get(RANDOM.nextInt(RACES.size()));
    }

    public static Skill skillById(String id) {
        for (Skill s : SKILLS) if (s.id.equals(id)) return s;
        return null;
    }

    public static Trait traitById(String id) {
        if (id == null) return null;
        for (Trait t : TRAITS) if (t.id.equals(id)) return t;
        return null;
    }

    public static Perk perkById(String id) {
        if (id == null) return null;
        for (Perk p : PERKS) if (p.id.equals(id)) return p;
        return null;
    }

    public static Race raceById(String id) {
        if (id == null) return null;
        for (Race r : RACES) if (r.id.equals(id)) return r;
        return null;
    }
}
