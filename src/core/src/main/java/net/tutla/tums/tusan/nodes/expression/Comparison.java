package net.tutla.tums.tusan.nodes.expression;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.lexer.Token;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;
import net.tutla.tums.tusan.node.Node;

import java.util.List;
import java.util.Objects;

/// @tums.operator ==, is :: anything :: `true` if they are the same :: 1 == 1.0 :: true
/// @tums.operator != :: anything :: `true` if they are different :: "a" != "A" :: true
/// @tums.operator < :: numbers :: `true` if the first is smaller :: 1 < 2 :: true
/// @tums.operator > :: numbers :: `true` if the first is bigger :: 1 > 2 :: false
/// @tums.operator <= :: numbers :: `true` if the first is smaller or the same :: 2 <= 2 :: true
/// @tums.operator >= :: numbers :: `true` if the first is bigger or the same :: 1 >= 2 :: false
/// @tums.operator contains :: a list, then anything :: `true` if the list has it :: [1, 2] contains 2 :: true
/// @tums.operator in :: anything, then a list :: `true` if the list has it :: 2 in [1, 2] :: true
public class Comparison extends Node {
    /// The result
    public Object value;

    /// Creates the node at the first token of its left side
    public Comparison(TusanContext ctx){
        super(ctx);
    }

    /// Reads one or more `Sum`s joined by comparisons, `contains` or `in`
    public Comparison create(){
        value = new Sum(ctx).create().value;
        while (true){
            Token op = interpreter.tokenManager.getNextToken();
            boolean comparison = op.type == PrebuiltTusanTokenType.COMPARISON;
            boolean membership = op.type == PrebuiltTusanTokenType.LOGIC && (op.value.equals("contains") || op.value.equals("in"));
            if (!comparison && !membership) return this;
            interpreter.tokenManager.nextToken(); // the operator
            interpreter.tokenManager.nextToken(); // the first token of the right side
            Object right = new Sum(ctx).create().value;
            value = comparison ? compare(op.value, value, right) : membership(op.value, value, right);
        }
    }

    private Object membership(String op, Object left, Object right){
        Object container = op.equals("contains") ? left : right;
        Object item = op.equals("contains") ? right : left;
        if (!(container instanceof List<?> list)){
            interpreter.error("TypeError", "Expected list for '" + op + "'", null);
            return null;
        }
        return list.stream().anyMatch(i -> same(i, item));
    }

    // 0 (an Integer loop counter) and 0.0 (a number written in a script) are the same number
    private static boolean same(Object a, Object b){
        if (a instanceof Number x && b instanceof Number y) return x.doubleValue() == y.doubleValue();
        // an item, entity or block is the same as the name of its type: event_item == ITEM_DIAMOND
        if (a instanceof TumsObject x && b instanceof String y) return x.isType(y);
        if (a instanceof String x && b instanceof TumsObject y) return y.isType(x);
        return Objects.equals(a, b);
    }

    private Object compare(String op, Object left, Object right){
        if (op.equals("==") || op.equals("is")) return same(left, right);
        if (op.equals("!=")) return !same(left, right);
        if (!(left instanceof Number a) || !(right instanceof Number b)){
            interpreter.error("TypeError", "Expected numbers for comparison " + op, null);
            return null;
        }
        return switch (op) {
            case "<"  -> a.doubleValue() <  b.doubleValue();
            case ">"  -> a.doubleValue() >  b.doubleValue();
            case "<=" -> a.doubleValue() <= b.doubleValue();
            case ">=" -> a.doubleValue() >= b.doubleValue();
            default -> {
                interpreter.error("InvalidComparison", "Invalid comparison " + op, null);
                yield null;
            }
        };
    }
}
