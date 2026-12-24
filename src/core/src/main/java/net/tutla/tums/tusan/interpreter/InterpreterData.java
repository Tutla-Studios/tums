package net.tutla.tums.tusan.interpreter;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.nodes.base.function.FunctionRegistry;
import net.tutla.tums.tums.EventType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/// What a script has made: its variables, functions and event handlers. A function call has its own, with the script's as its `parent`, and an event run has a copy.
public class InterpreterData {
    /// The variables, by name
    public final HashMap<String, Variable> vars;
    /// The functions, by name
    public final HashMap<String, FunctionRegistry> funcs;
    /// Not used by Tums itself
    public final HashMap<String, Variable> local;
    /// Not used by Tums itself
    public final List<Runnable> asyncTasks;
    /// The handlers for each event, by its name in capitals
    public final HashMap<String, List<Interpreter>> events;
    /// What the runs of this script share
    public final ScriptRun.Script script = new ScriptRun.Script();
    /// The scope this one falls back on for variables it does not have: the script's, for a function call or an event run. `null` for a script itself
    public InterpreterData parent;
    // the lists commands point to: every run of the script reads and changes the same ones. They are not in vars
    private Map<String, Variable> shared = new ConcurrentHashMap<>();
    private boolean copy = false;

    /// Creates the data to start a script with. Any argument can be `null`, for none
    public InterpreterData(HashMap<String, Variable> vars, HashMap<String, FunctionRegistry> funcs, HashMap<String, Variable> local, List<Runnable> asyncTasks) {
        this.vars = vars != null ? vars : new HashMap<>();
        this.funcs = funcs != null ? funcs : new HashMap<>();
        this.local = local != null ? local : new HashMap<>();
        this.asyncTasks = asyncTasks != null ? asyncTasks : new ArrayList<>();
        this.events = getEventNames();
    }

    /// A scope for a function call or an event run: variables of its own, falling back on this one's, and this one's functions
    public InterpreterData child() {
        InterpreterData scope = new InterpreterData(null, funcs, null, asyncTasks);
        scope.parent = this;
        scope.shared = shared;
        scope.copy = copy;
        return scope;
    }

    /// The outermost scope: the script's (or the event run's) own variables, under any function call scopes
    public InterpreterData root() {
        InterpreterData scope = this;
        while (scope.parent != null) scope = scope.parent;
        return scope;
    }

    /// A deep copy for an event run: its own variables (lists, TSON and properties copied too, so nothing it changes reaches this one) and its own function table. Only what was shared with `share` is the same. It registers no events
    public InterpreterData copy() {
        IdentityHashMap<Object, Object> seen = new IdentityHashMap<>();
        HashMap<String, Variable> varsCopy = new HashMap<>();
        for (Map.Entry<String, Variable> entry : vars.entrySet()) {
            varsCopy.put(entry.getKey(), (Variable) copyValue(entry.getValue(), seen));
        }
        InterpreterData run = new InterpreterData(varsCopy, new HashMap<>(funcs), null, new ArrayList<>());
        run.shared = shared;
        run.copy = true;
        return run;
    }

    /// Whether this is for a run of an event or a command, and not the script itself
    public boolean isCopy() {
        return copy;
    }

    /// Makes a variable of the script one that is not copied for a run: events, commands and functions all have the same one from now on
    public void share(String name) {
        Variable variable = root().vars.remove(name);
        if (variable != null) shared.put(name, variable);
    }

    /// The variable by this name that was shared with `share`, or `null` if there is none
    public Variable shared(String name) {
        return shared.get(name);
    }

    /// A copy of a value a script can use: a list, a TSON, a variable or something of the game's is a new one, with everything in it
    public static Object copyOf(Object value) {
        return copyValue(value, new IdentityHashMap<>());
    }

    // copies what a script can change in place; anything else (strings, numbers, Minecraft objects) is
    // shared, which is fine as a script cannot change it. `seen` keeps shared and self references as they are
    private static Object copyValue(Object value, IdentityHashMap<Object, Object> seen) {
        if (value == null) return null;
        if (seen.containsKey(value)) return seen.get(value);
        if (value instanceof TumsObject object) {
            TumsObject copy = object.copy();
            seen.put(object, copy);
            if (copy != object) copy.properties.replaceAll((name, property) -> (Variable) copyValue(property, seen));
            return copy;
        }
        if (value instanceof Variable v) {
            Variable copy = v.properties == null ? new Variable(v.name, null) : new Variable(v.name, null, null);
            seen.put(v, copy);
            copy.value = copyValue(v.value, seen);
            if (v.properties != null) {
                for (Map.Entry<String, Variable> property : v.properties.entrySet()) {
                    copy.properties.put(property.getKey(), (Variable) copyValue(property.getValue(), seen));
                }
            }
            return copy;
        }
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>();
            seen.put(list, copy);
            for (Object item : list) copy.add(copyValue(item, seen));
            return copy;
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> copy = new LinkedHashMap<>();
            seen.put(map, copy);
            for (Map.Entry<?, ?> entry : map.entrySet()) copy.put(entry.getKey(), copyValue(entry.getValue(), seen));
            return copy;
        }
        return value;
    }

    /// The variables of the nearest scope, this one first, that has a variable by this name, or `null` if none does
    public Map<String, Variable> scopeOf(String name) {
        for (InterpreterData scope = this; scope != null; scope = scope.parent) {
            if (scope.vars.containsKey(name)) return scope.vars;
        }
        return shared.containsKey(name) ? shared : null;
    }

    /// Whether this scope or one it falls back on has a variable by this name
    public boolean hasVar(String name) {
        return scopeOf(name) != null;
    }

    private HashMap<String, List<Interpreter>> getEventNames() {
        HashMap<String, List<Interpreter>> interpreterEventMappings = new HashMap<>();
        for (EventType e : EventType.values()) {
            interpreterEventMappings.put(e.toString(), new ArrayList<>());
        }
        return interpreterEventMappings;
    }
}