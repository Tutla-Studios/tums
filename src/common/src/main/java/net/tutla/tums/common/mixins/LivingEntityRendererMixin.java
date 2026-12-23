package net.tutla.tums.common.mixins;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.tutla.tums.common.TumsCustomRenderers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets a custom entity have a picture of its own on the renderer of what it is made from */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<S extends LivingEntityRenderState> implements TumsCustomRenderers.Textured {
    @Unique
    private Identifier tums$texture;

    @Override
    public void tums$setTexture(Identifier texture) {
        tums$texture = texture;
    }

    // the young of many have another shape, which the picture does not fit on
    @Redirect(method = "getRenderType", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getTextureLocation(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Lnet/minecraft/resources/Identifier;"))
    private Identifier tums$ownTexture(LivingEntityRenderer<?, S, ?> renderer, LivingEntityRenderState state) {
        return tums$texture != null && !state.isBaby ? tums$texture : renderer.getTextureLocation((S) state);
    }
}
