package net.tutla.tums.client.mixins;

import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.tutla.tums.common.TumsCommon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashSet;
import java.util.Set;

/** Adds the looks of custom items and blocks to the resource packs. The same class also holds datapacks */
@Mixin(PackRepository.class)
public class PackRepositoryMixin {
    @Shadow @Final @Mutable
    private Set<RepositorySource> sources;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tums$addPack(RepositorySource[] all, CallbackInfo ci) {
        if (sources.stream().noneMatch(ClientPackSource.class::isInstance)) return;
        sources = new LinkedHashSet<>(sources);
        sources.add(packs -> { // the game makes this before it starts any mod
            if (TumsCommon.pack() != null) TumsCommon.pack().loadPacks(packs);
        });
    }
}
