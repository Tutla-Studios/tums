package net.tutla.tums.common;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiConsumer;

/** How custom entities look: like the ones they are made from, or with a picture or a model. Only for a game client */
public final class TumsCustomRenderers {
    /** A renderer that can be given another picture, which a mixin makes every one of a living thing */
    public interface Textured {
        void tums$setTexture(Identifier texture);
    }

    private TumsCustomRenderers() {}

    public static void register(BiConsumer<Identifier, EntityRendererProvider<?>> register) {
        TumsPack pack = TumsCommon.pack();
        TumsCommon.customContent().entities().forEach((id, base) -> {
            Identifier model = pack.entityModel(id.getPath());
            register.accept(id, model != null ? shaped(model)
                    : copy(BuiltInClientRegistries.ENTITY_RENDERER.getValue(base), pack.entityTexture(id.getPath())));
        });
    }

    private static EntityRendererProvider<LivingEntity> shaped(Identifier model) {
        return context -> new TumsModelRenderer<>(context, model);
    }

    // an object of its own, as the game does not take the same one twice
    private static <T extends Entity> EntityRendererProvider<T> copy(EntityRendererProvider<T> renderer, Identifier texture) {
        return context -> {
            EntityRenderer<T, ?> made = renderer.create(context);
            if (texture != null && made instanceof Textured textured) textured.tums$setTexture(texture);
            return made;
        };
    }
}
