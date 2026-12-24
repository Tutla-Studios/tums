package net.tutla.tums.common;

import net.tutla.tums.platform.object.Properties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.tutla.tums.Tums;
import net.tutla.tums.platform.GameThread;
import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.platform.Walk;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.EntityWalker;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tums.objects.TumsBlock;
import net.tutla.tums.tums.objects.TumsItem;

import java.util.ArrayList;
import java.util.List;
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

    @Override
    public List<TumsObject> players() {
        List<TumsObject> all = new ArrayList<>();
        run(() -> server.getPlayerList().getPlayers().forEach(player -> all.add(TumsCommon.objects().player("player", player))));
        return all;
    }

    @Override
    public List<String> playerNames() {
        return List.of(server.getPlayerNames());
    }

    @Override
    public TumsObject player(String name) {
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        return player == null ? null : TumsCommon.objects().player("player", player);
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
        Properties.place(x, y, z);
        run(() -> entity(entity).teleportTo(x, y, z));
    }

    @Override
    public void give(Object player, Object item, Integer amount) {
        run(() -> {
            ServerPlayer to = player(player);
            ItemStack stack = TumsItem.stackOf(item);
            if (stack.isEmpty()) throw new IllegalArgumentException("You cannot give " + item);
            int count = amount != null ? amount : item instanceof Blueprint ? stack.getCount() : 1;
            int max = stack.getMaxStackSize();
            if (count < 1 || count > max * 100) {
                throw new IllegalArgumentException("You can give 1 to " + max * 100 + " of " + item + ", not " + count);
            }
            TumsEvents.giving(() -> {
                for (int left = count; left > 0; left -= max) {
                    to.getInventory().placeItemBackInInventory(stack.copyWithCount(Math.min(left, max)), Prediction.SERVER_ONLY);
                }
            });
        });
    }

    private ServerLevel level(String world) {
        if (world == null) return server.overworld();
        Identifier id = Identifier.tryParse(world);
        ServerLevel level = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) throw new IllegalArgumentException("There is no world called " + world);
        return level;
    }

    @Override
    public void place(Blueprint block, String world, int x, int y, int z) {
        run(() -> {
            ServerLevel level = level(world);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isInWorldBounds(pos)) throw new IllegalArgumentException(pos.toShortString() + " is outside of the world");
            level.setBlockAndUpdate(pos, TumsBlock.stateOf(block));
        });
    }

    @Override
    public void spawn(Blueprint blueprint, String world, double x, double y, double z) {
        Properties.place(x, y, z);
        run(() -> {
            ServerLevel level = level(world);
            BlockPos pos = BlockPos.containing(x, y, z);
            if (!level.isPositionEntityTicking(pos)) {
                throw new IllegalArgumentException("Nothing can spawn at " + pos.toShortString() + ", as it is not loaded: no player is near");
            }
            Identifier id = Identifier.tryParse(blueprint.id());
            EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type == null) throw new IllegalArgumentException("There is no entity called " + blueprint.id());
            Entity entity = type.create(level, EntitySpawnReason.COMMAND);
            if (entity == null) throw new IllegalArgumentException(blueprint.id() + " cannot be spawned");
            entity.snapTo(x, y, z, 0, 0);
            if (entity instanceof Mob mob) mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
            if (!level.addFreshEntity(entity)) throw new IllegalArgumentException(blueprint.id() + " could not be spawned");
            try {
                blueprint.applyTo(TumsCommon.objects().of("entity", entity));
            } catch (RuntimeException e) {
                entity.discard();
                throw e;
            }
        });
    }

    @Override
    public Walk.Walker walk(Object entity, Walk.Direction direction) {
        Walk.Walker[] walker = {null};
        run(() -> walker[0] = new EntityWalker(this, TumsCommon.objects().of("entity", entity(entity)), direction));
        return walker[0];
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
