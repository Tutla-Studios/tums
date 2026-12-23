package net.tutla.tums.tusan.nodes.expression;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.Arrays;

/// @tums.operator * :: numbers, or a text and a number :: The product, or the text repeated :: "ab" * 2 :: abab
/// @tums.operator / :: numbers :: The quotient. Dividing by 0 is a `ZeroDivisionError` :: 3 / 2 :: 1.5
/// @tums.operator % :: numbers :: The remainder :: 7 % 3 :: 1.0
public class Term extends Node {
    public Object value;
    public Term(TusanContext ctx){
        super(ctx);
    }

    public Term create(){
        // left to right: 8 / 2 / 2 is (8 / 2) / 2
        value = new Power(ctx).create().value;
        while (true){
            Token op = interpreter.tokenManager.getNextToken();
            if (op.type != PrebuiltTusanTokenType.OPERATOR || !Arrays.asList("*", "/", "%").contains(op.value)) return this;
            interpreter.tokenManager.nextToken(); // the operator
            interpreter.tokenManager.nextToken(); // the first token of the right side
            Object right = new Power(ctx).create().value;
            switch (op.value) {
                case "*" -> {
                    if (value instanceof String s && right instanceof Number times) {
                        value = s.repeat(times.intValue());
                    } else {
                        value = number(value, "multiplication") * number(right, "multiplication");
                    }
                }
                case "/" -> {
                    double divisor = number(right, "division");
                    if (divisor == 0) interpreter.error("ZeroDivisionError", "You cannot divide by 0", null);
                    value = number(value, "division") / divisor;
                }
                case "%" -> value = number(value, "modulo") % number(right, "modulo");
            }
        }
    }

    // Any number works here: a loop counter is an Integer and a player's health a Float, not only Doubles
    private double number(Object value, String what){
        if (!(value instanceof Number n)) {
            interpreter.error("TypeError", "Expected numbers for " + what, null);
            return 0;
        }
        return n.doubleValue();
    }
}
