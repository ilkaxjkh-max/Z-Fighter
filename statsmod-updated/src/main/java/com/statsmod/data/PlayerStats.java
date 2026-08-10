package com.statsmod.data;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

import java.util.ArrayList;
import java.util.List;

/** Holds every RPG stat, resource and progression value for one player. */
public class PlayerStats {

    public int level = 1;
    public int exp = 0;
    public int expNeeded = 100;
    public int freePoints = 0;

    public int energyCurrent = 3;
    public int energyMax = 3;
    /** Fractional energy regen carried between ticks - not persisted, resets harmlessly on rejoin. */
    public transient float energyRegenAccum = 0f;

    public int str = 0;
    public int vit = 0;
    public int agi = 0;
    public int intel = 0;
    public int ene = 0;

    public int monstersDefeated = 0;
    /** Monsters defeated while below 20% health - tracked to auto-unlock Instant Regeneration. */
    public int lowHealthKills = 0;

    public String traitId = null;
    public String perkId = null;
    public String raceId = null;
    public boolean rolledOnce = false;

    /** Skill ids the player has unlocked, in slot order (5 equip slots, index -1 = unequipped). */
    public List<String> ownedSkills = new ArrayList<>();
    public String[] equippedSkills = new String[5];
    public long[] skillCooldownEndTick = new long[64]; // generous fixed cooldown tracker keyed by skill index

    /**
     * Total bonus a given stat gets from the player's rolled trait/perk/race.
     * Each source's amount is scaled by its rarity's power, so a Legendary trait
     * grants a much bigger boost than a Common one for the same base amount.
     */
    public int bonusFor(StatType type) {
        int bonus = 0;
        Trait t = GameData.traitById(traitId);
        if (t != null && t.stat == type) bonus += t.amount * t.rarity.power;
        Perk p = GameData.perkById(perkId);
        if (p != null && p.stat == type) bonus += p.amount * p.rarity.power;
        Race r = GameData.raceById(raceId);
        if (r != null && r.stat == type) bonus += r.amount * r.rarity.power;
        return bonus;
    }

    public int effStr() { return str + bonusFor(StatType.STR); }
    public int effVit() { return vit + bonusFor(StatType.VIT); }
    public int effAgi() { return agi + bonusFor(StatType.AGI); }
    public int effInt() { return intel + bonusFor(StatType.INT); }
    public int effEne() { return ene + bonusFor(StatType.ENE); }

    public int maxHealthBonus() {
        return effVit() * 4;
    }

    public int meleeDamageBonus() {
        return effStr();
    }

    public int magicDamageBonus() {
        return effInt();
    }

    public double dodgeChance() {
        return effAgi() * 0.005;
    }

    public double moveSpeedBonus() {
        return effAgi() * 0.005;
    }

    public int computedEnergyMax() {
        return 3 + (effEne() * 2);
    }

    /** Energy regenerated per second: a small base trickle, plus +0.10/sec for every point of effective ENE. */
    public float energyRegenPerSecond() {
        return 0.05f + (0.10f * effEne());
    }

    public int expNeededFor(int lvl) {
        double need = 100.0;
        for (int i = 1; i < lvl; i++) need *= 1.30;
        return (int) Math.round(need);
    }

    public void addExp(int amount) {
        exp += amount;
        while (exp >= expNeeded) {
            exp -= expNeeded;
            level++;
            freePoints += 3;
            expNeeded = expNeededFor(level);
        }
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("level", level);
        nbt.putInt("exp", exp);
        nbt.putInt("expNeeded", expNeeded);
        nbt.putInt("freePoints", freePoints);
        nbt.putInt("energyCurrent", energyCurrent);
        nbt.putInt("energyMax", energyMax);
        nbt.putInt("str", str);
        nbt.putInt("vit", vit);
        nbt.putInt("agi", agi);
        nbt.putInt("intel", intel);
        nbt.putInt("ene", ene);
        nbt.putInt("monstersDefeated", monstersDefeated);
        nbt.putInt("lowHealthKills", lowHealthKills);
        if (traitId != null) nbt.putString("traitId", traitId);
        if (perkId != null) nbt.putString("perkId", perkId);
        if (raceId != null) nbt.putString("raceId", raceId);
        nbt.putBoolean("rolledOnce", rolledOnce);

        NbtList ownedList = new NbtList();
        for (String s : ownedSkills) ownedList.add(NbtString.of(s));
        nbt.put("ownedSkills", ownedList);

        NbtList equipList = new NbtList();
        for (String s : equippedSkills) equipList.add(NbtString.of(s == null ? "" : s));
        nbt.put("equippedSkills", equipList);

        return nbt;
    }

    public static PlayerStats readNbt(NbtCompound nbt) {
        PlayerStats p = new PlayerStats();
        p.level = nbt.getInt("level");
        p.exp = nbt.getInt("exp");
        p.expNeeded = nbt.contains("expNeeded") ? nbt.getInt("expNeeded") : 100;
        p.freePoints = nbt.getInt("freePoints");
        p.energyCurrent = nbt.contains("energyCurrent") ? nbt.getInt("energyCurrent") : 3;
        p.energyMax = nbt.contains("energyMax") ? nbt.getInt("energyMax") : 3;
        p.str = nbt.getInt("str");
        p.vit = nbt.getInt("vit");
        p.agi = nbt.getInt("agi");
        p.intel = nbt.getInt("intel");
        p.ene = nbt.getInt("ene");
        p.monstersDefeated = nbt.getInt("monstersDefeated");
        p.lowHealthKills = nbt.contains("lowHealthKills") ? nbt.getInt("lowHealthKills") : 0;
        p.traitId = nbt.contains("traitId") ? nbt.getString("traitId") : null;
        p.perkId = nbt.contains("perkId") ? nbt.getString("perkId") : null;
        p.raceId = nbt.contains("raceId") ? nbt.getString("raceId") : null;
        p.rolledOnce = nbt.getBoolean("rolledOnce");

        p.ownedSkills = new ArrayList<>();
        if (nbt.contains("ownedSkills")) {
            NbtList list = nbt.getList("ownedSkills", 8); // 8 = string tag id
            for (int i = 0; i < list.size(); i++) p.ownedSkills.add(list.getString(i));
        }

        p.equippedSkills = new String[5];
        if (nbt.contains("equippedSkills")) {
            NbtList list = nbt.getList("equippedSkills", 8);
            for (int i = 0; i < list.size() && i < 5; i++) {
                String v = list.getString(i);
                p.equippedSkills[i] = v.isEmpty() ? null : v;
            }
        }
        p.level = Math.max(p.level, 1);
        if (p.expNeeded <= 0) p.expNeeded = 100;
        return p;
    }
}
