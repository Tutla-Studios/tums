package net.tutla.tums.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.packs.PackType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.tutla.tums.common.TumsClientCommands;
import net.tutla.tums.common.TumsCommon;
import net.tutla.tums.common.TumsCustomRenderers;
import net.tutla.tums.common.TumsEvents;

/** Mouse and keyboard events, which only exist on a game client. */
final class TumsNeoForgeClient {
    private TumsNeoForgeClient() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER,
                helper -> TumsCustomRenderers.register(helper::register)));
        modBus.addListener((AddPackFindersEvent event) -> {
            if (event.getPackType() == PackType.CLIENT_RESOURCES) event.addRepositorySource(TumsCommon.pack());
        });

        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                TumsClientCommands.add(event.getDispatcher(), false, CommandSourceStack::sendFailure));

        NeoForge.EVENT_BUS.addListener((InputEvent.MouseButton.Pre event) ->
                TumsEvents.mouseButton(event.getButton(), event.getAction()));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) ->
                TumsEvents.scroll(event.getScrollDeltaY()));
        NeoForge.EVENT_BUS.addListener((InputEvent.Key event) -> {
            if (event.getAction() == InputConstants.PRESS) {
                TumsEvents.keyPress(InputConstants.getKey(event.getKeyEvent()).getName());
            }
        });
    }
}
