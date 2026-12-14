package net.tutla.tums.paper;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import net.tutla.tums.platform.GameThread;
import net.tutla.tums.platform.ServerActions;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Locale;

/** The server effects. Only Bukkit API is used, so this works on Spigot too. */
@SuppressWarnings("deprecation") // Paper deprecates the text methods Spigot has for ones only it has
final class TumsPaperActions implements ServerActions {
    private final Plugin plugin;

    TumsPaperActions(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run(Runnable action) {
        if (!plugin.isEnabled()) throw new IllegalStateException("The server is stopping");
        GameThread.run(task -> Bukkit.getScheduler().runTask(plugin, task), action);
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
    public void broadcast(String text) {
        run(() -> Bukkit.broadcastMessage(text));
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
        run(() -> {
            Entity target = entity(entity);
            Location from = target.getLocation();
            target.teleport(new Location(target.getWorld(), x, y, z, from.getYaw(), from.getPitch()));
        });
    }

    @Override
    public void give(Object player, String item, int amount) {
        run(() -> {
            Player to = player(player);
            Material type = Material.matchMaterial(item);
            if (type == null || !type.isItem() || type.isAir()) throw new IllegalArgumentException("There is no item called " + item);
            int stack = type.getMaxStackSize();
            if (amount < 1 || amount > stack * 100) {
                throw new IllegalArgumentException("You can give 1 to " + stack * 100 + " of " + item + ", not " + amount);
            }
            for (int left = amount; left > 0; left -= stack) {
                for (ItemStack rest : to.getInventory().addItem(new ItemStack(type, Math.min(left, stack))).values()) {
                    to.getWorld().dropItem(to.getLocation(), rest);
                }
            }
        });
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
