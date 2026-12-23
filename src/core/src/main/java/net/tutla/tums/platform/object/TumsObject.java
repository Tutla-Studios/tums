package net.tutla.tums.platform.object;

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
 * changes one. So a script's thread reads them without touching the game.
 */
public abstract class TumsObject extends Variable implements HasProperties {
    protected TumsObject(String name) {
        super(name, null, null);
        value = this;
    }

    /** Finds the thing as the server has it now, before it is changed. Throws IllegalArgumentException if it is gone */
    protected abstract void prepare();

    /** Reads every property again. Only on the game's thread */
    public final void refresh() {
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
            single.set().accept(value);
            refresh();
            return;
        }
        for (Map.Entry<String, Properties.Family> family : all.families.entrySet()) {
            if (!property.startsWith(family.getKey())) continue;
            prepare();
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
