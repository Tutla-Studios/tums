package net.tutla.tums.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.tutla.tums.tums.objects.TumsBlock;

/** A block on NeoForge */
public class NeoForgeBlock extends TumsBlock {
    public NeoForgeBlock(String name, Level level, BlockPos pos, BlockState state) {
        super(name, level, pos, state);
    }
}
