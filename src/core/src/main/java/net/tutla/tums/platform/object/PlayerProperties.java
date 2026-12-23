package net.tutla.tums.platform.object;

import java.util.List;

/// A player has all the properties of an [entity](https://wiki.tutla.net/tums/scripting/types/entity), like `health`, `max_health`, `EFFECT_SPEED` and `held_item`. These are the ones only players have, or that work differently on them:
///
/// <!-- properties -->
///
/// Change one with the [change](https://wiki.tutla.net/tums/scripting/basic/effects) effect, like `change event_player's food to 20`. The ones marked *read only* cannot be changed.
///
/// ```lua
/// on player_join
///     change event_player's max_health to 40
///     change event_player's health to 40
///     change event_player's EFFECT_NIGHT_VISION to {duration: 1 minute}
///     change event_player's helmet to ITEM_DIAMOND_HELMET
///     change event_player's helmet's ENCHANTMENT_PROTECTION to 4
/// end
/// ```
///
/// @tums.title Player
/// @tums.summary What a script can read and change about a player
public interface PlayerProperties extends EntityProperties {
    int INVENTORY_SIZE = 36;

    @Override
    default void properties(Properties all) {
        EntityProperties.super.properties(all); // a player has everything an entity has
        /// The player's name, which is the one of their account
        /// @tums.value text
        all.readOnly("name", this::getName);
        /// Players have no nametag to change
        /// @tums.value text
        all.readOnly("nametag", this::getNametag);

        /// The gamemode: `survival`, `creative`, `adventure` or `spectator`, or `GAMEMODE_CREATIVE`
        all.id("gamemode", this::getGamemode, to -> setGamemode(to.substring(to.indexOf(':') + 1)));
        /// The experience level
        all.whole("level", this::getLevel, to -> setLevel((int) Properties.between("level", to, 0, Integer.MAX_VALUE)));
        /// How full the experience bar is, from 0 to 1
        all.number("level_progress", this::getLevelProgress, to -> setLevelProgress(Properties.between("level_progress", to, 0, 1)));
        /// The food, from 0 to 20
        all.whole("food", this::getFood, to -> setFood((int) Properties.between("food", to, 0, 20)));
        /// How long the food lasts before it goes down, from 0 to 20
        all.number("saturation", this::getSaturation, to -> setSaturation(Properties.between("saturation", to, 0, 20)));
        /// Whether the player may fly, also in survival
        all.flag("can_fly", this::canFly, this::setCanFly);
        /// Whether the player is flying. Making them fly needs `can_fly`
        all.flag("flying", this::isFlying, this::changeFlying);
        /// How fast the player flies. `0.05` is normal
        all.number("fly_speed", this::getFlySpeed, to -> setFlySpeed(Properties.between("fly_speed", to, 0, 0.5)));
        /// The slot of the hotbar the player holds, from 1 to 9
        all.whole("selected_slot", this::getSelectedSlot, to -> setSelectedSlot((int) Properties.between("selected_slot", to, 1, 9)));
        /// The items the player carries, as a list of 36 [items](https://wiki.tutla.net/tums/scripting/types/item), with `nothing` for an empty slot. The first 9 are the hotbar. Changing it to a list empties the slots after it, so `[]` clears it. What is worn is not in it
        /// @tums.value a list of items
        all.any("inventory", this::getInventory, this::changeInventory);
        /// Whether the player is sneaking
        /// @tums.value true or false
        all.readOnly("sneaking", this::isSneaking);
        /// Whether the player is sprinting
        /// @tums.value true or false
        all.readOnly("sprinting", this::isSprinting);
        /// Whether the player is in bed
        /// @tums.value true or false
        all.readOnly("sleeping", this::isSleeping);
        /// How long the player's connection takes, in milliseconds
        /// @tums.value a number
        all.readOnly("ping", this::getPing);
    }

    String getGamemode();
    /** @param gamemode like creative */
    void setGamemode(String gamemode);
    Integer getLevel();
    void setLevel(int level);
    Float getLevelProgress();
    void setLevelProgress(double progress);
    Integer getFood();
    void setFood(int food);
    Float getSaturation();
    void setSaturation(double saturation);
    Boolean canFly();
    void setCanFly(boolean canFly);
    Boolean isFlying();
    void setFlying(boolean flying);
    Float getFlySpeed();
    void setFlySpeed(double speed);
    /** 1 to 9 */
    Integer getSelectedSlot();
    void setSelectedSlot(int slot);
    /** @return an item or null for each slot */
    List<Object> getInventory();
    /** @param items an item, the id of one, or null for none, for each of the slots */
    void setInventory(List<Object> items);
    Boolean isSneaking();
    Boolean isSprinting();
    Boolean isSleeping();
    Integer getPing();

    private void changeFlying(boolean flying) {
        if (flying && !canFly()) throw new IllegalArgumentException("This player may not fly, change can_fly to true first");
        setFlying(flying);
    }

    private void changeInventory(Object value) {
        List<Object> items = Properties.list("inventory", value);
        if (items.size() > INVENTORY_SIZE) {
            throw new IllegalArgumentException("An inventory has " + INVENTORY_SIZE + " slots, not " + items.size());
        }
        while (items.size() < INVENTORY_SIZE) items.add(null);
        setInventory(items);
    }
}
