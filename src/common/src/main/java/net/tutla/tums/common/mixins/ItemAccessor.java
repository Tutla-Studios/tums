package net.tutla.tums.common.mixins;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What an item does is mostly in its components, which a custom one takes from the one it is made from */
@Mixin(Item.class)
public interface ItemAccessor {
    @Mutable
    @Accessor("components")
    void tums$setComponents(DataComponentMap components);
}
