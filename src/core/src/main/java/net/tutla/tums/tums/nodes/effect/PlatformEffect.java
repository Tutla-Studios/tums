package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.Tums;
import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.Properties;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tums.TumsTokenType;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.ScriptRun;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.List;
import java.util.function.Consumer;

/// Every effect Tums has, with each way to write it. A word in square brackets is a value of your own, which can be any [expression](https://wiki.tutla.net/tums/scripting/basic/expressions):
///
/// - `[value]` - Anything
/// - `[text]` - Text. Anything else is written out, and a player or an entity becomes its name
/// - `[number]` - A number. Slots and amounts of items have to be whole
/// - `[time]` - A number of seconds, or one with a unit: `5`, `10 seconds`, `2 minutes`
/// - `[player]` - A player, like `event_player`, or the name of one who is online: `"Steve"`
/// - `[entity]` - An entity, like `event_entity`, or a player. For `spawn`: one made with `create`, or a name like `ENTITY_ZOMBIE`
/// - `[item]` - An item, like `event_item`, one made with `create`, or a name like `ITEM_DIAMOND`
/// - `[block]` - A block made with `create`, or a name like `BLOCK_STONE`
/// - `[type]` - What to make it from: a name like `ITEM_DIAMOND_SWORD`, `BLOCK_STONE` or `ENTITY_PIG`
/// - `[world]` - A world, like `WORLD_THE_NETHER` or an entity's `world`
/// - `[gamemode]` - A gamemode, like `GAMEMODE_CREATIVE`
/// - `[list]` - A list, or a TSON
/// - `[x]`, `[y]`, `[z]` - The coordinates of a place
///
/// These are written as they are, and cannot be an expression:
///
/// - `[name]` - The name of a variable
/// - `[thing]` - A variable holding a player, an entity, an item or a block, or a property that holds one: `event_player's held_item`
/// - `[property]` - The name of a property
/// - `[ordinal]` - Which item: `1st`, `2nd`, `3rd`, `4th` and so on
/// - `[file]` - The path of a file as text in quotes, from the scripts folder or a full one: `"images/ruby.png"`
/// - `[direction]` - `forward`, `backward`, `left` or `right`
///
/// Where an effect works depends on the side it acts on. [Effects](https://wiki.tutla.net/tums/scripting/basic/effects#client-and-server) explains which side your script runs on.
abstract class PlatformEffect extends Node {
    PlatformEffect(TusanContext ctx) {
        super(ctx);
    }

    // ---------------------------------------------------------------- arguments
    // The current token is the first one of the argument, and the last one of it afterwards

    Object value() {
        return new Expression(ctx).create().value;
    }

    String text() {
        Object value = value();
        // a player or an entity reads as its name
        if (!(value instanceof TumsObject) && value instanceof Variable v && v.properties != null && v.properties.containsKey("name")) {
            value = v.properties.get("name").value;
        }
        return value == null ? "nothing" : String.valueOf(value);
    }

    /** Text for a player to read */
    String message() {
        String text = text();
        if (text.length() > Properties.MAX_TEXT) {
            interpreter.error("EffectError", "This text is too long, it can have at most " + Properties.MAX_TEXT + " characters", null);
        }
        return text;
    }

    double number() {
        Object value = value();
        if (value instanceof Number n && Double.isFinite(n.doubleValue())) return n.doubleValue();
        interpreter.error("TypeError", token.value + " needs a number here", null);
        return 0;
    }

    int wholeNumber() {
        double n = number();
        if (n != Math.rint(n)) interpreter.error("TypeError", token.value + " needs a whole number here", null);
        return (int) n;
    }

    /** A player or an entity: the loader's own object, or the name of a player */
    Object target() {
        Object value = value();
        if (value instanceof String) return value;
        if (value instanceof Variable v && v.properties != null && v.properties.get("javaclass") instanceof Variable main
                && main.value != null) {
            return main.value;
        }
        interpreter.error("TypeError", token.value + " needs a player or an entity",
                List.of("Use a variable like event_player, or the name of an online player"));
        return null;
    }

    /** Moves past a keyword that has to come next, to the argument after it */
    void expect(String keyword) {
        interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, keyword);
        interpreter.tokenManager.nextToken();
    }

    /** Moves past a comma that has to come next, to the argument after it */
    void expectComma() {
        interpreter.tokenManager.expectTokenType(PrebuiltTusanTokenType.COMMA);
        interpreter.tokenManager.nextToken();
    }

    /** Moves to the argument after a keyword, if that keyword comes next */
    boolean accept(String keyword) {
        Token next = interpreter.tokenManager.getNextToken();
        if (next == null || next.type != PrebuiltTusanTokenType.KEYWORD || !next.value.equals(keyword)) return false;
        expect(keyword);
        return true;
    }

    /** Moves to the argument after a comma, if a comma comes next */
    boolean acceptComma() {
        Token next = interpreter.tokenManager.getNextToken();
        if (next == null || next.type != PrebuiltTusanTokenType.COMMA) return false;
        expectComma();
        return true;
    }

    /** Moves past a word of the effect that has to come next, to the argument after it */
    void expect(TumsTokenType word) {
        interpreter.tokenManager.expectTokenType(word);
        interpreter.tokenManager.nextToken();
    }

    /** Something made with create, or the name of one */
    Blueprint blueprint(Blueprint.Kind kind) {
        Object value = value();
        if (value instanceof Blueprint made) {
            if (made.kind != kind) interpreter.error("TypeError", made.name + " is " + made.kind.text + ", not " + kind.text, null);
            return made;
        }
        if (!(value instanceof String)) {
            interpreter.error("TypeError", token.value + " needs " + kind.text + " made with create, or the name of one", null);
        }
        return new Blueprint(kind.text, kind, TumsObject.fullId((String) value));
    }

    /** @param world null for the overworld */
    record Position(double x, double y, double z, String world) {}

    Position position() {
        expect(TumsTokenType.AT);
        double x = number();
        expectComma();
        double y = number();
        expectComma();
        double z = number();
        return new Position(x, y, z, acceptComma() ? TumsObject.fullId(text()) : null);
    }

    // ---------------------------------------------------------------- running

    /** Whether this runs on the client. An event of the server runs there, also in singleplayer */
    boolean isClient() {
        return interpreter.getCompileEnvironment() == MinecraftEnvironment.CLIENT;
    }

    /** An effect that changes something in the game */
    void onServer(Consumer<ServerActions> effect) {
        askServer(effect);
        ScriptRun.acted();
    }

    /** One that does not, so nothing has to be read again */
    void askServer(Consumer<ServerActions> effect) {
        ServerActions server = Tums.getServerActions();
        if (server == null) {
            interpreter.error("NoServer", "There is no server running here (yet)",
                    List.of("Server effects work on a server or in singleplayer, from `on server_start` onwards"));
            return;
        }
        run(() -> effect.accept(server));
    }

    void onClient(Consumer<ClientActions> effect) {
        ClientActions client = Tums.getClientActions();
        if (client == null) {
            interpreter.error("NoClient", "This effect only works in the game client, not on a server", null);
            return;
        }
        run(() -> effect.accept(client));
        ScriptRun.acted();
    }

    void run(Runnable effect) {
        try {
            effect.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            interpreter.error("EffectError", e.getMessage(), null);
        }
    }
}
