package net.tutla.tums.tums.nodes.structure;

import net.tutla.tums.Tums;
import net.tutla.tums.tums.TumsTokenType;
import net.tutla.tums.tums.command.CommandArgument;
import net.tutla.tums.tums.command.ScriptCommand;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Types;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.TokenManager;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.TokenType;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.node.NodeConfig;
import net.tutla.tums.tusan.nodes.base.function.Parameters;
import net.tutla.tums.tusan.nodes.expression.Factor;

import java.util.List;
import java.util.Objects;

/// @tums.structure command "[name]" ([arguments])\n    ...\nend
/// @tums.structure client_command "[name]" ([arguments])\n    ...\nend
/// @tums.does Makes a command of the server, and runs the lines every time someone uses it. `client_command` makes one for your own game
public class Command extends Node {
    private static final String WORD = "[a-z0-9_-]+";

    public Command(TusanContext ctx) {
        super(ctx);
        setNodeConfig(new NodeConfig().setDontSendNextToken(true));
    }

    public Command create() {
        MinecraftEnvironment side = token.type == TumsTokenType.CLIENT_COMMAND ? MinecraftEnvironment.CLIENT : MinecraftEnvironment.SERVER;
        String what = token.value;
        if (interpreter.isFunction) {
            interpreter.error("SyntaxError", what + " cannot be used in a function", List.of("Put it outside, and call the function from it"));
        }
        if (interpreter.data.isCopy()) {
            interpreter.error("SyntaxError", what + " cannot be used in an event or another command", List.of("Put it outside, where it is there from the start"));
        }
        // a script itself runs on the client in a game, and on the server on a server
        if (side == MinecraftEnvironment.CLIENT && interpreter.getCompileEnvironment() != MinecraftEnvironment.CLIENT) {
            interpreter.error("NoClient", "client_command only works in the game client, not on a server", List.of("Use command to make one for the server"));
        }

        Token text = interpreter.tokenManager.nextToken();
        List<String> words = List.of(Utils.unquote(text.value).strip().split("\\s+"));
        if (text.type != PrebuiltTusanTokenType.STRING || !words.stream().allMatch(word -> word.matches(WORD))) {
            interpreter.error("SyntaxError", what + " needs a name in quotes, with only a-z, 0-9, _ and - in its words",
                    List.of("Like " + what + " \"home\" or " + what + " \"home set\", without the /"));
        }
        String name = "/" + String.join(" ", words);
        String position = interpreter.arrowsAtPosition();

        List<CommandArgument> arguments = List.of();
        if (next() == PrebuiltTusanTokenType.LEFT_PAR) {
            interpreter.tokenManager.nextToken();
            arguments = Parameters.read(ctx, name, new Arguments());
        }
        for (CommandArgument argument : arguments) {
            if (argument.kind == null) argument.kind = CommandArgument.Kind.STRING;
            if (argument.kind == CommandArgument.Kind.TEXT && argument != arguments.getLast()) {
                interpreter.error("SyntaxError", argument.name + " takes the rest of the line, so it has to be the last one of " + name,
                        List.of("STRING is one word, or more of them in quotes"));
            }
        }

        String permission = null;
        if (next() == TumsTokenType.PERMISSION) {
            interpreter.tokenManager.nextToken();
            Token node = interpreter.tokenManager.nextToken();
            permission = Utils.unquote(node.value);
            if (node.type != PrebuiltTusanTokenType.STRING || permission.isBlank()) {
                interpreter.error("SyntaxError", "permission needs a name in quotes", List.of("Like permission \"my.command\""));
            }
            if (side == MinecraftEnvironment.CLIENT) {
                interpreter.error("SyntaxError", "A client_command is only yours, so it has no permission", null);
            }
        }
        if (next() == PrebuiltTusanTokenType.COLON) {
            interpreter.tokenManager.nextToken();
            interpreter.error("SyntaxError", "A command has no : at the end of its first line", null);
        }

        List<Token> tokens = Utils.collectInnerTokens(interpreter.tokenManager);
        tokens.add(new Token(PrebuiltTusanTokenType.ENDSCRIPT, "command", interpreter));
        Interpreter lines = new Interpreter(ctx.getTusan());
        TokenManager manager = new TokenManager(lines);
        manager.setTokens(tokens);
        lines.setup(interpreter.data, manager, null, null, side);

        String problem = Tums.getCommands().add(new ScriptCommand(side, words, arguments, permission, lines, position));
        if (problem != null) interpreter.error("CommandError", problem, List.of("Give the command another name"));
        return this;
    }

    private TokenType next() {
        return interpreter.tokenManager.getNextToken().type;
    }

    private final class Arguments implements Parameters.Reader<CommandArgument> {
        @Override
        public CommandArgument make(String name) {
            if (name.equals("event_player")) interpreter.error("SyntaxError", "event_player is who uses the command, so it cannot be an argument", null);
            return new CommandArgument(name);
        }

        @Override
        public void type(CommandArgument argument) {
            Token type = interpreter.currentToken;
            if (type.type == PrebuiltTusanTokenType.LEFT_SQUARE) {
                argument.kind = CommandArgument.Kind.CHOICE;
                argument.choices = (List<?>) new Factor(ctx).create().value;
                if (argument.choices.stream().allMatch(Objects::isNull)) {
                    interpreter.error("TypeError", argument.name + " has nothing to choose from", null);
                }
            } else if (type.type == TumsTokenType.ARGUMENT_TYPE || isPlain(type)) {
                argument.kind = CommandArgument.Kind.valueOf(type.value);
            } else if (type.type == PrebuiltTusanTokenType.IDENTIFIER) {
                Variable variable = interpreter.data.hasVar(type.value) ? interpreter.data.scopeOf(type.value).get(type.value) : null;
                if (variable == null) {
                    interpreter.error("UndefinedVariable", type.value + " is not a type, and no variable with a list either",
                            List.of("Set it to a list further up, like: set " + type.value + " to [\"one\", \"two\"]"));
                } else if (!(variable.value instanceof List)) {
                    interpreter.error("TypeError", type.value + " is not a list, so there is nothing to choose from", null);
                }
                argument.kind = CommandArgument.Kind.CHOICE;
                argument.variable = type.value;
                interpreter.data.share(type.value);
            } else {
                interpreter.error("InvalidType", Parameters.describe(type) + " is not a type for an argument",
                        List.of("Use STRING, NUMBER, BOOL, TEXT, PLAYER, ITEM, BLOCK, ENTITY, EFFECT, ENCHANTMENT, GAMEMODE, WORLD, or a list to choose from"));
            }
        }

        private static boolean isPlain(Token type) {
            return type.type == PrebuiltTusanTokenType.TYPE && List.of("STRING", "NUMBER", "BOOL").contains(type.value);
        }

        @Override
        public void checkFallback(CommandArgument argument) {
            Types given = Utils.getTypeOfValue(argument.fallback);
            if (argument.kind == null) { // amount = 1 takes numbers
                argument.kind = given == Types.NUMBER ? CommandArgument.Kind.NUMBER : given == Types.BOOL ? CommandArgument.Kind.BOOL : CommandArgument.Kind.STRING;
            }
            Types needed = switch (argument.kind) {
                case CHOICE -> null;
                case NUMBER -> Types.NUMBER;
                case BOOL -> Types.BOOL;
                default -> Types.STRING;
            };
            if (needed != null && given != needed && given != Types.NOTHING) {
                interpreter.error("TypeError", "The default of " + argument.name + " is not a " + needed.name(), null);
            }
        }
    }
}
