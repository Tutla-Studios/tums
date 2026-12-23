package net.tutla.tums.common.mixins;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The commands there are, which Minecraft only lets itself look through */
@Mixin(CommandBox.class)
public interface CommandBoxAccessor {
    @Accessor("dispatcher")
    CommandDispatcher<?> tums$dispatcher();
}
