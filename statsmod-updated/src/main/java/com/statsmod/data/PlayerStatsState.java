package com.statsmod.data;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** World-level save data holding every player's PlayerStats, persisted to the overworld's data folder. */
public class PlayerStatsState extends PersistentState {

    public final Map<UUID, PlayerStats> allStats = new HashMap<>();

    public static PlayerStatsState get(MinecraftServer server) {
        PersistentStateManager manager = server.getOverworld().getPersistentStateManager();
        return manager.getOrCreate(
                new PersistentState.Type<>(PlayerStatsState::new, PlayerStatsState::createFromNbt, null),
                "statsmod_playerdata"
        );
    }

    public PlayerStats getOrCreate(UUID uuid) {
        return allStats.computeIfAbsent(uuid, id -> new PlayerStats());
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound players = new NbtCompound();
        for (Map.Entry<UUID, PlayerStats> e : allStats.entrySet()) {
            players.put(e.getKey().toString(), e.getValue().writeNbt());
        }
        nbt.put("players", players);
        return nbt;
    }

    public static PlayerStatsState createFromNbt(NbtCompound nbt, net.minecraft.registry.wrapper.RegistryWrapper.WrapperLookup lookup) {
        PlayerStatsState state = new PlayerStatsState();
        NbtCompound players = nbt.getCompound("players");
        for (String key : players.getKeys()) {
            try {
                UUID id = UUID.fromString(key);
                state.allStats.put(id, PlayerStats.readNbt(players.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
                // skip malformed entries rather than crash the whole save
            }
        }
        return state;
    }
}
