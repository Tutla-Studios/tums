package net.tutla.tums.common;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.tutla.tums.Tums;
import net.tutla.tums.platform.GameThread;
import net.tutla.tums.platform.ServerActions;

import java.util.Locale;

/** The server effects on Fabric and NeoForge, for a dedicated server or the one inside a singleplayer game. */
public final class TumsServerActions implements ServerActions {
    private final MinecraftServer server;

    TumsServerActions(MinecraftServer server) {
        this.server = server;
    }

    /** The ones of the server that is running. Throws IllegalStateException if none is */
    public static TumsServerActions current() {
        if (Tums.getServerActions() instanceof TumsServerActions actions) return actions;
        throw new IllegalStateException("There is no server running here");
    }

    public MinecraftServer server() {
        return server;
    }

    @Override
    public void run(Runnable action) {
        GameThread.run(server, action);
    }

    // The target can be a client's copy of an entity, or a player who has respawned since: always look up the
    // one the server has now
    private ServerPlayer player(Object target) {
        ServerPlayer player = target instanceof Entity entity
                ? server.getPlayerList().getPlayer(entity.getUUID())
                : server.getPlayerList().getPlayerByName(String.valueOf(target));
        if (player != null) return player;
        if (target instanceof Entity entity && server.getPlayerList().getPlayer(entity.getUUID()) == null
                && !(entity instanceof net.minecraft.world.entity.player.Player)) {
            throw new IllegalArgumentException(entity.getName().getString() + " is not a player");
        }
        throw new IllegalArgumentException("Player " + name(target) + " is not online");
    }

    /** @return the server's entity for a client's copy of it, an older one, or a player's name */
    public Entity entity(Object target) {
        if (!(target instanceof Entity entity) || entity instanceof net.minecraft.world.entity.player.Player) return player(target);
        for (ServerLevel level : server.getAllLevels()) {
            Entity found = level.getEntity(entity.getUUID());
            if (found != null) return found;
        }
        throw new IllegalArgumentException(name(target) + " is not in the world anymore");
    }

    private LivingEntity living(Object target) {
        if (entity(target) instanceof LivingEntity living) return living;
        throw new IllegalArgumentException(name(target) + " has no health");
    }

    private static String name(Object target) {
        return target instanceof Entity entity ? entity.getName().getString() : String.valueOf(target);
    }

    @Override
    public void send(Object player, String text) {
        run(() -> player(player).sendSystemMessage(Component.literal(text)));
    }

    @Override
    public void broadcast(String text) {
        run(() -> server.getPlayerList().broadcastSystemMessage(Component.literal(text), false));
    }

    @Override
    public void title(Object player, String title, String subtitle) {
        run(() -> {
            ServerPlayer to = player(player);
            to.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
            to.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        });
    }

    @Override
    public void actionbar(Object player, String text) {
        run(() -> player(player).sendOverlayMessage(Component.literal(text)));
    }

    @Override
    public void teleport(Object entity, double x, double y, double z) {
        run(() -> entity(entity).teleportTo(x, y, z));
    }

    @Override
    public void give(Object player, String item, int amount) {
        run(() -> {
            ServerPlayer to = player(player);
            Identifier id = Identifier.tryParse(item.toLowerCase(Locale.ROOT));
            Item type = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (type == null || type == Items.AIR) throw new IllegalArgumentException("There is no item called " + item);
            int stack = type.getDefaultMaxStackSize();
            if (amount < 1 || amount > stack * 100) {
                throw new IllegalArgumentException("You can give 1 to " + stack * 100 + " of " + item + ", not " + amount);
            }
            for (int left = amount; left > 0; left -= stack) {
                to.getInventory().placeItemBackInInventory(new ItemStack(type, Math.min(left, stack)), Prediction.SERVER_ONLY);
            }
        });
    }

    @Override
    public void heal(Object entity, Double amount) {
        if (amount != null && amount < 0) throw new IllegalArgumentException("You cannot heal by less than 0");
        run(() -> {
            LivingEntity living = living(entity);
            living.heal(amount == null ? living.getMaxHealth() : amount.floatValue());
        });
    }

    @Override
    public void damage(Object entity, double amount) {
        if (amount < 0) throw new IllegalArgumentException("You cannot damage by less than 0");
        run(() -> {
            LivingEntity living = living(entity);
            living.hurtServer((ServerLevel) living.level(), living.damageSources().generic(), (float) amount);
        });
    }

    @Override
    public void kill(Object entity) {
        run(() -> {
            Entity target = entity(entity);
            target.kill((ServerLevel) target.level());
        });
    }

    @Override
    public void gamemode(Object player, String gamemode) {
        run(() -> {
            GameType type = GameType.byName(gamemode.toLowerCase(Locale.ROOT), null);
            if (type == null) throw new IllegalArgumentException("There is no gamemode called " + gamemode);
            player(player).setGameMode(type);
        });
    }

    @Override
    public void kick(Object player, String reason) {
        run(() -> player(player).connection.disconnect(Component.literal(reason)));
    }

    @Override
    public void runCommand(String command) {
        run(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }
}
