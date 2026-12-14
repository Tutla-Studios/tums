package net.tutla.tums.paper;

import net.tutla.tums.TumsAPI;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.weather.ThunderChangeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The Tums events a server can see. Clicks here are a player's, seen by the server, so there are no
 * releases, middle clicks, scrolling or keys. Only Bukkit API is used, so this works on Spigot too.
 */
final class TumsPaperEvents implements Listener {
    private final Plugin plugin;

    TumsPaperEvents(Plugin plugin) {
        this.plugin = plugin;
    }

    private static Variable entity(String name, Entity entity) {
        return PaperEntity.of(name, entity);
    }

    private static void fire(String event, HashMap<String, Variable> variables) {
        TumsAPI.executeEvent(event, variables, MinecraftEnvironment.SERVER);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return; // fired once per hand: count the click once
        String name = switch (event.getAction()) {
            case LEFT_CLICK_AIR, LEFT_CLICK_BLOCK -> "LEFT_CLICK";
            case RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK -> "RIGHT_CLICK";
            default -> null; // stepping on a pressure plate
        };
        if (name == null) return;
        HashMap<String, Variable> variables = new HashMap<>();
        variables.put("event_player", entity("event_player", event.getPlayer()));
        fire(name, variables);
    }

    @EventHandler
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        HashMap<String, Variable> variables = new HashMap<>();
        variables.put("event_player", entity("event_player", player));
        variables.put("event_entity", entity("event_entity", event.getEntity()));
        fire("ATTACK", variables);
    }

    // ---------------------------------------------------------------- the events every loader has
    // MONITOR and ignoreCancelled, so whatever another plugin cancels is not seen here

    // an event about a player, with names and values one after the other
    private static void player(String event, Player player, Object... namesAndValues) {
        HashMap<String, Variable> all = variables(namesAndValues);
        all.put("event_player", entity("event_player", player));
        fire(event, all);
    }

    private static HashMap<String, Variable> variables(Object... namesAndValues) {
        HashMap<String, Variable> all = new HashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            String name = (String) namesAndValues[i];
            Object value = namesAndValues[i + 1];
            all.put(name, value instanceof Variable v ? v : new Variable(name, value, null));
        }
        return all;
    }

    private static void block(String event, Player player, Block block) {
        player(event, player, "event_block", new PaperBlock("event_block", block),
                "event_x", (double) block.getX(), "event_y", (double) block.getY(), "event_z", (double) block.getZ());
    }

    private static Variable attacker(DamageSource source) {
        return source.getCausingEntity() == null
                ? new Variable("event_attacker", null, null)
                : entity("event_attacker", source.getCausingEntity());
    }

    private static String cause(DamageSource source) {
        return source.getDamageType().getKey().getKey();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        player("PLAYER_JOIN", event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        player("PLAYER_QUIT", event.getPlayer());
    }

    // the one Spigot has too
    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        // called on the chat's own thread, where a player's properties must not be read
        Runnable chat = () -> player("PLAYER_CHAT", event.getPlayer(), "event_message", event.getMessage());
        if (event.isAsynchronous()) Bukkit.getScheduler().runTask(plugin, chat); else chat.run();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String command = event.getMessage();
        player("PLAYER_COMMAND", event.getPlayer(), "event_command", command.startsWith("/") ? command.substring(1) : command);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        if (event.getRespawnReason() != PlayerRespawnEvent.RespawnReason.DEATH) return; // back from the end
        // the player is not back yet, and still where they died
        Bukkit.getScheduler().runTask(plugin, () -> player("PLAYER_RESPAWN", event.getPlayer()));
    }

    // Spigot has no jump event, but counts jumps
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStatistic(PlayerStatisticIncrementEvent event) {
        if (event.getStatistic() == Statistic.JUMP) player("PLAYER_JUMP", event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        player("PLAYER_SNEAK", event.getPlayer(), "event_sneaking", event.isSneaking());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSprint(PlayerToggleSprintEvent event) {
        player("PLAYER_SPRINT", event.getPlayer(), "event_sprinting", event.isSprinting());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSleep(PlayerBedEnterEvent event) {
        if (event.getBedEnterResult() == PlayerBedEnterEvent.BedEnterResult.OK) player("PLAYER_SLEEP", event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWake(PlayerBedLeaveEvent event) {
        player("PLAYER_WAKE", event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        player("WORLD_CHANGE", event.getPlayer(), "event_from", event.getFrom().getKey().toString(),
                "event_to", event.getPlayer().getWorld().getKey().toString());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGamemode(PlayerGameModeChangeEvent event) {
        player("GAMEMODE_CHANGE", event.getPlayer(),
                "event_old_gamemode", event.getPlayer().getGameMode().name().toLowerCase(Locale.ROOT),
                "event_gamemode", event.getNewGameMode().name().toLowerCase(Locale.ROOT));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLevel(PlayerLevelChangeEvent event) {
        player("LEVEL_CHANGE", event.getPlayer(), "event_old_level", (double) event.getOldLevel(),
                "event_level", (double) event.getNewLevel());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        block("BLOCK_BREAK", event.getPlayer(), event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event.canBuild()) block("BLOCK_PLACE", event.getPlayer(), event.getBlockPlaced());
    }

    // Bukkit calls a click on the air cancelled from the start, so what was denied is checked here instead
    @EventHandler(priority = EventPriority.MONITOR)
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (event.useInteractedBlock() != Event.Result.DENY) block("BLOCK_USE", event.getPlayer(), event.getClickedBlock());
        } else if (event.getAction() == Action.RIGHT_CLICK_AIR && event.getItem() != null) {
            if (event.useItemInHand() != Event.Result.DENY) {
                PaperPlayer player = new PaperPlayer("event_player", event.getPlayer());
                Object item = player.getEquipment("mainhand"); // the one in their hand, so a script can change it there
                if (item != null) fire("ITEM_USE", variables("event_player", player, "event_item", item));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUseEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        player("ENTITY_USE", event.getPlayer(), "event_entity", entity("event_entity", event.getRightClicked()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Item item = event.getItemDrop();
        ItemStack stack = item.getItemStack();
        player("ITEM_DROP", event.getPlayer(), "event_item", new PaperItem("event_item", stack, onGround(item)),
                "event_amount", (double) stack.getAmount());
    }

    // changes the dropped item for as long as it is there
    private static PaperItem.Slot onGround(Item item) {
        return new PaperItem.Slot() {
            @Override
            public ItemStack get() {
                return item.isValid() ? item.getItemStack() : null;
            }

            @Override
            public void set(ItemStack stack) {
                if (PaperItem.isEmpty(stack)) item.remove(); else item.setItemStack(stack);
            }
        };
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack stack = event.getItem().getItemStack(); // only what fits: the rest is getRemaining()
        // it may join others in the inventory, so there is no place to change it
        player("ITEM_PICKUP", player, "event_item", new PaperItem("event_item", stack, null),
                "event_amount", (double) stack.getAmount());
    }

    // a hit that kills is only a death, as on the other loaders
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        double damage = event.getFinalDamage();
        if (!(event.getEntity() instanceof LivingEntity living) || damage <= 0 || damage >= living.getHealth()) return;
        fire("ENTITY_DAMAGE", variables("event_entity", entity("event_entity", living), "event_damage", damage,
                "event_cause", cause(event.getDamageSource()), "event_attacker", attacker(event.getDamageSource())));
    }

    // also called for players, whose event is a kind of this one
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        String cause = cause(event.getDamageSource());
        Variable attacker = attacker(event.getDamageSource());
        if (event.getEntity() instanceof Player player) {
            player("PLAYER_DEATH", player, "event_cause", cause, "event_attacker", attacker);
        } else {
            fire("ENTITY_DEATH", variables("event_entity", entity("event_entity", event.getEntity()),
                    "event_cause", cause, "event_attacker", attacker));
        }
    }

    // Rain and thunder change in events of their own, often both at once: look a tick later, and only tell
    // scripts if the weather really is another
    private final Map<UUID, String> weather = new HashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWeather(WeatherChangeEvent event) {
        weatherChanged(event.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onThunder(ThunderChangeEvent event) {
        weatherChanged(event.getWorld());
    }

    private void weatherChanged(World world) {
        weather.putIfAbsent(world.getUID(), weather(world)); // the event comes before the change
        Bukkit.getScheduler().runTask(plugin, () -> {
            String now = weather(world);
            if (now.equals(weather.put(world.getUID(), now))) return;
            fire("WEATHER_CHANGE", variables("event_weather", now, "event_world", world.getKey().toString()));
        });
    }

    private static String weather(World world) {
        return !world.hasStorm() ? "clear" : world.isThundering() ? "thunder" : "rain";
    }
}
