package net.tutla.tums.platform.object;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// Any entity: an animal, a monster, an arrow, a dropped item. Here are all of its properties:
///
/// <!-- properties -->
///
/// Change one with the [change](https://wiki.tutla.net/tums/scripting/basic/effects) effect, like `change event_entity's health to 10`. The ones marked *read only* cannot be changed.
///
/// Health, attributes, potion effects and what is held or worn are only there on living things. On anything else they are `nothing`, and changing them is an error.
///
/// `event_entity == ENTITY_PIG` is true when the entity is a pig.
///
/// ## Potion effects
///
/// There is a property for each potion effect, called `EFFECT_` and its name in capitals:
///
/// - `change event_player's EFFECT_SPEED to 2` gives Speed II for good
/// - `change event_player's EFFECT_SPEED to {level: 2, duration: 30 seconds, hidden: true}` gives it for 30 seconds, without particles. Everything in it is optional
/// - `change event_player's EFFECT_SPEED to nothing` takes it away
/// - `event_player's EFFECT_SPEED` is the level, or `nothing` without the effect
///
/// `effects` has all of them at once, and changing it takes away those you leave out: `change event_player's effects to {EFFECT_SPEED: 2, EFFECT_HASTE: {duration: 1 minute}}`. Use it with text like `"somemod:bleeding"` for effects a mod added.
///
/// ## Attributes
///
/// There is a property for each [attribute](https://minecraft.wiki/w/Attribute) too, like `ATTRIBUTE_JUMP_STRENGTH` or `ATTRIBUTE_GRAVITY`. Changing one sets its base, and what the entity wears still adds to that. Each has a lowest and a highest, and anything beyond those is an `EffectError` which says them.
///
/// ## Up to date
///
/// The properties are those of the moment the event happened. After an effect or a `wait`, and at least four times a second, they are read again. Once something is gone from the world they stay as they were.
///
/// @tums.title Entity
/// @tums.summary What a script can read and change about an entity
public interface EntityProperties extends HasProperties {
    int TICKS = 20; // in a second
    int FOREVER = -1;

    @Override
    default void properties(Properties all) {
        /// The name of the entity. Changing it is the same as changing `nametag`
        all.text("name", this::getName, this::setNametag);
        /// The nametag name of the entity, or `nothing`
        all.text("nametag", this::getNametag, this::setNametag);
        /// Whether the nametag can be seen from afar, without looking at the entity
        all.flag("nametag_visible", this::isNametagVisible, this::setNametagVisible);
        /// The entity's UUID. Prints as text, but is not text
        /// @tums.value a Java object
        all.readOnly("uuid", this::getUuid);
        /// What kind of entity it is, like `minecraft:pig` or `ENTITY_PIG`
        /// @tums.value a name
        all.readOnly("type", this::getType);
        /// The tags the `/tag` command gives, as a list
        all.texts("tags", this::getTags, this::setTags);

        // Position
        /// The X coordinate of the entity
        all.number("x", () -> getPosition()[0], to -> move(0, to));
        /// The Y coordinate of the entity
        all.number("y", () -> getPosition()[1], to -> move(1, to));
        /// The Z coordinate of the entity
        all.number("z", () -> getPosition()[2], to -> move(2, to));
        /// Which way it looks: 0 is south, 90 is west, 180 is north and -90 is east
        all.number("yaw", () -> getPosition()[3], to -> move(3, to));
        /// The pitch of the entity, from -90 (up) to 90 (down)
        all.number("pitch", () -> getPosition()[4], to -> move(4, Properties.between("pitch", to, -90, 90)));
        /// The world the entity is in, like `minecraft:overworld` or `WORLD_OVERWORLD`. Changing it moves the entity to the same coordinates there
        all.id("world", this::getWorld, this::setWorld);
        /// How fast the entity moves along X, in blocks per tick
        all.number("velocity_x", () -> getVelocity()[0], to -> push(0, to));
        /// How fast the entity moves up, or down when below 0. `change event_player's velocity_y to 1` launches them
        all.number("velocity_y", () -> getVelocity()[1], to -> push(1, to));
        /// How fast the entity moves along Z
        all.number("velocity_z", () -> getVelocity()[2], to -> push(2, to));
        /// Whether it stands on the ground
        /// @tums.value true or false
        all.readOnly("on_ground", this::isOnGround);

        // Health
        /// The health, up to `max_health`. 2 is one heart. Use the `kill` effect to kill
        all.number("health", this::getHealth, this::changeHealth);
        /// The most health it can have, from 1 to 1024
        all.number("max_health", () -> attribute("max_health"), to -> changeAttribute("minecraft:max_health", to));
        /// The yellow hearts a golden apple gives. Raises `ATTRIBUTE_MAX_ABSORPTION` when that is lower
        all.number("absorption", this::getAbsorption, this::changeAbsorption);
        /// The points of armor, up to 30
        all.number("armor", () -> attribute("armor"), to -> changeAttribute("minecraft:armor", to));
        /// How much damage it does
        all.number("attack_damage", () -> attribute("attack_damage"), to -> changeAttribute("minecraft:attack_damage", to));
        /// How fast it walks. `0.1` for a player
        all.number("movement_speed", () -> attribute("movement_speed"), to -> changeAttribute("minecraft:movement_speed", to));
        /// How big it is. `1` is normal, `2` is twice as big
        all.number("scale", () -> attribute("scale"), to -> changeAttribute("minecraft:scale", to));

        // State
        /// How many seconds it keeps burning
        all.number("burn_time", () -> seconds(getFireTicks()), to -> setFireTicks(ticks("burn_time", to)));
        /// How many seconds it has been freezing, as in powder snow. It is hurt from 7
        all.number("freeze_time", () -> seconds(getFreezeTicks()), to -> setFreezeTicks(ticks("freeze_time", to)));
        /// How many seconds of air it has left. A player has 15
        all.number("air", () -> seconds(getAirTicks()), to -> setAirTicks(ticks("air", to)));
        /// Whether it has a glowing outline
        all.flag("glowing", this::isGlowing, this::setGlowing);
        /// Whether it is invisible. On Fabric and NeoForge this ends when one of its potion effects starts or ends: `EFFECT_INVISIBILITY` lasts
        all.flag("invisible", this::isInvisible, this::setInvisible);
        /// Whether nothing can hurt it
        all.flag("invulnerable", this::isInvulnerable, this::setInvulnerable);
        /// Whether it makes no sounds
        all.flag("silent", this::isSilent, this::setSilent);
        /// Whether it falls
        all.flag("gravity", this::hasGravity, this::setGravity);
        /// Whether a mob moves and thinks. `nothing` for anything else
        all.flag("ai", this::hasAi, this::setAi);
        /// Whether it is a baby. `nothing` for what has no babies
        all.flag("baby", this::isBaby, this::setBaby);

        // Equipment
        /// The [item](https://wiki.tutla.net/tums/scripting/types/item) in its main hand, or `nothing`. Like the ones below, you can change it to an item or to a name, like `ITEM_DIAMOND_SWORD`
        /// @tums.value an item
        all.any("held_item", () -> getEquipment("mainhand"), to -> setEquipment("mainhand", to));
        /// The item in its other hand
        /// @tums.value an item
        all.any("offhand_item", () -> getEquipment("offhand"), to -> setEquipment("offhand", to));
        /// The item on its head
        /// @tums.value an item
        all.any("helmet", () -> getEquipment("head"), to -> setEquipment("head", to));
        /// The item on its chest
        /// @tums.value an item
        all.any("chestplate", () -> getEquipment("chest"), to -> setEquipment("chest", to));
        /// The item on its legs
        /// @tums.value an item
        all.any("leggings", () -> getEquipment("legs"), to -> setEquipment("legs", to));
        /// The item on its feet
        /// @tums.value an item
        all.any("boots", () -> getEquipment("feet"), to -> setEquipment("feet", to));

        /// All its potion effects as a TSON, like `{"minecraft:speed": {level: 2, duration: 30, hidden: false}}`. The duration is in seconds, or `nothing` for one that does not end
        /// @tums.value a TSON
        all.any("effects", this::effects, this::changeEffects);
        /// The level of one potion effect, like `EFFECT_SPEED`, or `nothing` without it. Change it to a level from 0 to 255, or to a TSON with a `level`, a `duration` and `hidden`
        /// @tums.value a whole number, or a TSON
        all.family("EFFECT_", this::effectLevels, this::changeEffect);
        /// One attribute, like `ATTRIBUTE_GRAVITY`
        /// @tums.value a number
        all.family("ATTRIBUTE_", this::getAttributes, (id, to) -> changeAttribute(id, Properties.number(id, to)));

        /// The Minecraft entity itself, for addons working in Java
        /// @tums.value a Java object
        all.readOnly("javaclass", this::getJavaObject);
    }

    // ---------------------------------------------------------------- what each loader does
    // Getters give null for what this entity does not have; setters throw an IllegalArgumentException for it

    String getName();
    String getNametag();
    void setNametag(String name);
    Boolean isNametagVisible();
    void setNametagVisible(boolean visible);
    Object getUuid();
    String getType();
    List<String> getTags();
    void setTags(List<String> tags);

    /** @return x, y, z, yaw and pitch */
    double[] getPosition();
    void setPosition(double x, double y, double z, float yaw, float pitch);
    String getWorld();
    void setWorld(String id);
    /** @return x, y and z */
    double[] getVelocity();
    void setVelocity(double x, double y, double z);
    Boolean isOnGround();

    Double getHealth();
    void setHealth(double health);
    Double getAbsorption();
    void setAbsorption(double absorption);
    /** @return every attribute this entity has, by its id, with what it wears counted in. Null if it is not living */
    Map<String, Double> getAttributes();
    /** @return the lowest and the highest it can be, or null if that is not known */
    double[] getAttributeRange(String id);
    /** Sets the base of an attribute */
    void setAttribute(String id, double base);
    /** @return every effect it has. Null if it is not living */
    List<PotionEffect> getEffects();
    /** Gives the effect, in place of the one it has */
    void setEffect(PotionEffect effect);
    void removeEffect(String id);

    Integer getFireTicks();
    void setFireTicks(int ticks);
    Integer getFreezeTicks();
    void setFreezeTicks(int ticks);
    Integer getAirTicks();
    void setAirTicks(int ticks);
    Boolean isGlowing();
    void setGlowing(boolean glowing);
    Boolean isInvisible();
    void setInvisible(boolean invisible);
    Boolean isInvulnerable();
    void setInvulnerable(boolean invulnerable);
    Boolean isSilent();
    void setSilent(boolean silent);
    Boolean hasGravity();
    void setGravity(boolean gravity);
    Boolean hasAi();
    void setAi(boolean ai);
    Boolean isBaby();
    void setBaby(boolean baby);

    /** @param slot mainhand, offhand, head, chest, legs or feet */
    Object getEquipment(String slot);
    /** @param item an item, the id of one, or null for none */
    void setEquipment(String slot, Object item);

    Object getJavaObject();

    /** @param level from 1; @param ticks how long it lasts, or {@link #FOREVER} */
    record PotionEffect(String id, int level, int ticks, boolean hidden) {}

    // ---------------------------------------------------------------- the same on every loader

    private void move(int index, double to) {
        double[] at = getPosition();
        at[index] = to;
        Properties.place(at[0], at[1], at[2]);
        setPosition(at[0], at[1], at[2], Properties.yaw(at[3]), (float) at[4]);
    }

    private void push(int index, double to) {
        double[] speed = getVelocity();
        speed[index] = to;
        setVelocity(speed[0], speed[1], speed[2]);
    }

    private Double attribute(String name) {
        Map<String, Double> all = getAttributes();
        return all == null ? null : all.get("minecraft:" + name);
    }

    private void changeHealth(double to) {
        Double max = attribute("max_health");
        if (max != null) {
            if (to <= 0) throw new IllegalArgumentException("health has to be above 0, use the kill effect to kill");
            if (to > max) throw new IllegalArgumentException("health can be at most " + max + " here, change max_health first");
        }
        setHealth(to);
    }

    private void changeAbsorption(double to) {
        if (to < 0) throw new IllegalArgumentException("absorption cannot be below 0");
        // the game allows none without this, so make room for it
        Double max = attribute("max_absorption");
        if (max != null && to > max) changeAttribute("minecraft:max_absorption", to);
        setAbsorption(to);
    }

    private void changeAttribute(String id, double to) {
        double[] range = getAttributeRange(id);
        if (range != null) Properties.between(id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id, to, range[0], range[1]);
        setAttribute(id, to);
        Double health = getHealth(), max = attribute("max_health");
        if (health != null && max != null && health > max) setHealth(max); // the game does so too, but a tick later
    }

    private Map<String, Object> effects() {
        List<PotionEffect> effects = getEffects();
        if (effects == null) return null;
        Map<String, Object> all = new LinkedHashMap<>();
        for (PotionEffect effect : effects) {
            all.put(effect.id, TumsObject.tson("level", (double) effect.level,
                    "duration", effect.ticks == FOREVER ? null : (Object) seconds(effect.ticks), "hidden", effect.hidden));
        }
        return all;
    }

    private Map<String, Integer> effectLevels() {
        List<PotionEffect> effects = getEffects();
        if (effects == null) return null;
        Map<String, Integer> all = new LinkedHashMap<>();
        for (PotionEffect effect : effects) all.put(effect.id, effect.level);
        return all;
    }

    private void changeEffects(Object value) {
        Map<String, PotionEffect> wanted = new LinkedHashMap<>();
        // all of them read before any is changed, so a mistake in one changes nothing
        Properties.tson("effects", value).forEach((id, effect) -> {
            String full = TumsObject.fullId(id);
            wanted.put(full, effect(full, effect));
        });
        List<PotionEffect> now = getEffects();
        if (now != null) for (PotionEffect effect : List.copyOf(now)) removeEffect(effect.id);
        wanted.values().forEach(effect -> {
            if (effect != null) setEffect(effect);
        });
    }

    private void changeEffect(String id, Object value) {
        PotionEffect effect = effect(id, value);
        if (effect == null) removeEffect(id); else setEffect(effect);
    }

    // a level, or a TSON with level, duration and hidden, or null for none
    private static PotionEffect effect(String id, Object value) {
        if (value == null) return null;
        Map<String, Object> all = value instanceof Number
                ? TumsObject.tson("level", value)
                : Properties.tson(id, value);
        for (String key : all.keySet()) {
            if (!Set.of("level", "duration", "hidden").contains(key)) {
                throw new IllegalArgumentException("A potion effect has a level, a duration and hidden, but no " + key);
            }
        }
        int level = Properties.whole("level", all.getOrDefault("level", 1));
        if (level == 0) return null;
        Properties.between("level", level, 0, 255);
        Object duration = all.get("duration");
        int ticks = duration == null ? FOREVER : ticks("duration", Properties.number("duration", duration));
        if (ticks == 0) return null;
        return new PotionEffect(id, level, ticks, Properties.flag("hidden", all.getOrDefault("hidden", false)));
    }

    private static Double seconds(Integer ticks) {
        return ticks == null ? null : (Double) Math.max(0, ticks / (double) TICKS);
    }

    private static int ticks(String name, double seconds) {
        return (int) Math.round(Properties.between(name, seconds, 0, 100_000_000) * TICKS);
    }
}
