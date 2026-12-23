package net.tutla.tums.common;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.function.BiConsumer;

/** How custom entities look: like the ones they are made from. Only for a game client */
public final class TumsCustomRenderers {
    private TumsCustomRenderers() {}

    public static void register(BiConsumer<Identifier, EntityRendererProvider<?>> register) {
        TumsCommon.customContent().entities().forEach((id, base) ->
                register.accept(id, copy(BuiltInClientRegistries.ENTITY_RENDERER.getValue(base))));
    }

    // an object of its own, as the game does not take the same one twice
    private static <T extends Entity> EntityRendererProvider<T> copy(EntityRendererProvider<T> renderer) {
        return context -> renderer.create(context);
    }
}
