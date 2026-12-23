package net.tutla.tums;

import net.tutla.tums.tusan.nodes.base.function.FunctionRegistry;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.Utils;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.InterpreterData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/// The event handlers of every script that has run. `TumsAPI.getRegister()` has the one Tums uses.
public class InterpreterRegistry {
    /// The handlers are in its `events`
    public InterpreterData registry = new InterpreterData(null, null, null, null);

    /// The handlers listening to an event, as a list of their own, so events can read it while a script registers more
    public synchronized List<Interpreter> handlers(String event){
        List<Interpreter> list = registry.events.get(event);
        return list == null ? null : new ArrayList<>(list);
    }

    /// Whether a script has an `on player_command` for this command: one that has its name in a text, there or in a function
    public boolean hasCommand(String command){
        for (Interpreter handler : handlers("PLAYER_COMMAND")){
            if (names(handler, command)) return true;
            for (FunctionRegistry function : handler.data.funcs.values()){
                if (names(function.interpreter, command)) return true;
            }
        }
        return false;
    }

    private static boolean names(Interpreter script, String command){
        for (Token token : script.tokenManager.getAll()){
            if (token.type != PrebuiltTusanTokenType.STRING) continue;
            String text = Utils.unquote(token.value).strip();
            if ((text.startsWith("/") ? text.substring(1) : text).split(" ", 2)[0].equals(command)) return true;
        }
        return false;
    }

    /// Adds the event handlers of a script that has run
    public synchronized void add(InterpreterData intr){
        for (Map.Entry<String, List<Interpreter>> entry : intr.events.entrySet()) {
            for (Interpreter eventExecutor : entry.getValue()){
                registry.events.get(entry.getKey()).add(eventExecutor);
            }
        }
    }

}
