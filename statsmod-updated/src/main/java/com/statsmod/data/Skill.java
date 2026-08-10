package com.statsmod.data;

import net.minecraft.util.Identifier;

public class Skill {
    public final String id;
    public final String name;
    public final Rarity rarity;
    public final String description;
    public final int energyCost;
    public final int cooldownSeconds;
    public final String howToGet;

    public Skill(String id, String name, Rarity rarity, String description,
                 int energyCost, int cooldownSeconds, String howToGet) {
        this.id = id;
        this.name = name;
        this.rarity = rarity;
        this.description = description;
        this.energyCost = energyCost;
        this.cooldownSeconds = cooldownSeconds;
        this.howToGet = howToGet;
    }

    /**
     * The icon texture for this skill, resolved by convention from its id:
     * assets/statsmod/textures/skill/<id>.png. Used in the skill grid/equip
     * slots and on the skill description screen.
     */
    public Identifier icon() {
        return Identifier.of("statsmod", "textures/skill/" + id + ".png");
    }
}
