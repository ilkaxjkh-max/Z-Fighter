package com.statsmod;

import com.statsmod.data.PlayerStats;

import java.util.StringJoiner;

/**
 * Lightweight pipe-delimited serializer for PlayerStats, used purely for the
 * S2C network payload (kept simple on purpose: no extra JSON dependency needed).
 * Format:
 * level|exp|expNeeded|freePoints|energyCurrent|energyMax|str|vit|agi|intel|ene|
 * monstersDefeated|lowHealthKills|traitId|perkId|raceId|ownedSkillsCsv|equip0,equip1,equip2,equip3,equip4
 */
public class StatsCodec {

    private static final String SEP = "|";

    public static String encode(PlayerStats s) {
        StringJoiner sj = new StringJoiner(SEP);
        sj.add(String.valueOf(s.level));
        sj.add(String.valueOf(s.exp));
        sj.add(String.valueOf(s.expNeeded));
        sj.add(String.valueOf(s.freePoints));
        sj.add(String.valueOf(s.energyCurrent));
        sj.add(String.valueOf(s.energyMax));
        sj.add(String.valueOf(s.str));
        sj.add(String.valueOf(s.vit));
        sj.add(String.valueOf(s.agi));
        sj.add(String.valueOf(s.intel));
        sj.add(String.valueOf(s.ene));
        sj.add(String.valueOf(s.monstersDefeated));
        sj.add(String.valueOf(s.lowHealthKills));
        sj.add(nullSafe(s.traitId));
        sj.add(nullSafe(s.perkId));
        sj.add(nullSafe(s.raceId));
        sj.add(String.join(",", s.ownedSkills));
        StringJoiner eq = new StringJoiner(",");
        for (String e : s.equippedSkills) eq.add(e == null ? "" : e);
        sj.add(eq.toString());
        return sj.toString();
    }

    public static PlayerStats decode(String data) {
        PlayerStats s = new PlayerStats();
        String[] p = data.split("\\|", -1);
        if (p.length < 18) return s;
        int i = 0;
        s.level = Integer.parseInt(p[i++]);
        s.exp = Integer.parseInt(p[i++]);
        s.expNeeded = Integer.parseInt(p[i++]);
        s.freePoints = Integer.parseInt(p[i++]);
        s.energyCurrent = Integer.parseInt(p[i++]);
        s.energyMax = Integer.parseInt(p[i++]);
        s.str = Integer.parseInt(p[i++]);
        s.vit = Integer.parseInt(p[i++]);
        s.agi = Integer.parseInt(p[i++]);
        s.intel = Integer.parseInt(p[i++]);
        s.ene = Integer.parseInt(p[i++]);
        s.monstersDefeated = Integer.parseInt(p[i++]);
        s.lowHealthKills = Integer.parseInt(p[i++]);
        s.traitId = emptyToNull(p[i++]);
        s.perkId = emptyToNull(p[i++]);
        s.raceId = emptyToNull(p[i++]);
        String owned = p[i++];
        s.ownedSkills.clear();
        if (!owned.isEmpty()) {
            for (String id : owned.split(",")) s.ownedSkills.add(id);
        }
        String equip = p[i++];
        String[] eq = equip.split(",", -1);
        for (int j = 0; j < 5 && j < eq.length; j++) {
            s.equippedSkills[j] = eq[j].isEmpty() ? null : eq[j];
        }
        return s;
    }

    private static String nullSafe(String v) { return v == null ? "" : v; }
    private static String emptyToNull(String v) { return v == null || v.isEmpty() ? null : v; }
}
