package com.statsmod.data;

/** The 6 rarity tiers used by Traits, Perks and Races. Higher ordinal = stronger bonus. */
public enum Rarity {
    COMMON("Common", 0xAAAAAA, 1),
    UNCOMMON("Uncommon", 0x55FF55, 2),
    RARE("Rare", 0x5555FF, 3),
    EPIC("Epic", 0xAA00AA, 4),
    LEGENDARY("Legendary", 0xFFFF55, 5),
    MYTHICAL("Mythical", 0xFF5555, 7);

    public final String displayName;
    public final int color; // 0xRRGGBB
    public final int power; // scales bonus amount

    Rarity(String displayName, int color, int power) {
        this.displayName = displayName;
        this.color = color;
        this.power = power;
    }

    public static Rarity byId(int id) {
        Rarity[] v = values();
        if (id < 0 || id >= v.length) return COMMON;
        return v[id];
    }
}
