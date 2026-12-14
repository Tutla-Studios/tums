package net.tutla.tums.paper;

import net.tutla.tums.platform.GameNames;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Registry;

import java.util.Arrays;

/** The names the game has on Spigot/Paper */
final class TumsPaperNames implements GameNames {
    @Override
    public boolean exists(Kind kind, String id) {
        return switch (kind) {
            case EFFECT -> PaperEntity.find(Registry.EFFECT, id) != null;
            case ATTRIBUTE -> PaperEntity.find(Registry.ATTRIBUTE, id) != null;
            case ENCHANTMENT -> PaperEntity.find(Registry.ENCHANTMENT, id) != null;
            case ENTITY -> PaperEntity.find(Registry.ENTITY_TYPE, id) != null;
            case ITEM -> Material.matchMaterial(id) instanceof Material type && type.isItem();
            case BLOCK -> Material.matchMaterial(id) instanceof Material type && type.isBlock();
            case GAMEMODE -> Arrays.stream(GameMode.values()).anyMatch(mode -> mode.name().equalsIgnoreCase(id));
            case WORLD -> Bukkit.getWorlds().stream().anyMatch(world -> world.getKey().toString().equals(id));
        };
    }
}
