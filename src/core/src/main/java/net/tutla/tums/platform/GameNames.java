package net.tutla.tums.platform;

/** What the game has, to catch a misspelled name like ITEM_DIAMNOD where it is written */
public interface GameNames {
    /**
     * @param id in full, like minecraft:diamond
     * @return false if there is no such thing; true if there is, or if it cannot be told yet: enchantments and
     * worlds are only known once a server runs
     */
    boolean exists(Kind kind, String id);

    enum Kind { EFFECT, ATTRIBUTE, ENCHANTMENT, ENTITY, ITEM, BLOCK, GAMEMODE, WORLD }
}
