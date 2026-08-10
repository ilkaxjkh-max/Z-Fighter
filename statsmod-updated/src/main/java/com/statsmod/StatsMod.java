package com.statsmod;

import com.statsmod.command.StatsCommands;
import com.statsmod.data.*;
import com.statsmod.network.NetPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.UUID;

public class StatsMod implements ModInitializer {

    public static final String MOD_ID = "statsmod";

    private int tickCounter = 0;

    @Override
    public void onInitialize() {
        registerPayloads();
        registerServerReceivers();
        registerEvents();
        StatsCommands.register();
    }

    private void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(NetPayloads.SpendPointPayload.ID, NetPayloads.SpendPointPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(NetPayloads.UseSkillPayload.ID, NetPayloads.UseSkillPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(NetPayloads.EquipSkillPayload.ID, NetPayloads.EquipSkillPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NetPayloads.SyncStatsPayload.ID, NetPayloads.SyncStatsPayload.CODEC);
    }

    private void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(NetPayloads.SpendPointPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                PlayerStats stats = getStats(player);
                if (stats.freePoints <= 0) return;
                switch (payload.stat()) {
                    case "STR" -> stats.str++;
                    case "VIT" -> stats.vit++;
                    case "AGI" -> stats.agi++;
                    case "INT" -> stats.intel++;
                    case "ENE" -> { stats.ene++; stats.energyMax = stats.computedEnergyMax(); }
                    default -> { return; }
                }
                stats.freePoints--;
                applyAttributes(player, stats);
                syncTo(player, stats);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(NetPayloads.UseSkillPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                PlayerStats stats = getStats(player);
                int slot = payload.slot();
                if (slot < 0 || slot >= stats.equippedSkills.length) return;
                String skillId = stats.equippedSkills[slot];
                if (skillId == null) return;
                Skill skill = GameData.skillById(skillId);
                if (skill == null) return;

                long now = player.getWorld().getTime();
                if (now < stats.skillCooldownEndTick[slot]) return; // still on cooldown
                if (stats.energyCurrent < skill.energyCost) return; // not enough energy

                stats.energyCurrent -= skill.energyCost;
                stats.skillCooldownEndTick[slot] = now + (skill.cooldownSeconds * 20L);

                if (skill.id.equals("instant_regeneration")) {
                    player.setHealth(player.getMaxHealth());
                }
                syncTo(player, stats);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(NetPayloads.EquipSkillPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                PlayerStats stats = getStats(player);
                int slot = payload.slot();
                if (slot < 0 || slot >= stats.equippedSkills.length) return;
                if (payload.skillId().isEmpty()) {
                    stats.equippedSkills[slot] = null;
                } else if (stats.ownedSkills.contains(payload.skillId())) {
                    stats.equippedSkills[slot] = payload.skillId();
                }
                syncTo(player, stats);
            });
        });
    }

    private void registerEvents() {
        // First-join roll: trait, perk and race are each randomly rolled ONCE per player.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            PlayerStats stats = getStats(player);
            if (!stats.rolledOnce) {
                stats.traitId = GameData.randomTrait().id;
                stats.perkId = GameData.randomPerk().id;
                stats.raceId = GameData.randomRace().id;
                stats.rolledOnce = true;
            }
            stats.energyMax = stats.computedEnergyMax();
            applyAttributes(player, stats);
            syncTo(player, stats);
        });

        // Sheep give 75 exp when killed by a player.
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof SheepEntity)) return;
            if (!(damageSource.getAttacker() instanceof ServerPlayerEntity player)) return;
            PlayerStats stats = getStats(player);
            stats.monstersDefeated++;

            // Instant Regeneration is earned, not given: land the killing blow while on the brink of
            // death (below 20% health) 50 times and the skill awakens on its own.
            boolean onTheBrink = player.getMaxHealth() > 0 && (player.getHealth() / player.getMaxHealth()) < 0.2f;
            if (onTheBrink && !stats.ownedSkills.contains("instant_regeneration")) {
                stats.lowHealthKills++;
                if (stats.lowHealthKills >= 50) {
                    stats.ownedSkills.add("instant_regeneration");
                    player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP,
                            SoundCategory.PLAYERS, 1.0f, 1.0f);
                    if (player.getWorld() instanceof ServerWorld serverWorld) {
                        serverWorld.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                                player.getX(), player.getY() + 1, player.getZ(), 40, 0.5, 0.75, 0.5, 0.35);
                    }
                    player.sendMessage(Text.literal(
                            "\u00A7d\u00A7l\u2726 Skill Awakened: Instant Regeneration \u2726\n" +
                            "\u00A77Forged from staring down death 50 times and walking away."), false);
                }
            }

            stats.addExp(75);
            syncTo(player, stats);
        });

        // Energy regenerates passively over time: a small base trickle, boosted by ENE (see
        // PlayerStats#energyRegenPerSecond). Runs once per second per online player.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            if (tickCounter < 20) return;
            tickCounter = 0;

            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                PlayerStats stats = getStats(player);
                if (stats.energyCurrent >= stats.energyMax) {
                    stats.energyRegenAccum = 0f;
                    continue;
                }
                stats.energyRegenAccum += stats.energyRegenPerSecond();
                if (stats.energyRegenAccum >= 1f) {
                    int whole = (int) stats.energyRegenAccum;
                    stats.energyCurrent = Math.min(stats.energyMax, stats.energyCurrent + whole);
                    stats.energyRegenAccum -= whole;
                    syncTo(player, stats);
                }
            }
        });
    }

    /** Fetch (or create) this player's stats from the world save data. */
    public static PlayerStats getStats(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        UUID uuid = player.getUuid();
        PlayerStatsState state = PlayerStatsState.get(server);
        return state.getOrCreate(uuid);
    }

    /**
     * Pushes STR/VIT/AGI onto the player's REAL entity attributes so the stat points
     * actually do something in-game (not just numbers sitting in the GUI).
     * Each modifier uses a fixed id so re-applying replaces the old value instead of stacking.
     */
    public static void applyAttributes(ServerPlayerEntity player, PlayerStats stats) {
        // NOTE: guards below check the *effective* totals (spent points + trait/perk/race bonus),
        // not just spent points - otherwise a trait/perk/race bonus on a stat nobody has put points
        // into yet would silently fail to apply.
        EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            Identifier id = Identifier.of(MOD_ID, "vit_bonus");
            maxHealth.removeModifier(id);
            if (stats.effVit() > 0) {
                maxHealth.addPersistentModifier(new EntityAttributeModifier(
                        id, stats.maxHealthBonus(), EntityAttributeModifier.Operation.ADD_VALUE));
            }
        }

        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) {
            Identifier id = Identifier.of(MOD_ID, "agi_bonus");
            speed.removeModifier(id);
            if (stats.effAgi() > 0) {
                speed.addPersistentModifier(new EntityAttributeModifier(
                        id, stats.moveSpeedBonus(), EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }

        EntityAttributeInstance attackDamage = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attackDamage != null) {
            Identifier id = Identifier.of(MOD_ID, "str_bonus");
            attackDamage.removeModifier(id);
            if (stats.effStr() > 0) {
                attackDamage.addPersistentModifier(new EntityAttributeModifier(
                        id, stats.meleeDamageBonus(), EntityAttributeModifier.Operation.ADD_VALUE));
            }
        }

        // Keep current health valid against the (possibly just-changed) real max health.
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth()));
    }

    /** Push this player's current stats to their own client and flag the save data as dirty. */
    public static void syncTo(ServerPlayerEntity player, PlayerStats stats) {
        PlayerStatsState.get(player.getServer()).markDirty();
        ServerPlayNetworking.send(player, new NetPayloads.SyncStatsPayload(StatsCodec.encode(stats)));
    }
}
