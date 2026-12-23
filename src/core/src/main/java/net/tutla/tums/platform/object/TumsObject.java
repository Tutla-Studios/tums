package net.tutla.tums.platform.object;

import java.util.function.Consumer;
import java.util.Objects;
import net.tutla.tums.tusan.interpreter.ScriptRun;
import net.tutla.tums.tusan.Variable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A variable that is something of the game's: a player, an entity, an item or a block. Each loader has its own.
 * <p>
 * Its properties are read all at once, on the game's thread, when it is made and whenever the change effect
 * changes one. So a script's thread reads them without touching the game. {@link #renew} reads them again when they
 * may be old.
 */
public abstract class TumsObject extends Variable implements HasProperties, Cloneable {
    // two items are the same if all of this is
    private static final List<String> OF_ITEM = List.of("type", "amount", "name", "lore", "damage", "max_damage",
            "unbreakable", "glint", "enchantments");
    private static final List<String> OF_BLOCK = List.of("world", "x", "y", "z");

    private volatile long readAt;
    private volatile boolean kept;

    protected TumsObject(String name) {
        super(name, null, null);
        value = this;
    }

    /** Finds the thing as the server has it now, before it is changed. Throws IllegalArgumentException if it is gone */
    protected abstract void prepare();

    /** What runs something on the thread of the game this is in, or null if it never changes by itself */
    protected Consumer<Runnable> game() {
        return null;
    }

    /** Finds it as it is now, to read it again. False if it is gone. Only on the game's thread */
    protected boolean find() {
        return false;
    }

    /**
     * Reads the properties again if they may have changed since. They stay as they were for something that is gone.
     * For a script's thread: this waits for the game.
     */
    public final void renew() {
        if (kept || !ScriptRun.isOld(readAt)) return;
        Consumer<Runnable> game = game();
        if (game == null) return;
        try {
            game.accept(() -> {
                if (find()) refresh(); else readAt = System.nanoTime();
            });
        } catch (IllegalArgumentException gone) {
            readAt = System.nanoTime();
        }
    }

    /** For after an effect that has read the properties itself, so they are not read twice */
    public final void justRead() {
        readAt = System.nanoTime();
    }

    /** Keeps the properties as they are now until a script changes one, like those of a block that is broken */
    public final void keep() {
        kept = true;
    }

    /** One of its own for another run of a script, which can give it properties */
    public TumsObject copy() {
        try {
            TumsObject copy = (TumsObject) clone();
            copy.value = copy;
            copy.properties = new ConcurrentHashMap<>(properties);
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    /** Reads every property again. Only on the game's thread */
    public final void refresh() {
        readAt = System.nanoTime();
        Properties all = new Properties();
        properties(all);
        Map<String, Variable> fresh = new ConcurrentHashMap<>(); // scripts may be reading: handlers share event variables
        all.single.forEach((name, property) -> fresh.put(name, variable(name, property.get().get())));
        all.families.forEach((prefix, family) -> {
            Map<String, ?> present = family.get().get();
            if (present != null) present.forEach((id, value) -> {
                String name = constant(prefix, id);
                if (name != null) fresh.put(name, variable(name, value));
            });
        });
        if (properties != null) {
            properties.forEach((name, value) -> { // what a script added with set stays
                if (all.families.keySet().stream().noneMatch(name::startsWith)) fresh.putIfAbsent(name, value);
            });
        }
        properties = fresh;
    }

    /**
     * Changes a property in the game. Only on the server's thread.
     *
     * @throws IllegalArgumentException for a script's mistake, with a message for its author
     */
    public final void change(String property, Object value) {
        Properties all = new Properties();
        properties(all);
        Properties.Property single = all.single.get(property);
        if (single != null) {
            if (single.set() == null) throw new IllegalArgumentException(property + " can only be read, not changed");
            prepare();
            kept = false;
            single.set().accept(value);
            refresh();
            return;
        }
        for (Map.Entry<String, Properties.Family> family : all.families.entrySet()) {
            if (!property.startsWith(family.getKey())) continue;
            prepare();
            kept = false;
            family.getValue().set().accept(fullId(property.substring(family.getKey().length())), value);
            refresh();
            return;
        }
        List<String> names = new ArrayList<>();
        all.single.forEach((name, it) -> {
            if (it.set() != null) names.add(name);
        });
        all.families.keySet().forEach(prefix -> names.add(prefix + "..."));
        if (names.isEmpty()) throw new IllegalArgumentException(this + " has nothing that can be changed from here");
        throw new IllegalArgumentException(this + " has no property called " + property + ". You can change: " + String.join(", ", names));
    }

    private static Variable variable(String name, Object value) {
        if (value instanceof Variable v) return v;
        return new Variable(name, value instanceof Number n ? (Object) number(n) : value, null);
    }

    // a Double, like every other number; by way of text, as the float 0.1 is 0.10000000149 as a double
    private static double number(Number n) {
        return n instanceof Float ? Double.parseDouble(n.toString()) : n.doubleValue();
    }

    /** @return minecraft:speed as EFFECT_SPEED, or null for one a mod added, which has no such name */
    private static String constant(String prefix, String id) {
        return id.startsWith("minecraft:") ? prefix + id.substring("minecraft:".length()).toUpperCase(Locale.ROOT) : null;
    }

    /** @return the id in full: Speed as minecraft:speed */
    public static String fullId(String id) {
        String lower = id.strip().toLowerCase(Locale.ROOT);
        return lower.contains(":") ? lower : "minecraft:" + lower;
    }

    /** Whether this is a thing of that type, so `event_item == ITEM_DIAMOND` works */
    public boolean isType(String id) {
        Variable type = properties.get("type");
        return type != null && fullId(id).equals(type.value);
    }

    private Object read(String property) {
        Variable found = properties.get(property);
        return found == null ? null : found.value;
    }

    /** Whether it is the same player, entity or block, or an item that is just the same */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TumsObject that)) return false;
        if (read("uuid") != null) return read("uuid").equals(that.read("uuid"));
        List<String> compared = this instanceof BlockProperties && that instanceof BlockProperties ? OF_BLOCK
                : this instanceof ItemProperties && that instanceof ItemProperties ? OF_ITEM : null;
        return compared != null && compared.stream().allMatch(name -> Objects.equals(read(name), that.read(name)));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(read("uuid"));
    }

    /** What a script sees when it prints this: its type */
    @Override
    public String toString() {
        Variable type = properties == null ? null : properties.get("type");
        return type == null ? name : String.valueOf(type.value);
    }

    /** A map with its keys in the order they are added */
    static Map<String, Object> tson(Object... keysAndValues) {
        Map<String, Object> all = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) all.put((String) keysAndValues[i], keysAndValues[i + 1]);
        return all;
    }
}
