package net.tutla.tums.common.mixins;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.tutla.tums.common.TumsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sees how much of an item was picked up. Minecraft and the loaders skip their own hooks when only a part of it fits */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Unique
    private ItemStack tums$before = ItemStack.EMPTY;

    @Inject(method = "playerTouch", at = @At("HEAD"))
    private void tums$beforePickup(Player player, CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        tums$before = self.level().isClientSide() || self.isRemoved() ? ItemStack.EMPTY : self.getItem().copy();
    }

    @Inject(method = "playerTouch", at = @At("RETURN"))
    private void tums$afterPickup(Player player, CallbackInfo ci) {
        if (tums$before.isEmpty()) return;
        ItemEntity self = (ItemEntity) (Object) this;
        // when all of it was, the item is removed and has its old count again
        int left = self.isRemoved() ? 0 : self.getItem().getCount();
        int taken = tums$before.getCount() - left;
        if (taken > 0) TumsEvents.itemPickup(player, tums$before.copyWithCount(taken));
        tums$before = ItemStack.EMPTY;
    }
}
