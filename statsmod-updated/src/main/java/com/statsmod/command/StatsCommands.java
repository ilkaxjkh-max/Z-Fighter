package com.statsmod.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.statsmod.StatsMod;
import com.statsmod.data.GameData;
import com.statsmod.data.Perk;
import com.statsmod.data.PlayerStats;
import com.statsmod.data.Race;
import com.statsmod.data.StatType;
import com.statsmod.data.Trait;
import com.statsmod.network.NetPayloads;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class StatsCommands {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {

            // /stats  -> open the stats GUI (client is told via an S2C "open" style sync + client keybind logic
            //            also listens for this; simplest reliable approach: send an open-screen S2C payload)
            dispatcher.register(literal("stats").executes(ctx -> {
                ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                PlayerStats stats = StatsMod.getStats(player);
                StatsMod.syncTo(player, stats);
                ServerPlayNetworking.send(player, new NetPayloads.SyncStatsPayload(
                        com.statsmod.StatsCodec.encode(stats)));
                player.sendMessage(Text.literal("[Stats] Use the M key (default) to open your stats screen."), false);
                return 1;
            }));

            // /skills -> same idea, points the player to the N key
            dispatcher.register(literal("skills").executes(ctx -> {
                ctx.getSource().sendFeedback(() -> Text.literal("[Skills] Use the N key (default) to open your skills screen."), false);
                return 1;
            }));

            // /giveexp <amount> [player]
            dispatcher.register(literal("giveexp")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(argument("amount", IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                PlayerStats stats = StatsMod.getStats(player);
                                stats.addExp(amount);
                                StatsMod.syncTo(player, stats);
                                ctx.getSource().sendFeedback(() -> Text.literal("Gave " + amount + " exp."), true);
                                return 1;
                            })));

            // /giveskill <skillId>
            dispatcher.register(literal("giveskill")
                    .requires(src -> src.hasPermissionLevel(2))
                    .then(argument("skillId", StringArgumentType.word())
                            .executes(ctx -> {
                                ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                String id = StringArgumentType.getString(ctx, "skillId");
                                if (GameData.skillById(id) == null) {
                                    ctx.getSource().sendError(Text.literal("Unknown skill id: " + id));
                                    return 0;
                                }
                                PlayerStats stats = StatsMod.getStats(player);
                                if (!stats.ownedSkills.contains(id)) stats.ownedSkills.add(id);
                                StatsMod.syncTo(player, stats);
                                ctx.getSource().sendFeedback(() -> Text.literal("You learned " + id + "!"), true);
                                return 1;
                            })));

            // /traits - lists every trait in the pool with its stat bonus and rarity, in chat
            dispatcher.register(literal("traits").executes(ctx -> {
                ctx.getSource().sendFeedback(() -> Text.literal("\u00A7b\u00A7l\u2726 Traits \u2726"), false);
                for (Trait t : GameData.TRAITS) {
                    ctx.getSource().sendFeedback(() -> statLine(t.name, t.rarity, t.stat, t.amount), false);
                }
                return 1;
            }));

            // /perks - same idea for perks
            dispatcher.register(literal("perks").executes(ctx -> {
                ctx.getSource().sendFeedback(() -> Text.literal("\u00A7b\u00A7l\u2726 Perks \u2726"), false);
                for (Perk p : GameData.PERKS) {
                    ctx.getSource().sendFeedback(() -> statLine(p.name, p.rarity, p.stat, p.amount), false);
                }
                return 1;
            }));

            // /races - same idea for races
            dispatcher.register(literal("races").executes(ctx -> {
                ctx.getSource().sendFeedback(() -> Text.literal("\u00A7b\u00A7l\u2726 Races \u2726"), false);
                for (Race r : GameData.RACES) {
                    ctx.getSource().sendFeedback(() -> statLine(r.name, r.rarity, r.stat, r.amount), false);
                }
                return 1;
            }));

            // /rerolltraits - admin utility to force a re-roll of trait/perk/race
            dispatcher.register(literal("rerolltraits")
                    .requires(src -> src.hasPermissionLevel(2))
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        PlayerStats stats = StatsMod.getStats(player);
                        stats.traitId = GameData.randomTrait().id;
                        stats.perkId = GameData.randomPerk().id;
                        stats.raceId = GameData.randomRace().id;
                        StatsMod.syncTo(player, stats);
                        ctx.getSource().sendFeedback(() -> Text.literal("Traits, perks and race re-rolled."), true);
                        return 1;
                    }));
        });
    }

    /** Builds a colored "Name (Rarity)  +amount STAT  x power = +total" chat line for /traits and /perks. */
    private static Text statLine(String name, com.statsmod.data.Rarity rarity, StatType stat, int amount) {
        MutableText line = Text.literal(name + " (" + rarity.displayName + ")")
                .styled(style -> style.withColor(TextColor.fromRgb(rarity.color)));
        line.append(Text.literal("  +" + amount + " " + stat.name())
                .styled(style -> style.withColor(TextColor.fromRgb(0xCCCCCC))));
        line.append(Text.literal("  (x" + rarity.power + " rarity \u2192 +" + (amount * rarity.power) + " total)")
                .styled(style -> style.withColor(TextColor.fromRgb(0x888888))));
        return line;
    }
}
