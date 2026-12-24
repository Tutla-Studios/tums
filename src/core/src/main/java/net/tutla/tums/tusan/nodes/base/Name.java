package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.Map;

/// A variable remembers a value under a name. Make one with `set`, and use it anywhere a value goes:
///
/// ```lua
/// set lives to 3
/// print lives                 # 3.0
/// set lives to lives - 1
/// print lives                 # 2.0
/// ```
///
/// - A name starts with a letter or `_`, and has only letters, digits and `_` after that. Capitals matter: `Lives` is another variable
/// - Words the language uses itself cannot be names. `set title to "x"` is a `ReservedWord` error, as `title` is an effect, but `my_title` is fine. The [reserved words](https://wiki.tutla.net/tums/reference/words) are all in the reference
/// - Using one that was never set is an `UndefinedVariable` error. Set it to `nothing` if it has no value yet
/// - `it` and `this` hold the value of the last variable or property that was set
///
/// ## Properties
///
/// A variable can have properties of its own, written with `'s`:
///
/// ```lua
/// set box to "wooden"
/// set box's size to 5
/// print box's size            # 5.0
/// print box's color           # null
/// ```
///
/// The variable has to be there before you give it one. A property that was never set is `nothing`.
///
/// What comes from the game has properties already, like `event_player's health`. `set` only changes what your script remembers of those. Use the `change` [effect](https://wiki.tutla.net/tums/scripting/basic/effects) to change them in the game. Their properties are on the pages of the [player](https://wiki.tutla.net/tums/scripting/types/player), [entity](https://wiki.tutla.net/tums/scripting/types/entity), [item](https://wiki.tutla.net/tums/scripting/types/item) and [block](https://wiki.tutla.net/tums/scripting/types/block).
///
/// ## Lists
///
/// A list is not copied when you put it in another variable: both are the same list, so a change through one is there in the other.
///
/// ```lua
/// set names to ["Ann", "Bob"]
/// set same to names
/// set 1st item in same to "Amy"
/// print names                 # [Amy, Bob]
/// ```
///
/// `+` and `-` make a new list, with a value added or taken out, and leave the first one as it is:
///
/// ```lua
/// set more to names + "Cat"
/// print more                  # [Amy, Bob, Cat]
/// print more - "Bob"          # [Amy, Cat]
/// ```
///
/// ## Where a variable can be used
///
/// - Anywhere in its script after it was set, also when that was inside an `if` or a loop. Scripts do not see each other's variables
/// - A [function](https://wiki.tutla.net/tums/scripting/basic/functions) can use and change the variables of its script. One it makes itself is gone when it ends
/// - An [event](https://wiki.tutla.net/tums/scripting/events#variables-in-events) gets a copy of them every time, so what it changes is not there the next time. A [command](https://wiki.tutla.net/tums/scripting/commands) does too
/// - A list that the argument of a command [points to](https://wiki.tutla.net/tums/scripting/commands#choices-that-change) is not copied: the whole script shares it
///
/// @tums.title Variables
/// @tums.summary Remembering values, their properties, and where they can be used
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
            renew(holder);
            location = holder.properties;
            while (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.PROPERTY) {
                interpreter.tokenManager.nextToken();
                Token property = interpreter.tokenManager.nextToken();
                if (property.type == PrebuiltTusanTokenType.ENDSCRIPT) {
                    interpreter.error("UnfinishedExpression", "The script ends where the name of a property should be", null);
                }
                name = property.value;

                if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.PROPERTY) {
                    Variable next = owner(location.get(name));
                    if (next == null || next.properties == null) {
                        interpreter.error("UndefinedVariable", name + " has no properties", null);
                        return this;
                    }
                    holder = next;
                    renew(holder);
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

    // what the game may have changed since is read again first
    private void renew(Variable holder) {
        if (!(holder instanceof TumsObject object)) return;
        try {
            object.renew();
        } catch (IllegalStateException e) {
            interpreter.error("EffectError", e.getMessage(), null);
        }
    }

    public Object getValue() {
        return value;
    }
}
