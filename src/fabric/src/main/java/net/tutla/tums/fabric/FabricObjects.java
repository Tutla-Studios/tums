package net.tutla.tums.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.tutla.tums.tums.objects.TumsBlock;
import net.tutla.tums.tums.objects.TumsEntity;
import net.tutla.tums.tums.objects.TumsItem;
import net.tutla.tums.tums.objects.TumsObjects;
import net.tutla.tums.tums.objects.TumsPlayer;

final class FabricObjects implements TumsObjects {
    @Override
    public TumsPlayer player(String name, Player player) {
        return new FabricPlayer(name, player);
    }

    @Override
    public TumsEntity entity(String name, Entity entity) {
        return new FabricEntity(name, entity);
    }

    @Override
    public TumsItem item(String name, ItemStack stack, TumsItem.Slot slot) {
        return new FabricItem(name, stack, slot);
    }

    @Override
    public TumsBlock block(String name, Level level, BlockPos pos, BlockState state) {
        return new FabricBlock(name, level, pos, state);
    }
}
