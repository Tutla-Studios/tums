package net.tutla.tums.common;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Draws a custom entity as the model file a script gave it. It turns with the entity and falls over when it dies,
 * but has no parts that move. Only for a game client.
 */
final class TumsModelRenderer<T extends LivingEntity> extends EntityRenderer<T, TumsModelRenderer.State> {
    static final class State extends LivingEntityRenderState {
        final ItemStackRenderState shape = new ItemStackRenderState();
    }

    private final ItemModelResolver models;
    private final Identifier model;
    private ItemStack stack; // made once it is needed, as items are not complete before a world loads

    /** @param model the name of an item's look */
    TumsModelRenderer(EntityRendererProvider.Context context, Identifier model) {
        super(context);
        this.models = context.getItemModelResolver();
        this.model = model;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        if (stack == null) {
            stack = new ItemStack(Items.STICK);
            stack.set(DataComponents.ITEM_MODEL, model);
        }
        models.updateForLiving(state.shape, stack, ItemDisplayContext.NONE, entity);
        state.bodyRot = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        state.scale = entity.getScale() * entity.getAgeScale();
        state.hasRedOverlay = entity.hurtTime > 0 || entity.deathTime > 0;
        state.deathTime = entity.deathTime > 0 ? entity.deathTime + partialTicks : 0;
    }

    @Override
    protected float getShadowRadius(State state) {
        return state.boundingBoxWidth / 2;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isInvisible) {
            pose.pushPose();
            pose.scale(state.scale, state.scale, state.scale);
            pose.mulPose(Axis.YP.rotationDegrees(180 - state.bodyRot)); // the front of a model is north
            if (state.deathTime > 0) { // as the game's own
                pose.mulPose(Axis.ZP.rotationDegrees(90 * Math.min(1, Mth.sqrt(Math.max(0, state.deathTime - 1) / 20 * 1.6F))));
            }
            pose.translate(0, 0.5F, 0); // a model is drawn around its middle
            state.shape.submit(pose, collector, state.lightCoords,
                    OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(state.hasRedOverlay)), state.outlineColor);
            pose.popPose();
        }
        super.submit(state, pose, collector, camera);
    }
}
