package net.tutla.tums.tusan.nodes.base;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.nodes.expression.Expression;

/// @tums.structure return [value]
/// @tums.does Ends the function and gives the value back, or `nothing` without one. The value has to be on the same line. Outside of a function it ends the script, or that run of the event
public class Return extends Node {
    public Return(TusanContext ctx){
        super(ctx);
    }

    public Return create(){
        // the current token is "return": a value is on the same line, and does not start with else, end...
        Token next = interpreter.tokenManager.getNextToken();
        if (next.startsLine || next.type == PrebuiltTusanTokenType.ENDSTRUCTURE || next.type == PrebuiltTusanTokenType.ENDSCRIPT
                || next.type == PrebuiltTusanTokenType.RIGHT_CURLY
                || next.type == PrebuiltTusanTokenType.KEYWORD && (next.value.equals("else") || next.value.equals("elseif"))){
            this.interpreter.returned = null;
        } else {
            interpreter.tokenManager.nextToken();
            this.interpreter.returned = new Expression(ctx).create().value;
        }
        this.interpreter.end = true;
        return this;
    }
}
