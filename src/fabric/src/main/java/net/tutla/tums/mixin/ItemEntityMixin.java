package net.tutla.tums.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.tutla.tums.common.TumsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public class ItemEntityMixin {
    @Unique
    private ItemStack tums$before = ItemStack.EMPTY;

    @Inject(method = "playerTouch", at = @At("HEAD"))
    private void tums$beforePickup(Player player, CallbackInfo ci) {
        tums$before = ((ItemEntity) (Object) this).getItem().copy();
    }

    // only reached when at least some of it was picked up
    @Inject(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;onItemPickup(Lnet/minecraft/world/entity/item/ItemEntity;)V"))
    private void tums$pickup(Player player, CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        // when all of it was, the item is removed and has its old count again
        int left = self.isRemoved() ? 0 : self.getItem().getCount();
        TumsEvents.itemPickup(player, tums$before.copyWithCount(tums$before.getCount() - left));
    }
}
