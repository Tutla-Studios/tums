package net.tutla.tums.platform;

import java.util.List;

/** What the game has, to catch a misspelled name like ITEM_DIAMNOD where it is written */
public interface GameNames {
    /**
     * @param id in full, like minecraft:diamond
     * @return false if there is no such thing; true if there is, or if it cannot be told yet: enchantments and
     * worlds are only known once a server runs
     */
    boolean exists(Kind kind, String id);

    /** The ids of everything there is of a kind, in full, or none if that is not known. Only on the game's thread */
    List<String> names(Kind kind);

    /// Things in the game have a name you can write without quotes: what kind of thing it is, a `_`, and its id in capitals. The id is the one Minecraft itself uses, which you see in commands like `/give`.
    ///
    /// <!-- names -->
    ///
    /// The value is plain text, so `ITEM_DIAMOND == "minecraft:diamond"` is `true`, and either can be used wherever the other can. A `GAMEMODE_` is the only one without `minecraft:` in front.
    ///
    /// ## When they are checked
    ///
    /// A name the game does not have is an `UndefinedName` error once that line runs. Enchantments and worlds are only known while a server runs. On Fabric and NeoForge a misspelled one of those is not noticed before that, and is an `EffectError` when an effect uses it.
    ///
    /// ## Mods and datapacks
    ///
    /// These names are only for what Minecraft has itself. For anything else write the id as text: `"somemod:ruby"`. That also goes for what you add with `create custom`: `"tums:ruby_sword"`.
    ///
    /// ## They are reserved
    ///
    /// A word starting with one of these kinds and a `_`, all in capitals, cannot be the name of a variable or a function. `item_count` is fine, `ITEM_COUNT` is not. The names of [events](https://wiki.tutla.net/tums/reference/events) can be written in capitals too, so `ITEM_USE` is the event and not an item.
    enum Kind {
        /// A potion effect
        /// - `EFFECT_SPEED` `EFFECT_NIGHT_VISION`
        /// - https://minecraft.wiki/w/Effect
        EFFECT,
        /// An attribute of a living thing
        /// - `ATTRIBUTE_MAX_HEALTH` `ATTRIBUTE_GRAVITY`
        /// - https://minecraft.wiki/w/Attribute
        ATTRIBUTE,
        /// An enchantment
        /// - `ENCHANTMENT_SHARPNESS` `ENCHANTMENT_FIRE_ASPECT`
        /// - https://minecraft.wiki/w/Enchanting
        ENCHANTMENT,
        /// A kind of entity
        /// - `ENTITY_ZOMBIE` `ENTITY_ARMOR_STAND`
        /// - https://minecraft.wiki/w/Entity
        ENTITY,
        /// An item
        /// - `ITEM_DIAMOND` `ITEM_IRON_SWORD`
        /// - https://minecraft.wiki/w/Item
        ITEM,
        /// A block
        /// - `BLOCK_STONE` `BLOCK_OAK_PLANKS`
        /// - https://minecraft.wiki/w/Block
        BLOCK,
        /// A gamemode
        /// - `GAMEMODE_SURVIVAL` `GAMEMODE_CREATIVE`
        /// - https://minecraft.wiki/w/Game_mode
        GAMEMODE,
        /// A world, also called a dimension
        /// - `WORLD_OVERWORLD` `WORLD_THE_NETHER` `WORLD_THE_END`
        /// - https://minecraft.wiki/w/Dimension
        WORLD
    }
}
