package net.tutla.tums.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.tutla.tums.tums.objects.TumsBlock;

/** A block on Fabric */
public class FabricBlock extends TumsBlock {
    public FabricBlock(String name, Level level, BlockPos pos, BlockState state) {
        super(name, level, pos, state);
    }
}
