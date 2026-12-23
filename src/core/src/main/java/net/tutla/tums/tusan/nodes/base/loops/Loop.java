package net.tutla.tums.tusan.nodes.base.loops;

import java.util.stream.LongStream;
import java.util.Iterator;
import net.tutla.tums.tusan.interpreter.ScriptRun;
import net.tutla.tums.tums.TumsTokenType;
import net.tutla.tums.tums.nodes.effect.Players;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.base.Statement;
import net.tutla.tums.tusan.nodes.base.Words;
import net.tutla.tums.tusan.nodes.expression.Expression;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/// A loop runs the lines inside it more than once.
///
/// ## A number of times
///
/// ```lua
/// loop 3 times
///     print loop_item         # 0.0, 1.0, 2.0
/// end
/// ```
///
/// `loop_item` counts from 0. A number with decimals is rounded down.
///
/// ## Everything in a list
///
/// ```lua
/// loop all items in ["Ann", "Bob"]
///     print loop_item
/// end
///
/// loop all characters in "hey" as letter
///     print letter
/// end
/// ```
///
/// A TSON goes through its values. `items` and `characters` do the same, so use the one that reads best.
///
/// With `as [name]` at the end the item is in a variable of your own instead of `loop_item`, which is how to put one loop inside another. It works on every `loop`: `loop 10 times as x`.
///
/// ## Every player
///
/// ```lua
/// on player_death
///     loop all players in server as player
///         send event_player + " died" to player
///     end
/// end
/// ```
///
/// Runs once for everyone who is online, and not at all when nobody is. Each is a [player](https://wiki.tutla.net/tums/scripting/types/player), just like `event_player`. Who is online is looked up once, when the loop starts. An effect on someone who left since is an `EffectError`.
///
/// It works on both [sides](https://wiki.tutla.net/tums/scripting/basic/effects#client-and-server):
///
/// - On the server it goes through all players of the server, in every world
/// - On the client it goes through the player list of the server you are on, the one you see when you hold Tab, with you in it. Players near you have the properties your game knows. Of those too far away to see it only knows `name`, `uuid`, `type`, `gamemode` and `ping`: anything else, like `health`, is `nothing`
///
/// ```lua
/// on key_press
///     if event_key == "p" then
///         loop all players in server as player
///             if player's ping > 200 then
///                 show player + " has a slow connection"
///             end
///         end
///     end
/// end
/// ```
///
/// ## While
///
/// ```lua
/// set lives to 3
/// while lives > 0 do
///     print lives             # 3.0, 2.0, 1.0
///     set lives to lives - 1
/// end
/// ```
///
/// Runs as long as the condition is true. It is checked before every round, so it may not run at all.
///
/// !((warning Endless loops)[While the scripts load they wait for each other, so a loop outside of an event that never ends stops every script after it, and every event])
///
/// ## Break
///
/// `break` stops the innermost loop it is in, and goes on after its `end`:
///
/// ```lua
/// loop all items in [4, 8, 15, 16] as n
///     if n > 10 then
///         break
///     end
///     print n                 # 4.0, 8.0
/// end
/// ```
///
/// @tums.title Loops
/// @tums.summary Repeating things with loop and while
/// @tums.structure loop [number] times as [name]\n    ...\nend
/// @tums.structure loop all items in [list] as [name]\n    ...\nend
/// @tums.structure loop all characters in [text] as [name]\n    ...\nend
/// @tums.structure loop all players in server as [name]\n    ...\nend
/// @tums.does Runs once for every number from 0, item, character or player who is online. `as [name]` can be left out, and the variable is `loop_item` then
public class Loop extends Node {
    private Integer pos;
    private int bodyEnd;
    private int iterations = 0;

    public String as;
    public Object times;

    public Loop(TusanContext ctx){
        super(ctx);
    }

    public Loop create(){
        if (token.type == PrebuiltTusanTokenType.KEYWORD && token.value.equals("all")) {
            if (interpreter.tokenManager.getNextToken().type == TumsTokenType.PLAYERS) {
                interpreter.tokenManager.nextToken();
                interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.LOGIC, "in");
                interpreter.tokenManager.expectTokenType(TumsTokenType.SERVER);
                if (interpreter.caughtError) return this;
                times = new Players(ctx).create().value;
            } else {
                Token target = interpreter.tokenManager.expectTokenClassic("KEYWORD:items|KEYWORD:characters");
                if (target == null) return this;
                interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.LOGIC, "in");
                interpreter.tokenManager.nextToken();
                times = new Expression(ctx).create().value;
            }
        } else {
            // loop <expression> times: a number, a variable, a sum...
            Object count = new Expression(ctx).create().value;
            if (interpreter.caughtError) return this;
            if (!(count instanceof Number n)){
                interpreter.error("TypeError", "loop ... times needs a number", null);
                return this;
            }
            times = n.longValue();
            interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, "times");
        }
        if (interpreter.caughtError) return this;
        parseAs();
        loop();
        return this;
    }

    public void loop(){
        pos = interpreter.pos;          // the last token of the header: the body starts after it
        bodyEnd = findBodyEnd();        // this loop's own "end"

        Iterator<Object> values;
        if (times instanceof Number count){
            values = LongStream.range(0, count.longValue()).mapToObj(i -> (Object) (double) i).iterator(); // a Double, like every other number
        } else {
            values = values().iterator();
        }

        interpreter.loopDepth++;
        try {
            while (values.hasNext()) {
                loopExecute(new Variable(as, values.next(), null));
                if (interpreter.breaking){
                    interpreter.breaking = false; // break stops this loop only
                    break;
                }
                if (interpreter.end || interpreter.caughtError) break;
                ScriptRun.round();
            }
        } finally {
            interpreter.loopDepth--;
        }
        // however the body finished (all of it, break, return, or not at all) carry on after its end
        interpreter.pos = bodyEnd;
        interpreter.currentToken = interpreter.tokenManager.get(bodyEnd);
    }

    // a list of its own, so the body can change what it loops over
    private List<Object> values(){
        List<Object> values = new ArrayList<>();
        if (times instanceof Iterable<?> items) {
            for (Object i : items) values.add(i);
        } else if (times instanceof Object[] items) {
            values.addAll(Arrays.asList(items));
        } else if (times instanceof Map<?, ?> map) {
            values.addAll(map.values());
        } else if (times instanceof String text){
            text.codePoints().forEach(character -> values.add(Character.toString(character))); // an emoji is one
        } else {
            interpreter.error("TusanError", "Tusan does not support this iterable", null);
        }
        return values;
    }

    // The position of the end that closes this loop, counting nested structures on the way
    private int findBodyEnd(){
        interpreter.pos = pos;
        int structures = 0;
        while (true){
            Token nxt = interpreter.tokenManager.nextToken();
            if (nxt.type == PrebuiltTusanTokenType.ENDSCRIPT){
                interpreter.error("SyntaxError", "This loop has no end", List.of("Write end after its last line"));
            }
            if (nxt.type == PrebuiltTusanTokenType.ENDSTRUCTURE){
                if (structures == 0) return interpreter.pos;
                structures--;
            } else if (nxt.group == PrebuiltTusanTokenGroup.STRUCTURE){
                structures++;
            }
        }
    }

    public void loopExecute(Variable value){
        iterations++;
        interpreter.data.vars.put(as, value);
        interpreter.pos = pos;
        interpreter.currentToken = interpreter.tokenManager.get(pos);

        while (true){
            interpreter.tokenManager.nextToken();
            if (interpreter.pos >= bodyEnd) return; // reached this loop's end; nested ones are run by Statement
            new Statement(ctx).create();
            if (interpreter.end || interpreter.breaking || interpreter.caughtError) return;
        }
    }

    public void setAs(String val){
        as = val;
        interpreter.data.vars.put(as, null);
    }

    public void parseAs(){
        if (interpreter.tokenManager.getNextToken().type == PrebuiltTusanTokenType.KEYWORD && interpreter.tokenManager.getNextToken().value.equals("as")){
            interpreter.tokenManager.nextToken();
            Token var = interpreter.tokenManager.nextToken();
            Words.checkVariable(interpreter, var);
            setAs(var.value);
        } else {
            setAs("loop_item");
        }
    }
}
