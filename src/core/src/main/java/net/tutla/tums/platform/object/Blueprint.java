package net.tutla.tums.platform.object;

import net.tutla.tums.platform.GameNames;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What the create effect makes: an item, a block or an entity that is not in the game yet. It only remembers its
 * type and what a script changed about it, so it needs no server. The give, place and spawn effects make the real
 * thing from it, as often as a script likes.
 */
public final class Blueprint extends TumsObject {
    public enum Kind {
        ITEM(ItemProperties.class, GameNames.Kind.ITEM, "an item"),
        BLOCK(BlockProperties.class, GameNames.Kind.BLOCK, "a block"),
        ENTITY(EntityProperties.class, GameNames.Kind.ENTITY, "an entity");

        public final GameNames.Kind names;
        /** With its article */
        public final String text;
        // which properties the real thing has. Its getters and setters lead nowhere
        private final Properties model = new Properties();

        Kind(Class<? extends HasProperties> properties, GameNames.Kind names, String text) {
            this.names = names;
            this.text = text;
            ((HasProperties) Proxy.newProxyInstance(properties.getClassLoader(), new Class<?>[]{properties},
                    (proxy, method, args) -> method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : null))
                    .properties(model);
        }
    }

    public final Kind kind;
    private String id;
    // in the order they were made, which is the order the real thing gets them in
    private final Map<String, Object> changes = new LinkedHashMap<>();

    /** @param id in full, like minecraft:diamond */
    public Blueprint(String name, Kind kind, String id) {
        super(name);
        this.kind = kind;
        this.id = id;
        refresh();
    }

    @Override
    public void properties(Properties all) {
        kind.model.single.forEach((name, property) -> {
            if (property.set() == null) {
                all.readOnly(name, () -> name.equals("type") ? id : null);
            } else if (name.equals("type")) {
                all.id(name, () -> id, to -> id = to);
            } else {
                all.any(name, () -> changes.get(name), to -> remember(name, to));
            }
        });
        kind.model.families.keySet().forEach(prefix ->
                all.family(prefix, () -> changed(prefix), (id, to) -> remember(prefix + id, to)));
    }

    private void remember(String property, Object value) {
        Object before = changes.remove(property); // so it goes to the end
        if (property.equals("state") && before instanceof Map<?, ?> old && value instanceof Map<?, ?> more) {
            Map<Object, Object> both = new LinkedHashMap<>(old); // changing one setting of a block leaves the others
            both.putAll(more);
            value = both;
        }
        changes.put(property, value);
    }

    private Map<String, Object> changed(String prefix) {
        Map<String, Object> all = new LinkedHashMap<>();
        changes.forEach((name, value) -> {
            if (name.startsWith(prefix)) all.put(name.substring(prefix.length()), value);
        });
        return all;
    }

    @Override
    protected void prepare() {}

    /** Every run of a script shares what it created */
    @Override
    public TumsObject copy() {
        return this;
    }

    /** The id of its type, in full */
    public synchronized String id() {
        return id;
    }

    /** What a script changed a property to, or null */
    public synchronized Object changed(String property, Object otherwise) {
        return changes.getOrDefault(property, otherwise);
    }

    /** Every event shares what a script created, and they run at the same time */
    public synchronized void changeHere(String property, Object value) {
        change(property, value);
    }

    /** Changes everything a script changed about this on the real thing. Only on the server's thread */
    public void applyTo(TumsObject real) {
        Map<String, Object> all;
        synchronized (this) {
            all = new LinkedHashMap<>(changes);
        }
        all.forEach(real::change);
    }
}
