package net.tutla.tums.common;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fires the events about something changing (sneaking, gamemode, weather...) by comparing every tick with the
 * one before. Neither loader has an event for all of these, and this way both fire them at the same moment.
 * Only used from the server's thread.
 */
final class PlayerTracker {
    private record State(boolean sneaking, boolean sprinting, boolean sleeping, String gamemode, int level, String world) {
        static State of(ServerPlayer player) {
            return new State(player.isShiftKeyDown(), player.isSprinting(), player.isSleeping(),
                    player.gameMode().getName(), player.experienceLevel, TumsEvents.worldId(player.level()));
        }
    }

    private Map<UUID, State> players = new HashMap<>();
    private final Map<String, String> weather = new HashMap<>();

    void tick(MinecraftServer server) {
        Map<UUID, State> now = new HashMap<>(); // a new map, so players who left are forgotten
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            State state = State.of(player);
            now.put(player.getUUID(), state);
            State before = players.get(player.getUUID());
            if (before != null && !before.equals(state)) compare(player, before, state);
        }
        players = now;

        String current = server.getWorldData().overworldData().isRaining()
                ? (server.getWorldData().overworldData().isThundering() ? "thunder" : "rain")
                : "clear";
        for (ServerLevel level : server.getAllLevels()) {
            if (!level.canHaveWeather()) continue;
            String world = TumsEvents.worldId(level);
            String before = weather.put(world, current);
            if (before != null && !before.equals(current)) TumsEvents.weatherChange(world, current);
        }
    }

    private static void compare(ServerPlayer player, State before, State now) {
        if (before.sneaking != now.sneaking) TumsEvents.player("PLAYER_SNEAK", player, "event_sneaking", now.sneaking);
        if (before.sprinting != now.sprinting) TumsEvents.player("PLAYER_SPRINT", player, "event_sprinting", now.sprinting);
        if (before.sleeping != now.sleeping) TumsEvents.player(now.sleeping ? "PLAYER_SLEEP" : "PLAYER_WAKE", player);
        if (!before.gamemode.equals(now.gamemode)) {
            TumsEvents.player("GAMEMODE_CHANGE", player, "event_old_gamemode", before.gamemode, "event_gamemode", now.gamemode);
        }
        if (before.level != now.level) {
            TumsEvents.player("LEVEL_CHANGE", player, "event_old_level", (double) before.level, "event_level", (double) now.level);
        }
        if (!before.world.equals(now.world)) {
            TumsEvents.player("WORLD_CHANGE", player, "event_from", before.world, "event_to", now.world);
        }
    }
}
