package net.tutla.tums.platform.object;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * The properties of one object. Each has a kind, which checks what a script gives it before it gets to the
 * loader, so every loader has the same errors. A getter gives null for what the object does not have.
 */
public final class Properties {
    record Property(Supplier<?> get, Consumer<Object> set) {}

    record Family(Supplier<? extends Map<String, ?>> get, BiConsumer<String, Object> set) {}

    final Map<String, Property> single = new LinkedHashMap<>();
    final Map<String, Family> families = new LinkedHashMap<>();

    /** A property a script cannot change */
    public void readOnly(String name, Supplier<?> get) {
        single.put(name, new Property(get, null));
    }

    public void number(String name, Supplier<? extends Number> get, DoubleConsumer set) {
        any(name, get, value -> set.accept(number(name, value)));
    }

    public void whole(String name, Supplier<? extends Number> get, IntConsumer set) {
        any(name, get, value -> set.accept(whole(name, value)));
    }

    public void flag(String name, Supplier<Boolean> get, Consumer<Boolean> set) {
        any(name, get, value -> set.accept(flag(name, value)));
    }

    /** Text that can be cleared: {@code nothing} gets to the setter as null */
    public void text(String name, Supplier<String> get, Consumer<String> set) {
        any(name, get, value -> set.accept(value == null ? null : text(name, value)));
    }

    /** The name of something in the game, like {@code minecraft:stone} */
    public void id(String name, Supplier<String> get, Consumer<String> set) {
        any(name, get, value -> set.accept(id(name, value)));
    }

    public void texts(String name, Supplier<List<String>> get, Consumer<List<String>> set) {
        any(name, get, value -> set.accept(list(name, value).stream().map(text -> text(name, text)).toList()));
    }

    /** A property whose setter checks the value itself */
    public void any(String name, Supplier<?> get, Consumer<Object> set) {
        single.put(name, new Property(get, set));
    }

    /**
     * One property for each thing of a kind, like {@code EFFECT_SPEED} for {@code minecraft:speed}.
     *
     * @param get the ones the object has, by their id
     * @param set takes an id
     */
    public void family(String prefix, Supplier<? extends Map<String, ?>> get, BiConsumer<String, Object> set) {
        families.put(prefix, new Family(get, set));
    }

    // ---------------------------------------------------------------- checks

    public static double number(String name, Object value) {
        if (value instanceof Number n && Double.isFinite(n.doubleValue())) return n.doubleValue();
        throw wrong(name, "a number", value);
    }

    public static int whole(String name, Object value) {
        double n = number(name, value);
        if (n != Math.rint(n) || Math.abs(n) > Integer.MAX_VALUE) throw wrong(name, "a whole number", value);
        return (int) n;
    }

    public static boolean flag(String name, Object value) {
        if (value instanceof Boolean b) return b;
        throw wrong(name, "true or false", value);
    }

    public static String id(String name, Object value) {
        if (value instanceof String || value instanceof TumsObject) return TumsObject.fullId(value.toString());
        throw wrong(name, "a name like \"minecraft:stone\"", value);
    }

    /** The most characters the game can send to a player in one text */
    public static final int MAX_TEXT = 20_000;

    public static String text(String name, Object value) {
        String text = String.valueOf(value);
        if (text.length() <= MAX_TEXT) return text;
        throw new IllegalArgumentException(name + " can have at most " + MAX_TEXT + " characters, not " + text.length());
    }

    /** Throws for a place outside of what the game can handle, where it crashes or loses what is there */
    public static void place(double x, double y, double z) {
        between("x", x, -MAX_XZ, MAX_XZ);
        between("y", y, -MAX_Y, MAX_Y);
        between("z", z, -MAX_XZ, MAX_XZ);
    }

    private static final double MAX_XZ = 29_999_999, MAX_Y = 20_000_000;

    /** The same direction from -180 to 180 */
    public static float yaw(double yaw) {
        if (!Double.isFinite(yaw)) throw new IllegalArgumentException("yaw has to be a number, not " + yaw);
        return (float) Math.IEEEremainder(yaw, 360);
    }

    /** A list, where {@code nothing} is an empty one */
    public static List<Object> list(String name, Object value) {
        if (value == null) return new ArrayList<>();
        if (value instanceof List<?> list) return new ArrayList<>(list);
        throw wrong(name, "a list", value);
    }

    /** A TSON, where {@code nothing} is an empty one */
    public static Map<String, Object> tson(String name, Object value) {
        Map<String, Object> all = new LinkedHashMap<>();
        if (value == null) return all;
        if (!(value instanceof Map<?, ?> map)) throw wrong(name, "a TSON", value);
        map.forEach((key, item) -> all.put(String.valueOf(key), item));
        return all;
    }

    public static double between(String name, double value, double min, double max) {
        if (value >= min && value <= max) return value;
        throw new IllegalArgumentException(name + " has to be between " + plain(min) + " and " + plain(max) + ", not " + plain(value));
    }

    private static String plain(double n) {
        return n == Math.rint(n) && Math.abs(n) < 1e15 ? String.valueOf((long) n) : String.valueOf(n);
    }

    private static IllegalArgumentException wrong(String name, String needed, Object value) {
        return new IllegalArgumentException(name + " needs " + needed + ", not "
                + (value == null ? "nothing" : value instanceof String ? "\"" + value + "\"" : value));
    }
}
