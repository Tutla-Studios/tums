package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.Map;

/// - Variables are like boxes, they store things. You can read `set` in `effects` to see how to declare one.
/// - Variables can also have *properties*. You can declare/call a property by saying `IDENTIFIER's IDENTIFIER`
///   - The first identifier is the name of the variable to which property you are going to set and the second on is the name of the property
///
/// - [variable name] is either a property (read the second point above) or a variable ( `IDENTIFIER` )
///
/// @tums.title Variables
/// @tums.summary How to use variables in tums
public class Name extends Node {
    public String name;
    public Object value;
    /// What the property belongs to, or `null` for a variable
    public Variable holder;
    public Map<String, Variable> location = interpreter.data.vars;
    public Name(TusanContext ctx){
        super(ctx);
    }

    public Name create() { // fuck ass logic made me take 1 hour to understand
        Words.checkName(interpreter, token, "used as a variable");
        name = token.value;
        // the scope that already has this variable, so set updates it there; a new one goes in this scope
        Map<String, Variable> scope = interpreter.data.scopeOf(name);
        if (scope != null) location = scope;
        if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.PROPERTY) {
            holder = owner(location.get(name));
            if (holder == null || holder.properties == null) {
                interpreter.error("UndefinedVariable", name + " was not defined, so it has no properties", null);
                return this;
            }
            location = holder.properties;
            while (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.PROPERTY) {
                interpreter.tokenManager.nextToken();
                name = interpreter.tokenManager.nextToken().value;

                if (!location.containsKey(name)) break;

                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.PROPERTY) {
                    Variable next = owner(location.get(name));
                    if (next == null || next.properties == null) {
                        interpreter.error("UndefinedVariable", name + " has no properties", null);
                        return this;
                    }
                    holder = next;
                    location = holder.properties;
                } else {
                    break;
                }
            }

        }

        if (location.containsKey(name)) {
            Object val = location.get(name);
            if (!(val instanceof Variable)) {
                value = val;
            } else {
                value = ((Variable) val).getValue();
            }
        }

        return this;
    }

    // a loop's or a function's variable holds a player or an entity as its value: the properties are that one's
    private static Variable owner(Variable variable) {
        return variable != null && variable.value instanceof Variable inner ? inner : variable;
    }

    public Object getValue() {
        return value;
    }
}
