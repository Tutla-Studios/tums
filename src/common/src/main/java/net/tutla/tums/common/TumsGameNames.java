package net.tutla.tums.common;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.GameType;
import net.tutla.tums.Tums;
import net.tutla.tums.platform.GameNames;

/** The names the game has on Fabric and NeoForge */
final class TumsGameNames implements GameNames {
    @Override
    public boolean exists(Kind kind, String id) {
        if (kind == Kind.GAMEMODE) return GameType.byName(id, null) != null;
        Identifier name = Identifier.tryParse(id);
        if (name == null) return false;
        return switch (kind) {
            case EFFECT -> BuiltInRegistries.MOB_EFFECT.containsKey(name);
            case ATTRIBUTE -> BuiltInRegistries.ATTRIBUTE.containsKey(name);
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE.containsKey(name);
            case ITEM -> BuiltInRegistries.ITEM.containsKey(name);
            case BLOCK -> BuiltInRegistries.BLOCK.containsKey(name);
            case ENCHANTMENT -> !(Tums.getServerActions() instanceof TumsServerActions server)
                    || server.server().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).containsKey(name);
            case WORLD -> !(Tums.getServerActions() instanceof TumsServerActions server)
                    || server.server().getLevel(ResourceKey.create(Registries.DIMENSION, name)) != null;
            case GAMEMODE -> true; // above
        };
    }
}
