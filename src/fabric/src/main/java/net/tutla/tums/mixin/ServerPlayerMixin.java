package net.tutla.tums.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.tutla.tums.common.TumsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "jumpFromGround", at = @At("HEAD"))
    private void tums$jump(CallbackInfo ci) {
        TumsEvents.player("PLAYER_JUMP", (ServerPlayer) (Object) this);
    }

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("RETURN"))
    private void tums$drop(ItemStack stack, boolean thrown, Prediction prediction, CallbackInfoReturnable<ItemEntity> cir) {
        if (cir.getReturnValue() != null) {
            TumsEvents.itemDrop((ServerPlayer) (Object) this, cir.getReturnValue());
        }
    }
}
