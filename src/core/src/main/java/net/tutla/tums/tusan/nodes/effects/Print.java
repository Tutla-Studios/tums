package net.tutla.tums.tusan.nodes.effects;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.nodes.expression.Expression;

/// Prints a value to the console: the server's, or the game's log on the client.
///
/// - Everything can be printed. A number always has a decimal, so `print 5` shows `5.0`, and `nothing` shows as `null`
/// - A player and an entity print as their name, an item and a block as their type, like `minecraft:diamond`
///
/// ```lua
/// print "Hello, World!"
/// print 5 + 5
/// ```
///
/// @tums.usage print [value]
public class Print extends Node {
    public Print(TusanContext ctx){
        super(ctx);
    }

    public Print create(){
        System.out.println(new Expression(ctx).create().value);
        return this;
    }
}
