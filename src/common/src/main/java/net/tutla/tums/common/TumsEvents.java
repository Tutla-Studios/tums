package net.tutla.tums.common;

import net.tutla.tums.common.mixins.CommandBoxAccessor;
import net.tutla.tums.tums.objects.TumsBlock;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.tutla.tums.Tums;
import net.tutla.tums.TumsAPI;
import net.tutla.tums.tums.objects.TumsItem;
import net.tutla.tums.tums.objects.TumsPlayer;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;

import java.util.HashMap;

/**
 * Fires Tums events from the Fabric and NeoForge hooks, so both loaders build the same event variables.
 * Only takes plain values and common (not client-only) Minecraft classes, so a dedicated server never
 * loads a client class through it.
 */
public final class TumsEvents {
    private TumsEvents() {}

    // Copied into this class when it is compiled, so InputConstants, a client class, is never loaded for them
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT, RIGHT = InputConstants.MOUSE_BUTTON_RIGHT, MIDDLE = InputConstants.MOUSE_BUTTON_MIDDLE;
    private static final int RELEASE = InputConstants.RELEASE, PRESS = InputConstants.PRESS;

    // ---------------------------------------------------------------- server side

    private static PlayerTracker tracker = new PlayerTracker();

    public static void serverStarted(MinecraftServer server) {
        tracker = new PlayerTracker(); // another singleplayer world may have been open before
        Tums.setServerActions(new TumsServerActions(server));
        TumsCommands.serverStarted(server);
        TumsAPI.executeEvent("SERVER_START", null, MinecraftEnvironment.SERVER);
    }

    public static void serverStopped() {
        TumsCommands.serverStopped();
        Tums.setServerActions(null);
    }

    public static void serverTick(MinecraftServer server) {
        TumsCommands.tick(server);
        tracker.tick(server);
    }

    /**
     * Fires an event about a player, if it is the server's player: most loader hooks also run on the client.
     *
     * @param variables names and values, one after the other
     */
    public static void player(String event, Player player, Object... variables) {
        if (!(player instanceof ServerPlayer)) return;
        HashMap<String, Variable> all = variables(variables);
        all.put("event_player", TumsCommon.objects().player("event_player", player));
        fire(event, all);
    }

    public static void block(String event, Player player, BlockPos pos, BlockState state) {
        if (!(player instanceof ServerPlayer)) return;
        TumsBlock block = TumsCommon.objects().block("event_block", player.level(), pos, state);
        if (event.equals("BLOCK_BREAK")) block.keep(); // what it was, not the air that is there now
        player(event, player, "event_block", block,
                "event_x", (double) pos.getX(), "event_y", (double) pos.getY(), "event_z", (double) pos.getZ());
    }

    public static void itemUse(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer)) return;
        TumsPlayer by = TumsCommon.objects().player("event_player", player);
        Object item = by.getEquipment("mainhand"); // the one in their hand, so a script can change it there
        if (item == null) return;
        fire("ITEM_USE", variables("event_player", by, "event_item", item));
    }

    public static void blockUse(Player player, InteractionHand hand, BlockPos pos) {
        if (hand != InteractionHand.MAIN_HAND) return; // fired once per hand: count the click once
        block("BLOCK_USE", player, pos, player.level().getBlockState(pos));
    }

    public static void entityUse(Player player, InteractionHand hand, Entity target) {
        if (hand != InteractionHand.MAIN_HAND) return;
        player("ENTITY_USE", player, "event_entity", entity("event_entity", target));
    }

    private static boolean giving = false; // only on the server's thread

    /** Gives something, of which nothing counts as dropped by the player: what does not fit falls to the ground */
    static void giving(Runnable give) {
        giving = true;
        try {
            give.run();
        } finally {
            giving = false;
        }
    }

    public static void itemDrop(Player player, ItemEntity item) {
        if (giving) return;
        ItemStack stack = item.getItem();
        // a dying player's inventory falls out the same way, but nobody dropped it
        if (stack.isEmpty() || player.isDeadOrDying()) return;
        player("ITEM_DROP", player, "event_item", TumsCommon.objects().item("event_item", stack, onGround(item)), "event_amount", (double) stack.getCount());
    }

    // changes the dropped item for as long as it is there
    private static TumsItem.Slot onGround(ItemEntity item) {
        return new TumsItem.Slot() {
            @Override
            public ItemStack get() {
                return item.isRemoved() ? ItemStack.EMPTY : item.getItem();
            }

            @Override
            public void set(ItemStack stack) {
                if (stack.isEmpty()) item.discard(); else item.setItem(stack);
            }
        };
    }

    /** @param stack the item, as many as were picked up */
    public static void itemPickup(Player player, ItemStack stack) {
        if (stack.isEmpty() || !(player instanceof ServerPlayer)) return;
        // it may have joined others in the inventory, so there is no place to change it
        player("ITEM_PICKUP", player, "event_item", TumsCommon.objects().item("event_item", stack, null),
                "event_amount", (double) stack.getCount());
    }

    /** @return whether Minecraft should leave it alone: it has no such command, but a script does */
    public static boolean command(ServerPlayer player, String command) {
        player("PLAYER_COMMAND", player, "event_command", command);
        String name = command.split(" ", 2)[0];
        CommandBoxAccessor commands = (CommandBoxAccessor) player.level().getServer().getCommands().parseBox();
        return commands.tums$dispatcher().getRoot().getChild(name) == null
                && Tums.getRegister().hasCommand(name);
    }

    /**
     * A hit the entity survived: one that kills is only a death.
     *
     * @param lost the health it took, without what absorption took
     */
    public static void damage(LivingEntity entity, DamageSource source, float lost) {
        if (entity.level().isClientSide() || lost <= 0 || entity.isDeadOrDying()) return;
        double amount = Math.round(lost * 10_000.0) / 10_000.0; // 2.3 and not 2.2999992
        if (amount == 0) return;
        fire("ENTITY_DAMAGE", variables("event_entity", entity("event_entity", entity), "event_damage", amount,
                "event_cause", cause(source), "event_attacker", attacker(source)));
    }

    public static void death(LivingEntity entity, DamageSource source) {
        if (entity.level().isClientSide()) return;
        if (entity instanceof Player player) {
            player("PLAYER_DEATH", player, "event_cause", cause(source), "event_attacker", attacker(source));
        } else {
            fire("ENTITY_DEATH", variables("event_entity", entity("event_entity", entity),
                    "event_cause", cause(source), "event_attacker", attacker(source)));
        }
    }

    static void weatherChange(String world, String weather) {
        fire("WEATHER_CHANGE", variables("event_weather", weather, "event_world", world));
    }

    /** @return a world's id, like minecraft:overworld */
    public static String worldId(Level level) {
        return level.dimension().identifier().toString();
    }

    private static Variable entity(String name, Entity entity) {
        return TumsCommon.objects().of(name, entity);
    }

    private static Variable attacker(DamageSource source) {
        return source.getEntity() == null
                ? new Variable("event_attacker", null, null)
                : entity("event_attacker", source.getEntity());
    }

    private static String cause(DamageSource source) {
        return source.typeHolder().unwrapKey().map(key -> key.identifier().getPath()).orElseGet(source::getMsgId);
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

    private static void fire(String event, HashMap<String, Variable> variables) {
        TumsAPI.executeEvent(event, variables, MinecraftEnvironment.SERVER);
    }

    // ---------------------------------------------------------------- client side

    public static void attack(Player player, Entity target) {
        HashMap<String, Variable> variables = new HashMap<>();
        variables.put("event_player", TumsCommon.objects().player("event_player", player));
        variables.put("event_entity", entity("event_entity", target));
        TumsAPI.executeEvent("ATTACK", variables, MinecraftEnvironment.CLIENT);
    }

    public static void mouseButton(int button, int action) {
        String name = switch (button) {
            case LEFT -> "LEFT";
            case RIGHT -> "RIGHT";
            case MIDDLE -> "MIDDLE";
            default -> null; // side buttons have no event
        };
        if (name == null) return;
        if (action == PRESS) {
            TumsAPI.executeEvent(name + "_CLICK", null, MinecraftEnvironment.CLIENT);
        } else if (action == RELEASE) {
            TumsAPI.executeEvent(name + "_RELEASE", null, MinecraftEnvironment.CLIENT);
        }
    }

    public static void scroll(double amount) {
        if (amount > 0) {
            TumsAPI.executeEvent("SCROLL_UP", null, MinecraftEnvironment.CLIENT);
        } else if (amount < 0) {
            TumsAPI.executeEvent("SCROLL_DOWN", null, MinecraftEnvironment.CLIENT);
        }
    }

    /** @param keyName the key as InputConstants names it, like key.keyboard.a */
    public static void keyPress(String keyName) {
        HashMap<String, Variable> variables = new HashMap<>();
        String key = keyName.startsWith("key.keyboard.") ? keyName.substring("key.keyboard.".length()) : keyName;
        variables.put("event_key", new Variable("event_key", key, null));
        TumsAPI.executeEvent("KEY_PRESS", variables, MinecraftEnvironment.CLIENT);
    }
}
