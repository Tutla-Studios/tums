package net.tutla.tums.common.mixins;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

/** What a custom entity takes over from the one it is made from, and a builder has no setting for */
@Mixin(EntityType.class)
public interface EntityTypeAccessor {
    @Accessor("factory")
    EntityType.EntityFactory<?> tums$factory();

    @Accessor("dimensions")
    EntityDimensions tums$dimensions();

    @Mutable
    @Accessor("dimensions")
    void tums$setDimensions(EntityDimensions dimensions);

    @Accessor("spawnDimensionsScale")
    float tums$spawnDimensionsScale();

    @Mutable
    @Accessor("spawnDimensionsScale")
    void tums$setSpawnDimensionsScale(float scale);

    @Accessor("immuneTo")
    com.google.common.collect.ImmutableSet<Block> tums$immuneTo();

    @Mutable
    @Accessor("immuneTo")
    void tums$setImmuneTo(com.google.common.collect.ImmutableSet<Block> blocks);

    @Accessor("lootTable")
    Optional<ResourceKey<LootTable>> tums$lootTable();

    @Mutable
    @Accessor("lootTable")
    void tums$setLootTable(Optional<ResourceKey<LootTable>> table);
}
