package net.tutla.tums.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.InteractionResult;
import net.tutla.tums.common.TumsCustomRenderers;
import net.tutla.tums.common.TumsClientCommands;
import net.tutla.tums.common.TumsEvents;

public class TumsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        TumsCustomRenderers.register((id, renderer) -> Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, id, renderer));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                TumsClientCommands.add(dispatcher, true, FabricClientCommandSource::sendError));

        // mouse buttons, scrolling and keys are fired from the mixins in client.mixins
        AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
            if (world.isClientSide()) {
                TumsEvents.attack(player, target);
            }
            return InteractionResult.PASS;
        });
    }
}
