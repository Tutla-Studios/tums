package net.tutla.tums.tums;

import net.tutla.tums.Tums;
import net.tutla.tums.platform.GameNames;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/// The names of things in the game can be written without quotes, as their kind and their name in capitals:
///
/// - `ITEM_DIAMOND` is `"minecraft:diamond"`
/// - `BLOCK_OAK_PLANKS` is `"minecraft:oak_planks"`
/// - `ENTITY_ZOMBIE` is `"minecraft:zombie"`
/// - `EFFECT_SPEED` is `"minecraft:speed"`, a potion effect
/// - `ENCHANTMENT_SHARPNESS` is `"minecraft:sharpness"`
/// - `ATTRIBUTE_MAX_HEALTH` is `"minecraft:max_health"`
/// - `WORLD_THE_NETHER` is `"minecraft:the_nether"`
/// - `GAMEMODE_CREATIVE` is `"creative"`
///
/// A misspelled one is an error. They are reserved, so no variable or function can have a name starting with one of these kinds in capitals. For things a mod or datapack added write the text: `"somemod:ruby"`.
public final class GameConstants {
    private GameConstants() {}

    /** Matches every constant there could be. Events like ITEM_USE can be written in capitals too, and are no items */
    static String pattern() {
        return "\\b(?!(?:" + names(EventType.values()) + ")\\b)(?:" + names(GameNames.Kind.values()) + ")_[A-Z0-9_]+\\b";
    }

    private static String names(Enum<?>[] all) {
        return Arrays.stream(all).map(Enum::name).collect(Collectors.joining("|"));
    }

    /** @return the id the constant stands for, or null if the game has no such thing */
    public static String value(String constant) {
        int split = constant.indexOf('_');
        GameNames.Kind kind = GameNames.Kind.valueOf(constant.substring(0, split));
        String name = constant.substring(split + 1).toLowerCase(Locale.ROOT);
        String id = kind == GameNames.Kind.GAMEMODE ? name : "minecraft:" + name;
        GameNames names = Tums.getGameNames();
        return names == null || names.exists(kind, id) ? id : null;
    }
}
