package com.elemental;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Server-side mana. Resets to full when the server restarts. */
public final class Mana {
    public static final int MAX = 100;
    private static final Map<UUID, Integer> VALUES = new HashMap<>();

    public static int get(UUID id) {
        return VALUES.getOrDefault(id, MAX);
    }

    public static boolean spend(UUID id, int cost) {
        if (get(id) < cost) return false;
        VALUES.put(id, get(id) - cost);
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            VALUES.put(p.getUUID(), Math.min(MAX, get(p.getUUID()) + 2));
        }
    }
}
