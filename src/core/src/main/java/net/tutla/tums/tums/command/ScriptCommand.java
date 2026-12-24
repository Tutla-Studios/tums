package net.tutla.tums.tums.command;

import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.InterpreterData;

import java.util.List;
import java.util.stream.Collectors;

/** A command a script has made with {@code command} or {@code client_command} */
public final class ScriptCommand {
    /** CLIENT for a client_command */
    public final MinecraftEnvironment side;
    /** Its name, like arena and create for /arena create */
    public final List<String> words;
    public final List<CommandArgument> arguments;
    /** Who can use it, or null for everyone */
    public final String permission;
    final Interpreter lines;
    private final String position;

    /**
     * @param lines    what it runs, with the data of its script
     * @param position where it is in the script, for an error
     */
    public ScriptCommand(MinecraftEnvironment side, List<String> words, List<CommandArgument> arguments, String permission,
                         Interpreter lines, String position) {
        this.side = side;
        this.words = List.copyOf(words);
        this.arguments = List.copyOf(arguments);
        this.permission = permission;
        this.lines = lines;
        this.position = position;
    }

    /** The first word, which is what the game knows it by */
    public String root() {
        return words.getFirst();
    }

    InterpreterData script() {
        return lines.data;
    }

    /** How to type it, like /kit &lt;name&gt; [amount] */
    public String usage() {
        return "/" + String.join(" ", words) + arguments.stream().map(argument -> " " + argument.usage()).collect(Collectors.joining());
    }

    /** Prints an error at the place where it is made. Its script has gone on already, so this does not stop it */
    void error(String detail) {
        Interpreter.printError("CommandError", detail, position, List.of("Give the command another name"));
    }
}
