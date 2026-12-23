package net.tutla.tums.tusan.nodes.expression;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.Arrays;

/// @tums.operator * :: numbers, or a text and a number :: The product, or the text repeated :: "ab" * 2 :: abab
/// @tums.operator / :: numbers :: The quotient. Dividing by 0 is a `ZeroDivisionError` :: 3 / 2 :: 1.5
/// @tums.operator % :: numbers :: The remainder. Of 0 it is a `ZeroDivisionError` :: 7 % 3 :: 1.0
public class Term extends Node {
    private static final int MAX_TEXT = 10_000_000;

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
                        value = repeat(s, times.longValue());
                    } else {
                        value = number(value, "multiplication") * number(right, "multiplication");
                    }
                }
                case "/" -> {
                    double divisor = number(right, "division");
                    if (divisor == 0) interpreter.error("ZeroDivisionError", "You cannot divide by 0", null);
                    value = number(value, "division") / divisor;
                }
                case "%" -> {
                    double divisor = number(right, "modulo");
                    if (divisor == 0) interpreter.error("ZeroDivisionError", "You cannot divide by 0", null);
                    value = number(value, "modulo") % divisor;
                }
            }
        }
    }

    private String repeat(String text, long times){
        if (times < 0) interpreter.error("TypeError", "A text cannot be repeated " + times + " times", null);
        if (!text.isEmpty() && times > MAX_TEXT / text.length()){
            interpreter.error("TypeError", "That text would be too long, it can have " + MAX_TEXT + " characters", null);
        }
        return text.repeat((int) Math.min(times, MAX_TEXT));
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
