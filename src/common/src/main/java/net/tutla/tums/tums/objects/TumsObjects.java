package net.tutla.tums.tums.objects;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Makes a loader's own kind of each object. Only on the game's thread, as they read their properties straight away */
public interface TumsObjects {
    TumsPlayer player(String name, Player player);

    /** For anything but a player, see {@link #of} */
    TumsEntity entity(String name, Entity entity);

    /** @param slot where the item is, or null if it cannot be changed */
    TumsItem item(String name, ItemStack stack, TumsItem.Slot slot);

    /** @param state the block to show, which can be one that was just broken */
    TumsBlock block(String name, Level level, BlockPos pos, BlockState state);

    default TumsEntity of(String name, Entity entity) {
        return entity instanceof Player player ? player(name, player) : entity(name, entity);
    }
}
