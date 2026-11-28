package net.shoresmp.fabric;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.shoresmp.core.WorldSyncEstimator;

/** Lag diagnostics are display-only. No server queries, timers, or allocations per rendered frame. */
public final class ShoreLag {
    private static final WorldSyncEstimator WORLD_SYNC = new WorldSyncEstimator();
    private static final long SECOND = 1_000_000_000L;
    private static Object connection, world, player;
    private static long lastFrame, windowStart, worstFrame, previousWorstFrame;
    private static boolean haveFrame;
    private static long epoch;

    private ShoreLag() { }

    private static void ensureContext(MinecraftClient client) {
        if (connection == client.getNetworkHandler() && world == client.world
                && player == client.player && epoch == ShoreClient.sessionEpoch) return;
        connection = client.getNetworkHandler();
        world = client.world;
        player = client.player;
        epoch = ShoreClient.sessionEpoch;
        WORLD_SYNC.clear();
        haveFrame = false;
        worstFrame = previousWorstFrame = 0;
    }

    // The injection runs after vanilla handles the packet on the client thread.
    public static void observeWorldTime(MinecraftClient client, long ticks) {
        Config c=ShoreClient.config;
        if (c == null || !ShoreHudProfiles.enabled(ShoreHudProfiles.active(client,c),"lagmeter",c.hudLag) || client.isInSingleplayer()
                || client.world == null || client.player == null) return;
        ensureContext(client);
        WORLD_SYNC.observe(ticks, System.nanoTime());
    }

    static void frame(MinecraftClient client) {
        ensureContext(client);
        long now = System.nanoTime();
        long gap = now - lastFrame;
        if (!haveFrame || gap <= 0 || gap >= 3 * SECOND) {
            windowStart = now;
            worstFrame = previousWorstFrame = 0;
        } else {
            worstFrame = Math.max(gap, worstFrame);
            if (now - windowStart >= SECOND) {
                previousWorstFrame = worstFrame;
                windowStart = now;
                worstFrame = 0;
            }
        }
        haveFrame = true;
        lastFrame = now;
    }

    static void clear() {
        WORLD_SYNC.clear();
        connection = world = player = null;
        haveFrame = false;
        worstFrame = previousWorstFrame = 0;
    }

    static String clientLine(MinecraftClient client) {
        int fps = client.getCurrentFps();
        long slowest = Math.max(worstFrame, previousWorstFrame);
        if (fps <= 0) return "Client: measuring FPS";
        if (slowest <= 0) return "Client: " + fps + " FPS";
        return "Client: " + fps + " FPS  |  " + Math.round(slowest / 1_000_000.0) + " ms peak";
    }

    static String networkLine(MinecraftClient client) {
        var handler = client.getNetworkHandler();
        if (handler == null || client.player == null || client.isInSingleplayer()) return "Network: offline";
        var entry = handler.getPlayerListEntry(client.player.getUuid());
        int ping = entry == null ? -1 : entry.getLatency();
        return ping <= 0 ? "Network: ping unavailable" : "Network: " + ping + " ms ping";
    }

    static String worldLine(MinecraftClient client) {
        if (client.isInSingleplayer() || client.getNetworkHandler() == null) return "World sync: not remote";
        double ticksPerSecond = WORLD_SYNC.ticksPerSecond(System.nanoTime());
        if (Double.isNaN(ticksPerSecond)) return "World sync: no estimate";
        return String.format(Locale.ROOT, "World sync: ~%.1f ticks/s", ticksPerSecond);
    }
}
