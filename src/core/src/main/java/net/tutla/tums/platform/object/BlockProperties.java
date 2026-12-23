package net.tutla.tums.platform.object;

import java.util.LinkedHashMap;
import java.util.Map;

/// A block in the world, like `event_block` in a `block_use` event. Here are all of its properties:
///
/// <!-- properties -->
///
/// Change one with the [change](https://wiki.tutla.net/tums/scripting/basic/effects) effect, like `change event_block's type to BLOCK_GOLD_BLOCK`. The ones marked *read only* cannot be changed.
///
/// `event_block == BLOCK_STONE` is true when the block is stone, and printing a block prints its type. The properties are read again after an effect or a `wait`, and at least four times a second.
///
/// In a `block_break` event these are the properties the block had. Changing its `type` puts a new block in its place.
///
/// @tums.title Block
/// @tums.summary What a script can read and change about a block
public interface BlockProperties extends HasProperties {
    @Override
    default void properties(Properties all) {
        /// What block it is, like `minecraft:stone` or `BLOCK_STONE`. `BLOCK_AIR` removes it
        all.id("type", this::getType, this::setType);
        /// The block's own settings as a TSON, like `{"facing": "north", "open": false}` for a door. Change only the ones you name: `change event_block's state to {open: true}`
        /// @tums.value a TSON
        all.any("state", this::state, this::changeState);
        /// The X coordinate of the block
        /// @tums.value a number
        all.readOnly("x", this::getX);
        /// The Y coordinate of the block
        /// @tums.value a number
        all.readOnly("y", this::getY);
        /// The Z coordinate of the block
        /// @tums.value a number
        all.readOnly("z", this::getZ);
        /// The world the block is in, like `minecraft:overworld` or `WORLD_OVERWORLD`
        /// @tums.value a name
        all.readOnly("world", this::getWorld);
        /// The biome the block is in, like `minecraft:plains`
        /// @tums.value a name
        all.readOnly("biome", this::getBiome);
        /// How light it is there, from 0 to 15
        /// @tums.value a number
        all.readOnly("light", this::getLight);
        /// The redstone power it gets, from 0 to 15
        /// @tums.value a number
        all.readOnly("power", this::getPower);
        /// The Minecraft block itself, for addons working in Java: a `BlockState` on Fabric and NeoForge, a `Block` on Spigot/Paper
        /// @tums.value a Java object
        all.readOnly("javaclass", this::getJavaObject);
    }

    String getType();
    void setType(String id);
    /** @return the settings as the game writes them */
    Map<String, String> getState();
    /** Changes only the settings given. Throws an IllegalArgumentException for one the block does not have */
    void setState(Map<String, String> changes);
    int getX();
    int getY();
    int getZ();
    String getWorld();
    String getBiome();
    int getLight();
    int getPower();
    Object getJavaObject();

    private Map<String, Object> state() {
        Map<String, Object> all = new LinkedHashMap<>();
        getState().forEach((name, value) -> all.put(name, switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> value.matches("\\d+") ? (Object) Double.valueOf(value) : value;
        }));
        return all;
    }

    private void changeState(Object value) {
        setState(settings(value));
    }

    /** A TSON of settings as the game writes them */
    static Map<String, String> settings(Object value) {
        Map<String, String> changes = new LinkedHashMap<>();
        Properties.tson("state", value).forEach((name, to) ->
                changes.put(name, to instanceof Number ? String.valueOf(Properties.whole(name, to)) : String.valueOf(to)));
        return changes;
    }
}
