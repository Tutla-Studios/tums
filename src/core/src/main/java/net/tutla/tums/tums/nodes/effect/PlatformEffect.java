package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.Tums;
import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.List;
import java.util.function.Consumer;

/** An effect that acts on the game. Reads its arguments, then runs it on the server or the client. */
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

    // ---------------------------------------------------------------- running

    void onServer(Consumer<ServerActions> effect) {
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
    }

    private void run(Runnable effect) {
        try {
            effect.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            interpreter.error("EffectError", e.getMessage(), null);
        }
    }
}
