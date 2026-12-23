package net.tutla.tums.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.world.InteractionResult;
import net.tutla.tums.common.TumsCommon;
import net.tutla.tums.common.TumsCustomContent;
import net.tutla.tums.common.TumsEvents;
import net.tutla.tums.tusan.MinecraftEnvironment;

public class TumsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        MinecraftEnvironment environment = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
                ? MinecraftEnvironment.CLIENT
                : MinecraftEnvironment.SERVER;
        TumsCommon.init(FabricLoader.getInstance().getGameDir(), environment, new FabricObjects());
        registerCustomContent(TumsCommon.customContent());

        // fires for a dedicated server and for the one inside a singleplayer game alike
        ServerLifecycleEvents.SERVER_STARTED.register(TumsEvents::serverStarted);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> TumsEvents.serverStopped());
        ServerTickEvents.END_SERVER_TICK.register(TumsEvents::serverTick);

        registerServerEvents();
    }

    private static void registerCustomContent(TumsCustomContent custom) {
        custom.registerBlocks((id, block) -> Registry.register(BuiltInRegistries.BLOCK, id, block));
        custom.registerItems((id, item) -> Registry.register(BuiltInRegistries.ITEM, id, item));
        custom.registerEntities((id, type) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type));
        custom.registerAttributes(FabricDefaultAttributeRegistry::register);
    }

    // commands, jumping, placing blocks, dropping and picking up items are fired from the mixins in mixin, the
    // rest from PlayerTracker
    private static void registerServerEvents() {
        ServerPlayerEvents.JOIN.register(player -> TumsEvents.player("PLAYER_JOIN", player));
        ServerPlayerEvents.LEAVE.register(player -> TumsEvents.player("PLAYER_QUIT", player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
            if (!alive) TumsEvents.player("PLAYER_RESPAWN", player); // alive: back from the end
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, player, type) -> {
            if (!type.chatType().is(ChatType.CHAT)) return; // also called for /me, which is a command
            TumsEvents.player("PLAYER_CHAT", player, "event_message", message.signedContent());
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) ->
                TumsEvents.damage(entity, source, taken));
        ServerLivingEntityEvents.AFTER_DEATH.register(TumsEvents::death);

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) ->
                TumsEvents.block("BLOCK_BREAK", player, pos, state));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            TumsEvents.blockUse(player, hand, hit.getBlockPos());
            return InteractionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            TumsEvents.itemUse(player, hand);
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            TumsEvents.entityUse(player, hand, entity);
            return InteractionResult.PASS;
        });
    }
}
