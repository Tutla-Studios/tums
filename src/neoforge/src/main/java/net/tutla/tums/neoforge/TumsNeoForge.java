package net.tutla.tums.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.tutla.tums.common.TumsCommon;
import net.tutla.tums.common.TumsEvents;
import net.tutla.tums.tusan.MinecraftEnvironment;

import java.util.function.Consumer;

@Mod(TumsCommon.MOD_ID)
public class TumsNeoForge {
    public TumsNeoForge() {
        boolean client = FMLEnvironment.getDist().isClient();
        TumsCommon.init(FMLPaths.GAMEDIR.get(), client ? MinecraftEnvironment.CLIENT : MinecraftEnvironment.SERVER,
                new NeoForgeObjects());

        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> TumsEvents.serverStarted(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> TumsEvents.serverStopped());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> TumsEvents.serverTick(event.getServer()));
        registerServerEvents();

        // fires on both sides; attack is a client event, as on Fabric
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity().level().isClientSide()) TumsEvents.attack(event.getEntity(), event.getTarget());
        });

        if (client) {
            TumsNeoForgeClient.register(); // its own class, so a dedicated server never loads client classes
        }
    }

    // Last in line, so whatever another mod cancels is not seen here. The rest are fired from PlayerTracker
    private static <T extends Event> void last(Class<T> type, Consumer<T> listener) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, type, listener);
    }

    private static void registerServerEvents() {
        last(PlayerEvent.PlayerLoggedInEvent.class, event -> TumsEvents.player("PLAYER_JOIN", event.getEntity()));
        last(PlayerEvent.PlayerLoggedOutEvent.class, event -> TumsEvents.player("PLAYER_QUIT", event.getEntity()));
        last(PlayerEvent.PlayerRespawnEvent.class, event -> {
            if (!event.isEndConquered()) TumsEvents.player("PLAYER_RESPAWN", event.getEntity());
        });
        last(ServerChatEvent.class, event ->
                TumsEvents.player("PLAYER_CHAT", event.getPlayer(), "event_message", event.getRawText()));
        last(CommandEvent.class, event -> {
            ServerPlayer player = event.getParseResults().getContext().getSource().getPlayer();
            if (player != null) {
                TumsEvents.player("PLAYER_COMMAND", player, "event_command", event.getParseResults().getReader().getString());
            }
        });
        last(LivingEvent.LivingJumpEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) TumsEvents.player("PLAYER_JUMP", player);
        });

        last(LivingDamageEvent.Post.class, event ->
                TumsEvents.damage(event.getEntity(), event.getSource(), event.getHealthDamage()));
        last(LivingDeathEvent.class, event -> TumsEvents.death(event.getEntity(), event.getSource()));

        last(BreakBlockEvent.class, event ->
                TumsEvents.block("BLOCK_BREAK", event.getPlayer(), event.getPos(), event.getState()));
        last(BlockEvent.EntityPlaceEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                TumsEvents.block("BLOCK_PLACE", player, event.getPos(), event.getPlacedBlock());
            }
        });
        last(PlayerInteractEvent.RightClickBlock.class, event ->
                TumsEvents.blockUse(event.getEntity(), event.getHand(), event.getPos()));
        last(PlayerInteractEvent.RightClickItem.class, event -> TumsEvents.itemUse(event.getEntity(), event.getHand()));
        last(PlayerInteractEvent.EntityInteract.class, event ->
                TumsEvents.entityUse(event.getEntity(), event.getHand(), event.getTarget()));

        last(ItemTossEvent.class, event -> TumsEvents.itemDrop(event.getPlayer(), event.getEntity()));
        last(ItemEntityPickupEvent.Post.class, event -> TumsEvents.itemPickup(event.getPlayer(),
                event.getOriginalStack().copyWithCount(event.getOriginalStack().getCount() - event.getCurrentStack().getCount())));
    }
}
