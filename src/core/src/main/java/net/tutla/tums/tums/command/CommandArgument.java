package net.tutla.tums.tums.command;

import net.tutla.tums.Tums;
import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.platform.GameNames;
import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.nodes.base.function.FunctionParameter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One argument of a command: what can be typed for it, and what a script gets for that */
public final class CommandArgument extends FunctionParameter {
    private static final int LISTED = 10; // how many choices an error names

    public enum Kind {
        STRING, NUMBER, BOOL, CHOICE, TEXT, PLAYER,
        ITEM("an item"), BLOCK("a block"), ENTITY("an entity"), EFFECT("an effect"), ENCHANTMENT("an enchantment"),
        GAMEMODE("a gamemode"), WORLD("a world");

        /** What it is called, for something the game has names for */
        private final String text;

        Kind() {
            this(null);
        }

        Kind(String text) {
            this.text = text;
        }

        private GameNames.Kind names() {
            return text == null ? null : GameNames.Kind.valueOf(name());
        }
    }

    /** Null for as long as the script has not said */
    public Kind kind;
    /** The choices written out in the script */
    public List<?> choices;
    /** Or the name of the script's variable that has them */
    public String variable;

    public CommandArgument(String name) {
        super(name);
    }

    /** What stands for it where nothing is typed yet */
    String placeholder() {
        return "<" + name + ">";
    }

    String usage() {
        return required ? placeholder() : "[" + name + "]";
    }

    // the choices there are now, by how they are typed
    private Map<String, Object> choices(ScriptCommand command) {
        List<?> now = choices;
        if (variable != null) {
            Variable found = command.script().shared(variable);
            now = found != null && found.value instanceof List<?> list ? list : List.of();
        }
        Map<String, Object> all = new LinkedHashMap<>();
        for (Object choice : now) {
            if (choice != null) all.putIfAbsent(text(choice), choice);
        }
        return all;
    }

    /** A value as it is typed: 1 and not 1.0, and the name of a player */
    private static String text(Object value) {
        if (value instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue()) && Math.abs(n.doubleValue()) < 1e15) {
            return String.valueOf(n.longValue());
        }
        if (value instanceof TumsObject object && object.properties.get("name") instanceof Variable name && name.value != null) {
            return String.valueOf(name.value);
        }
        return String.valueOf(value);
    }

    /**
     * The value for what was typed. Only on the game's thread.
     *
     * @throws IllegalArgumentException if it cannot be that, with a message for the player
     */
    Object read(String typed, ScriptCommand command) {
        return switch (kind) {
            case STRING, TEXT -> typed;
            case NUMBER -> {
                if (!typed.matches("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)") || Double.isInfinite(Double.parseDouble(typed))) {
                    throw new IllegalArgumentException(name + " has to be a number, not " + typed);
                }
                yield Double.parseDouble(typed);
            }
            case BOOL -> {
                if (!typed.equalsIgnoreCase("true") && !typed.equalsIgnoreCase("false")) {
                    throw new IllegalArgumentException(name + " has to be true or false, not " + typed);
                }
                yield typed.equalsIgnoreCase("true");
            }
            case CHOICE -> choice(typed, choices(command));
            case PLAYER -> {
                TumsObject player = player(typed, command.side);
                if (player == null) throw new IllegalArgumentException("There is no player called " + typed + " here");
                yield player;
            }
            default -> {
                String id = kind == Kind.GAMEMODE ? typed.toLowerCase(Locale.ROOT) : TumsObject.fullId(typed);
                List<String> names = names();
                // none: they are not known here, so it cannot be told
                if (!names.isEmpty() && !names.contains(id)) throw new IllegalArgumentException(typed + " is not " + kind.text);
                yield id;
            }
        };
    }

    private Object choice(String typed, Map<String, Object> all) {
        if (all.containsKey(typed)) return all.get(typed);
        for (Map.Entry<String, Object> choice : all.entrySet()) {
            if (choice.getKey().equalsIgnoreCase(typed)) return choice.getValue();
        }
        if (all.isEmpty()) throw new IllegalArgumentException("There is nothing to choose for " + name + " right now");
        List<String> some = all.keySet().stream().limit(LISTED).toList();
        throw new IllegalArgumentException(name + " can be " + String.join(", ", some) + (all.size() > LISTED ? "..." : "") + ", not " + typed);
    }

    /** What can be typed here, of which only those that go on from what is typed already are shown */
    List<String> suggestions(String typed, ScriptCommand command) {
        List<String> all = switch (kind) {
            case STRING, NUMBER, TEXT -> List.of();
            case BOOL -> List.of("true", "false");
            case CHOICE -> List.copyOf(choices(command).keySet());
            case PLAYER -> playerNames(command.side);
            default -> names();
        };
        if (all.isEmpty()) return typed.isEmpty() ? List.of(placeholder()) : List.of();
        List<String> matching = new ArrayList<>();
        for (String one : all) {
            // dia for minecraft:diamond, as in the game's own commands
            if (startsWith(one, typed) || kind.text != null && startsWith(one.substring(one.indexOf(':') + 1), typed)) matching.add(one);
        }
        return matching;
    }

    static boolean startsWith(String text, String start) {
        return text.regionMatches(true, 0, start, 0, start.length());
    }

    private List<String> names() {
        GameNames names = Tums.getGameNames();
        return names == null ? List.of() : names.names(kind.names());
    }

    private static List<String> playerNames(MinecraftEnvironment side) {
        ClientActions client = Tums.getClientActions();
        ServerActions server = Tums.getServerActions();
        if (side == MinecraftEnvironment.CLIENT) return client == null ? List.of() : client.playerNames();
        return server == null ? List.of() : server.playerNames();
    }

    private static TumsObject player(String name, MinecraftEnvironment side) {
        ClientActions client = Tums.getClientActions();
        ServerActions server = Tums.getServerActions();
        if (side == MinecraftEnvironment.CLIENT) return client == null ? null : client.player(name);
        return server == null ? null : server.player(name);
    }
}
