package net.tutla.tums.paper;

import java.util.function.Consumer;
import net.tutla.tums.Tums;
import net.tutla.tums.platform.object.Properties;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import net.tutla.tums.platform.GameThread;
import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.platform.Walk;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.EntityWalker;
import net.tutla.tums.platform.object.TumsObject;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The server effects. Only Bukkit API is used, so this works on Spigot too. */
@SuppressWarnings("deprecation") // Paper deprecates the text methods Spigot has for ones only it has
final class TumsPaperActions implements ServerActions {
    private static final int MAX_SIZE = 30_000_000; // how far a world goes

    private final Plugin plugin;

    TumsPaperActions(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run(Runnable action) {
        if (!plugin.isEnabled()) throw new IllegalStateException("The server is stopping");
        GameThread.run(task -> {
            if (Bukkit.isPrimaryThread()) task.run(); else Bukkit.getScheduler().runTask(plugin, task);
        }, action);
    }

    /** Runs something on the server's thread, for reading a player, entity, item or block again. Null while it stops */
    static Consumer<Runnable> game() {
        ServerActions actions = Tums.getServerActions();
        return actions == null ? null : actions::run;
    }

    @Override
    public List<TumsObject> players() {
        List<TumsObject> all = new ArrayList<>();
        run(() -> Bukkit.getOnlinePlayers().forEach(player -> all.add(new PaperPlayer("player", player))));
        return all;
    }

    @Override
    public List<String> playerNames() {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
    }

    @Override
    public TumsObject player(String name) {
        Player player = Bukkit.getPlayerExact(name);
        return player == null ? null : new PaperPlayer("player", player);
    }

    // a player who left and came back, or an entity whose chunk was loaded again, is another object: always look
    // up the one the server has now
    private static Player player(Object target) {
        if (target instanceof Entity entity && !(entity instanceof Player)) {
            throw new IllegalArgumentException(entity.getName() + " is not a player");
        }
        Player player = target instanceof Player p ? Bukkit.getPlayer(p.getUniqueId()) : Bukkit.getPlayerExact(String.valueOf(target));
        if (player == null) throw new IllegalArgumentException("Player " + name(target) + " is not online");
        return player;
    }

    static Entity entity(Object target) {
        if (!(target instanceof Entity entity) || entity instanceof Player) return player(target);
        Entity found = Bukkit.getEntity(entity.getUniqueId());
        if (found == null) throw new IllegalArgumentException(name(target) + " is not in the world anymore");
        return found;
    }

    private static Damageable living(Object target) {
        if (entity(target) instanceof Damageable living) return living;
        throw new IllegalArgumentException(name(target) + " has no health");
    }

    private static String name(Object target) {
        return target instanceof Entity entity ? entity.getName() : String.valueOf(target);
    }

    @Override
    public void send(Object player, String text) {
        run(() -> player(player).sendMessage(text));
    }

    @Override
    public void title(Object player, String title, String subtitle) {
        run(() -> player(player).sendTitle(title, subtitle, 10, 70, 20)); // the game's own timings
    }

    @Override
    public void actionbar(Object player, String text) {
        run(() -> player(player).spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(text)));
    }

    @Override
    public void teleport(Object entity, double x, double y, double z) {
        Properties.place(x, y, z);
        run(() -> {
            Entity target = entity(entity);
            Location from = target.getLocation();
            target.teleport(new Location(target.getWorld(), x, y, z, from.getYaw(), from.getPitch()));
        });
    }

    @Override
    public void give(Object player, Object item, Integer amount) {
        run(() -> {
            Player to = player(player);
            ItemStack stack = PaperItem.stackOf(item);
            if (PaperItem.isEmpty(stack)) throw new IllegalArgumentException("You cannot give " + item);
            int count = amount != null ? amount : item instanceof Blueprint ? stack.getAmount() : 1;
            int max = stack.getMaxStackSize();
            if (count < 1 || count > max * 100) {
                throw new IllegalArgumentException("You can give 1 to " + max * 100 + " of " + item + ", not " + count);
            }
            for (int left = count; left > 0; left -= max) {
                ItemStack part = stack.clone();
                part.setAmount(Math.min(left, max));
                for (ItemStack rest : to.getInventory().addItem(part).values()) {
                    to.getWorld().dropItem(to.getLocation(), rest);
                }
            }
        });
    }

    private static World world(String id) {
        if (id == null) return Bukkit.getWorlds().getFirst();
        return Bukkit.getWorlds().stream().filter(world -> world.getKey().toString().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("There is no world called " + id));
    }

    @Override
    public void place(Blueprint block, String world, int x, int y, int z) {
        run(() -> {
            World in = world(world);
            if (y < in.getMinHeight() || y >= in.getMaxHeight() || x < -MAX_SIZE || x >= MAX_SIZE || z < -MAX_SIZE || z >= MAX_SIZE) {
                throw new IllegalArgumentException(x + ", " + y + ", " + z + " is outside of the world");
            }
            in.getBlockAt(x, y, z).setBlockData(PaperBlock.dataOf(block));
        });
    }

    @Override
    public void spawn(Blueprint blueprint, String world, double x, double y, double z) {
        Properties.place(x, y, z);
        run(() -> {
            Location at = new Location(world(world), x, y, z);
            if (!at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
                throw new IllegalArgumentException("Nothing can spawn at " + at.getBlockX() + ", " + at.getBlockY() + ", "
                        + at.getBlockZ() + ", as it is not loaded: no player is near");
            }
            EntityType type = PaperEntity.find(Registry.ENTITY_TYPE, blueprint.id());
            if (type == null) throw new IllegalArgumentException("There is no entity called " + blueprint.id());
            if (!type.isSpawnable()) throw new IllegalArgumentException(blueprint.id() + " cannot be spawned");
            Entity entity = at.getWorld().spawnEntity(at, type);
            try {
                blueprint.applyTo(PaperEntity.of("entity", entity));
            } catch (RuntimeException e) {
                entity.remove();
                throw e;
            }
        });
    }

    @Override
    public Walk.Walker walk(Object entity, Walk.Direction direction) {
        Walk.Walker[] walker = {null};
        run(() -> walker[0] = new EntityWalker(this, PaperEntity.of("entity", entity(entity)), direction));
        return walker[0];
    }

    @Override
    public void heal(Object entity, Double amount) {
        if (amount != null && amount < 0) throw new IllegalArgumentException("You cannot heal by less than 0");
        run(() -> {
            Damageable living = living(entity);
            if (living.isDead()) return; // as the game has it: healing does not revive
            double max = living.getMaxHealth();
            living.setHealth(amount == null ? max : Math.min(max, living.getHealth() + amount));
        });
    }

    @Override
    public void damage(Object entity, double amount) {
        if (amount < 0) throw new IllegalArgumentException("You cannot damage by less than 0");
        run(() -> living(entity).damage(amount));
    }

    @Override
    public void kill(Object entity) {
        run(() -> {
            Entity target = entity(entity);
            if (target instanceof Damageable living) {
                // the way /kill does it, so the death has the same cause as on the other loaders
                living.damage(Float.MAX_VALUE, DamageSource.builder(DamageType.GENERIC_KILL).build());
            } else {
                target.remove();
            }
        });
    }

    @Override
    public void gamemode(Object player, String gamemode) {
        run(() -> {
            for (GameMode mode : GameMode.values()) {
                if (mode.name().equals(gamemode.toUpperCase(Locale.ROOT))) {
                    player(player).setGameMode(mode);
                    return;
                }
            }
            throw new IllegalArgumentException("There is no gamemode called " + gamemode);
        });
    }

    @Override
    public void kick(Object player, String reason) {
        run(() -> player(player).kickPlayer(reason));
    }

    @Override
    public void runCommand(String command) {
        run(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
    }
}
