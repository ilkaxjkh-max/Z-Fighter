package com.statsmod.client;

import com.statsmod.data.PlayerStats;

public class ClientStatsCache {
    private static PlayerStats current = new PlayerStats();

    public static PlayerStats get() { return current; }

    public static void set(PlayerStats stats) { current = stats; }
}
