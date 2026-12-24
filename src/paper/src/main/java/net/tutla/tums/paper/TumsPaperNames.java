package net.tutla.tums.paper;

import net.tutla.tums.platform.GameNames;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.Registry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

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

    @Override
    public List<String> names(Kind kind) {
        return switch (kind) {
            case EFFECT -> ids(Registry.EFFECT);
            case ATTRIBUTE -> ids(Registry.ATTRIBUTE);
            case ENCHANTMENT -> ids(Registry.ENCHANTMENT);
            case ENTITY -> ids(Registry.ENTITY_TYPE);
            case ITEM -> materials(Material::isItem);
            case BLOCK -> materials(Material::isBlock);
            case GAMEMODE -> Arrays.stream(GameMode.values()).map(mode -> mode.name().toLowerCase(Locale.ROOT)).toList();
            case WORLD -> Bukkit.getWorlds().stream().map(world -> world.getKey().toString()).toList();
        };
    }

    private static List<String> ids(Registry<?> registry) {
        List<String> ids = new ArrayList<>();
        for (Keyed one : registry) ids.add(one.getKey().toString());
        return ids;
    }

    @SuppressWarnings("deprecation") // the old names are in the same list, and have to be left out
    private static List<String> materials(Predicate<Material> kind) {
        return Arrays.stream(Material.values()).filter(type -> !type.isLegacy() && kind.test(type)).map(type -> type.getKey().toString()).toList();
    }
}
