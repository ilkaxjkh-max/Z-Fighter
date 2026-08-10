package com.statsmod.data;

public class Trait {
    public final String id;
    public final String name;
    public final Rarity rarity;
    public final StatType stat;
    public final int amount;

    public Trait(String id, String name, Rarity rarity, StatType stat, int amount) {
        this.id = id;
        this.name = name;
        this.rarity = rarity;
        this.stat = stat;
        this.amount = amount;
    }

    public String label() {
        return name + " (" + rarity.displayName + ")";
    }
}
